# Comunicação entre módulos, auditoria e portabilidade de dados

## Quando usar cada forma

| Situação | Mecanismo |
|---|---|
| A resposta é necessária imediatamente (ex.: validar que o cliente existe ao criar processo) | **Chamada síncrona** pela API pública do módulo (interface Java no pacote raiz) |
| Efeito colateral que não precisa acontecer na mesma transação (notificar, auditar) | **Evento de domínio** |

Nunca acesse repositório, entidade ou tabela de outro módulo.

## Eventos de domínio

- Eventos são `record` no **pacote raiz** do módulo que publica (são parte da API pública).
- Nome no passado, descrevendo o fato: `AtividadeDelegadaEvent`, `PagamentoRegistradoEvent`.
- Carregam **IDs e dados mínimos**, incluindo `tenantId` e o usuário que executou a ação (o consumidor roda fora da requisição original e não tem o JWT).

```java
package br.com.juridora.atividade;

public record AtividadeDelegadaEvent(UUID tenantId, UUID atividadeId, String titulo, UUID responsavelAnterior,
        UUID responsavelId, UUID equipeAnterior, UUID equipeId, UUID delegadoPor, Instant ocorridoEm)
        implements EventoDominio {}
```

Publicação, dentro do caso de uso transacional:

```java
@Transactional
public void executar(DelegarAtividadeComando comando) {
    var atividade = atividades.buscar(comando.atividadeId());
    atividade.delegarPara(comando.usuarioId());
    atividades.salvar(atividade);
    eventos.publishEvent(new AtividadeDelegadaEvent(/* ... */));
}
```

Consumo em outro módulo (esquema; no código, a `notificacao` tem um só `NotificacoesListener` que chama o `GerarNotificacoesServico`):

```java
package br.com.juridora.notificacao.adaptador.entrada.evento;

@Component
class AtividadeDelegadaListener {

    private final TenantContext tenantContext;
    private final NotificarUsuarioUseCase notificar;   // @Transactional

    // construtor omitido

    @Async
    @TransactionalEventListener   // após o commit; SEM @Transactional aqui
    void aoDelegarAtividade(AtividadeDelegadaEvent evento) {
        tenantContext.executarComo(evento.tenantId(), evento.executadoPor(),
                () -> notificar.executar(evento.delegadoPara(), evento.atividadeId()));
    }
}
```

- Os eventos implementam `compartilhado.dominio.EventoDominio` (`tenantId()`, `ocorridoEm()`).
- O listener executa **após o commit**, de forma assíncrona (`@Async` + `@TransactionalEventListener`; habilitar `@EnableAsync`).
- Usar o **Event Publication Registry** do Spring Modulith (`spring-modulith-starter-jpa`), que persiste a publicação e permite reprocessar eventos cujo consumidor falhou, garantindo que não sejam perdidos. Com `completion-mode: delete`, a publicação entregue é apagada e a tabela guarda só as pendentes.
- Como o consumidor não tem JWT, ele **define o tenant a partir do `tenantId` do evento** com `TenantContext.executarComo` e só então chama o caso de uso `@Transactional`.
- **Não use `@ApplicationModuleListener` em listeners que acessam dados**: ele abre a transação (`REQUIRES_NEW`) *antes* do corpo do método, quando ainda não há tenant, e o `executarComo` falha com `IllegalStateException` (ver `multi-tenancy.md`, "Tenant antes da transação").

Exemplos do projeto:

```
atividade  ──(AtividadeDelegadaEvent)───► notificacao
financeiro ──(PagamentoRegistradoEvent)──► auditoria
```

## Auditoria

- Módulo `auditoria`, implementado como **listener de eventos de domínio** publicados pelos demais módulos (em `adaptador/entrada/evento`).
- Grava na tabela `registro_auditoria` (com `tenant_id` e RLS, como qualquer tabela de negócio):

| Coluna | Descrição |
|---|---|
| `id` | Identificador do registro |
| `tenant_id` | Escritório do registro |
| `usuario_id` | Usuário que executou a ação |
| `acao` | O fato, do enum `AcaoAuditoria` (ex.: `GRUPO_RENOMEADO`, `USUARIO_DESATIVADO`) |
| `entidade` / `entidade_id` | Entidade afetada e seu identificador |
| `ocorrido_em` | Data/hora da operação |
| `dados_alterados` | Dados alterados (JSONB, antes/depois) |

- Registros de auditoria são **somente inserção**: não há endpoint de alteração ou exclusão.
- Toda operação relevante (criação, alteração e exclusão de dados de negócio, mudanças de permissão, pagamentos, exportações/backup) deve gerar evento auditável.
- Como fazer (HU12): publique o evento só quando algo muda, com `tenantId`, `executadoPor`, `ocorridoEm` e os valores antes/depois (nunca senha); acrescente o valor em `AcaoAuditoria` (com a `EntidadeAuditada`) e um método `@Async @TransactionalEventListener` no `AuditoriaListener` que monte `antes`/`depois`. A gravação é idempotente pela chave `(tenant_id, acao, entidade_id, ocorrido_em)`, então o mesmo evento reentregue não duplica. Nos testes de integração, a gravação é assíncrona: espere o registro com `ApoioApi.registrosDeAuditoria`.

## Backup e portabilidade de dados

- O backup oferecido pelo sistema é dos **dados do escritório** (todos os registros do seu `tenant_id`), não do banco inteiro.
- Backup e exportação são unificados no módulo **`portabilidade`** (estrutura simplificada).
- `portabilidade` **não lê tabelas de outros módulos diretamente**: cada módulo exporta as suas por uma `FonteDeExportacao` (contrato em `compartilhado.exportacao`), implementada no próprio `adaptador.saida.persistencia` com o `LeitorDeTabelas` (`compartilhado.infraestrutura.exportacao`: JDBC com cursor, só o tenant da transação, sem `tenant_id`). Tabela nova com dados do escritório entra na fonte do seu módulo; segredos (`senha_hash`, `chave_armazenamento`) nunca saem.
- Só o proprietário (`hasRole('PROPRIETARIO')`, RN04) pede, acompanha e baixa; pedido e download geram auditoria (`PORTABILIDADE_SOLICITADA`/`PORTABILIDADE_BAIXADA`).
- Formato (HU35): pacote ZIP gerado em segundo plano (`PortabilidadeSolicitadaEvent` → `GerarPacoteListener`), com `manifesto.json`; backup em JSON com os arquivos dos documentos, exportação dos conjuntos escolhidos em CSV ou JSON. O arquivo fica 7 dias; não há restauração.
- Backup do banco inteiro (`pg_dump`, snapshot) é **infraestrutura**: não implemente como funcionalidade de negócio nem exponha a usuários.
