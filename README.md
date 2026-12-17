# tcc-backend-ads-ifba

[![CI](https://github.com/JandersonMota/tcc-backend-ads-ifba/actions/workflows/ci.yml/badge.svg)](https://github.com/JandersonMota/tcc-backend-ads-ifba/actions/workflows/ci.yml)

Backend do **Juridora**, sistema web multi-tenant de gestão jurídica para escritórios de advocacia (MVP do TCC – ADS/IFBA). A interface web (Angular 22) está em [`tcc-frontend-ads-ifba`](https://github.com/JandersonMota/tcc-frontend-ads-ifba), com o cliente TypeScript gerado da especificação OpenAPI desta API.

Arquitetura: **monólito modular** (Spring Modulith) + **DDD** + **Hexagonal** (Ports and Adapters). As decisões estão em [`tcc-ads-ifba/README.md`](../tcc-ads-ifba/README.md) e em [`doc-mvp/04-arquitetura-e-design-tecnico`](../tcc-ads-ifba/doc-mvp/04-arquitetura-e-design-tecnico/).

## Stack

| Item | Tecnologia |
|---|---|
| Linguagem / build | Java 25 (LTS) · Maven 3.10.3 (Maven Wrapper incluído) |
| Framework | Spring Boot 4.2.0 (Spring Framework 7.1) |
| Persistência | Spring Data JPA / Hibernate 7.4 · PostgreSQL · Flyway 12.11 |
| Modularidade | Spring Modulith 2.2.0 (core, JPA, actuator, observability) |
| Segurança | Spring Security 7.2 + JWT RS256 emitido pela aplicação (`JwtEncoder`) e validado pelo OAuth2 Resource Server (ADR-014) · Validation |
| API | Spring Web MVC · SpringDoc OpenAPI 3.2.1 (Swagger UI) |
| Armazenamento de documentos | Disco local (padrão) ou S3 compatível (AWS SDK v2: S3, MinIO, R2), escolhido por `juridora.armazenamento.tipo` (ADR-017) |
| Observabilidade | Spring Boot Actuator |
| Testes | JUnit 6 · Testcontainers 2 (PostgreSQL) · Spring Modulith Test · ArchUnit 1.5.1 (via Spring Modulith) · JaCoCo |

Versões não declaradas no `pom.xml` são as gerenciadas pelo Spring Boot 4.2.0. H2 não é usado: o RLS só é testado no PostgreSQL real.

## Como executar

Pré-requisitos: JDK 25 e Docker em execução.

```bash
./mvnw spring-boot:test-run              # sobe a aplicação com PostgreSQL via Testcontainers
./mvnw verify                            # compila e executa todos os testes, unitários (*Test) e de integração (*IT); relatório JaCoCo em target/site/jacoco
./mvnw test -Dtest="ModularidadeTest,CamadasTest"  # só os testes de arquitetura (não precisa de Docker)
```

No Windows, use `mvnw.cmd`. No IntelliJ, execute `TestJuridoraApiApplication` (em `src/test/java`) para subir com o banco do Testcontainers, ou `JuridoraApiApplication` com o perfil `local` (abaixo).

### PostgreSQL local (Docker Compose)

Banco persistente, com nome fixo, para desenvolvimento e acesso pelo IntelliJ/pgAdmin:

```bash
cp docker/.env.example docker/.env                        # uma vez; troque as senhas
docker compose -f docker/docker-compose.yml up -d          # sobe o contêiner juridora-postgres
./mvnw spring-boot:run -Dspring-boot.run.profiles=local    # aplicação usando esse banco
docker compose -f docker/docker-compose.yml down           # para (mantém os dados)
docker compose -f docker/docker-compose.yml down -v        # para e apaga os dados
```

Para subir também a API em contêiner (imagem do `Dockerfile` multi-stage, Temurin 25 JRE), use o perfil `api`; é o jeito usado para rodar o frontend localmente:

```bash
docker compose -f docker/docker-compose.yml --profile api up -d --build   # banco + API em localhost:8080
docker compose -f docker/docker-compose.yml --profile api down
```

| Item | Valor |
|---|---|
| Contêiner / imagem | `juridora-postgres` / `postgres:18.7` (com `--profile api`, também `juridora-api` / `juridora-api:local`) |
| Host / porta / banco | `localhost` / `5432` / `juridora` |
| Superusuário (só administração) | `postgres` / `POSTGRES_PASSWORD` |
| Flyway (dono das tabelas) | `app_owner` / `APP_OWNER_SENHA` |
| Aplicação (sem `BYPASSRLS`, só DML) | `app_user` / `APP_USER_SENHA` |
| Volume de dados | `juridora-postgres-dados` |

Senhas, portas e chaves do JWT ficam em `docker/.env`, que **não é versionado** (está no `.gitignore`), copiado de `docker/.env.example`. As três senhas (`POSTGRES_PASSWORD`, `APP_OWNER_SENHA`, `APP_USER_SENHA`) são obrigatórias: sem elas o compose não sobe. Fora do Docker, o perfil `local` ainda aceita `app_owner`/`app_user` como padrão, só para desenvolvimento. O IntelliJ pode carregá-lo na configuração de execução (EnvFile). Os usuários são criados por `docker/postgres/01-criar-usuarios.sh` apenas na primeira criação do volume. Depois de mudar o script ou as senhas, rode `down -v` para recriar o banco.

A documentação da API só existe no perfil `local` e nos testes (`./mvnw spring-boot:test-run`); sem perfil, como em produção, ela fica desligada.

| Endereço | Conteúdo |
|---|---|
| `http://localhost:8080/swagger-ui.html` | Swagger UI |
| `http://localhost:8080/v3/api-docs` | Especificação OpenAPI |
| `http://localhost:8080/actuator/health` | Estado da aplicação |

Configuração completa do ambiente: [`configuracao-do-ambiente.md`](../tcc-ads-ifba/doc-mvp/07-codigo-e-desenvolvimento/configuracao-do-ambiente.md).

## Estrutura

```
tcc-backend-ads-ifba
├── .claude/skills                     ← skills do projeto (arquitetura, Java/Spring) usadas pelo Claude Code
├── .github
│   ├── workflows/ci.yml               ← CI: ./mvnw verify (JDK 25 + Testcontainers) a cada push e PR
│   └── dependabot.yml                 ← atualizações semanais (Maven, actions, docker-compose, Dockerfile)
├── Dockerfile                         ← imagem da API (build com JDK 25, execução com JRE 25, usuário sem privilégios)
├── docker
│   ├── docker-compose.yml             ← juridora-postgres (PostgreSQL 18.7); juridora-api com --profile api
│   ├── .env                           ← senhas, porta e perfil local (não versionado)
│   ├── .env.example                   ← modelo do .env (versionado, sem segredos)
│   └── postgres                       ← scripts de inicialização (usuários app_owner/app_user)
└── src
    ├── main
    │   ├── java/br/com/juridora
    │   │   ├── JuridoraApiApplication.java        ← classe principal (pacote raiz)
    │   │   ├── compartilhado          ← módulo aberto (shared kernel): tipos base, exceções, TenantContext, segurança, armazenamento, exportação
    │   │   │   ├── dominio
    │   │   │   ├── excecao
    │   │   │   ├── armazenamento      ← porta ArmazenamentoDeArquivos (documentos e pacotes de portabilidade)
    │   │   │   ├── exportacao         ← contrato FonteDeExportacao (cada módulo exporta as suas tabelas)
    │   │   │   └── infraestrutura
    │   │   │       ├── armazenamento  ← adaptadores de disco e S3
    │   │   │       ├── exportacao     ← LeitorDeTabelas (JDBC com cursor, só o tenant da transação)
    │   │   │       ├── tenant
    │   │   │       ├── seguranca
    │   │   │       └── web
    │   │   ├── identidade             ← simplificado
    │   │   ├── escritorio             ← DDD completo
    │   │   ├── autorizacao            ← DDD completo
    │   │   ├── cliente                ← simplificado
    │   │   ├── processo               ← DDD completo
    │   │   ├── atividade              ← DDD completo
    │   │   ├── financeiro             ← DDD completo
    │   │   ├── documento              ← simplificado (armazenamento em compartilhado.armazenamento)
    │   │   ├── notificacao            ← simplificado (+ entrada/evento, saida/email)
    │   │   ├── auditoria              ← simplificado (+ entrada/evento)
    │   │   ├── portabilidade          ← simplificado: backup e exportação (HU35), pacote ZIP gerado em segundo plano
    │   │   └── painel                 ← dashboard (HU26): aplicacao + adaptador/entrada/web, só leitura pelas APIs dos demais
    │   └── resources
    │       ├── application.yaml       ← configuração (perfis em application-{perfil}.yaml)
    │       ├── application-local.yaml ← perfil local: banco do docker-compose
    │       └── db/migration           ← migrações Flyway (V{n}__descricao.sql), com RLS; V1 = event_publication (Spring Modulith), V2 = escritorio, … V31 (a mais recente)
    └── test
        ├── java/br/com/juridora
        │   ├── TestcontainersConfiguration.java     ← PostgreSQL em contêiner; Flyway como app_owner, aplicação como app_user (sem BYPASSRLS)
        │   ├── TestJuridoraApiApplication.java      ← executa a aplicação com o Testcontainers
        │   ├── arquitetura            ← ModularidadeTest (fronteiras entre módulos) e CamadasTest (ArchUnit: camadas dentro do módulo)
        │   ├── isolamento             ← IsolamentoMultiTenantIT: @TenantId e RLS (HU03)
        │   └── <um pacote por módulo>
        └── resources
            └── db/migration-teste     ← tabela registro_isolamento, usada só nos testes de isolamento
```

### Módulo com DDD tático completo

`escritorio`, `autorizacao`, `processo`, `atividade`, `financeiro`:

```
processo
├── (pacote raiz)                      ← API pública: ProcessoApi e eventos publicados
├── dominio
│   ├── modelo                         ← agregados, entidades, value objects
│   ├── servico                        ← serviços de domínio
│   └── repositorio                    ← portas de saída
├── aplicacao
│   ├── casodeuso                      ← portas de entrada (*UseCase) e implementações
│   ├── comando                        ← *Command
│   └── consulta                       ← *Query
├── adaptador
│   ├── entrada/web                    ← controllers REST, *Request/*Response
│   └── saida/persistencia             ← implementações JPA das portas
└── configuracao
```

### Módulo simplificado

`identidade`, `cliente`, `documento`, `notificacao`, `auditoria`, `portabilidade` e `painel` (este só leitura, sem tabelas nem domínio):

```
cliente
├── (pacote raiz)                      ← ClienteApi e eventos publicados
├── dominio
├── aplicacao
├── adaptador
│   ├── entrada/web
│   └── saida/persistencia
└── configuracao                       ← quando necessário
```

### Regras de dependência

- Fluxo: adaptador de entrada → porta de entrada → aplicação → domínio → porta de saída → adaptador de saída.
- Um módulo acessa outro **somente pela API pública** (pacote raiz); nunca importa `dominio`, `aplicacao` ou `adaptador` de outro módulo.
- Cada módulo é dono das suas tabelas: sem JOIN nem relacionamento JPA entre módulos (referência apenas por ID).
- Efeitos colaterais (notificação, auditoria) por **eventos de domínio**.
- O `tenant_id` vem **somente do JWT**; toda tabela de negócio tem `tenant_id` e política de RLS criada no Flyway.

Cada pacote contém um `package-info.java` que descreve sua responsabilidade (e mantém as pastas versionadas no Git).
