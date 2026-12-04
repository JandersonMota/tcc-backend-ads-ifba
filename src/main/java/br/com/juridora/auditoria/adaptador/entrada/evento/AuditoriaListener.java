package br.com.juridora.auditoria.adaptador.entrada.evento;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeAlteradaEvent;
import br.com.juridora.atividade.AtividadeAssumidaEvent;
import br.com.juridora.atividade.AtividadeComentadaEvent;
import br.com.juridora.atividade.AtividadeCriadaEvent;
import br.com.juridora.atividade.AtividadeDelegadaEvent;
import br.com.juridora.atividade.AtividadeExcluidaEvent;
import br.com.juridora.atividade.AtividadeStatusAlteradoEvent;
import br.com.juridora.atividade.EquipeAlteradaEvent;
import br.com.juridora.atividade.EquipeCriadaEvent;
import br.com.juridora.atividade.EquipeExcluidaEvent;
import br.com.juridora.atividade.EquipeMembrosAlteradosEvent;
import br.com.juridora.auditoria.aplicacao.RegistrarAuditoriaServico;
import br.com.juridora.auditoria.dominio.AcaoAuditoria;
import br.com.juridora.auditoria.dominio.NovoRegistroAuditoria;
import br.com.juridora.autorizacao.GrupoCriadoEvent;
import br.com.juridora.autorizacao.GrupoExcluidoEvent;
import br.com.juridora.autorizacao.GrupoRenomeadoEvent;
import br.com.juridora.autorizacao.PermissoesDoGrupoAlteradasEvent;
import br.com.juridora.autorizacao.PermissoesIndividuaisAlteradasEvent;
import br.com.juridora.cliente.ClienteAlteradoEvent;
import br.com.juridora.cliente.ClienteCadastradoEvent;
import br.com.juridora.cliente.ClienteDesativadoEvent;
import br.com.juridora.cliente.ClienteExcluidoEvent;
import br.com.juridora.cliente.ClienteReativadoEvent;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.documento.DocumentoAnexadoEvent;
import br.com.juridora.documento.DocumentoExcluidoEvent;
import br.com.juridora.escritorio.EscritorioAlteradoEvent;
import br.com.juridora.escritorio.EscritorioCadastradoEvent;
import br.com.juridora.financeiro.CategoriaCriadaEvent;
import br.com.juridora.financeiro.CategoriaExcluidaEvent;
import br.com.juridora.financeiro.CategoriaRenomeadaEvent;
import br.com.juridora.financeiro.CentroCustoCriadoEvent;
import br.com.juridora.financeiro.CentroCustoExcluidoEvent;
import br.com.juridora.financeiro.CentroCustoRenomeadoEvent;
import br.com.juridora.financeiro.ContaAlteradaEvent;
import br.com.juridora.financeiro.ContaCanceladaEvent;
import br.com.juridora.financeiro.ContaExcluidaEvent;
import br.com.juridora.financeiro.ContaRegistradaEvent;
import br.com.juridora.financeiro.ContratoAlteradoEvent;
import br.com.juridora.financeiro.ContratoExcluidoEvent;
import br.com.juridora.financeiro.ContratoRegistradoEvent;
import br.com.juridora.financeiro.ContratoStatusAlteradoEvent;
import br.com.juridora.financeiro.HonorarioAlteradoEvent;
import br.com.juridora.financeiro.HonorarioExcluidoEvent;
import br.com.juridora.financeiro.HonorarioRegistradoEvent;
import br.com.juridora.financeiro.LancamentoAlteradoEvent;
import br.com.juridora.financeiro.LancamentoExcluidoEvent;
import br.com.juridora.financeiro.LancamentoRegistradoEvent;
import br.com.juridora.financeiro.PagamentoEstornadoEvent;
import br.com.juridora.financeiro.PagamentoRegistradoEvent;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.TipoLancamento;
import br.com.juridora.identidade.UsuarioAlteradoEvent;
import br.com.juridora.identidade.UsuarioCadastradoEvent;
import br.com.juridora.identidade.UsuarioDesativadoEvent;
import br.com.juridora.identidade.UsuarioGrupoAlteradoEvent;
import br.com.juridora.identidade.UsuarioReativadoEvent;
import br.com.juridora.portabilidade.ArquivoDePortabilidadeBaixadoEvent;
import br.com.juridora.portabilidade.PortabilidadeSolicitadaEvent;
import br.com.juridora.processo.ProcessoAdvogadosAlteradosEvent;
import br.com.juridora.processo.ProcessoAlteradoEvent;
import br.com.juridora.processo.ProcessoCadastradoEvent;
import br.com.juridora.processo.ProcessoClientesAlteradosEvent;
import br.com.juridora.processo.ProcessoExcluidoEvent;
import br.com.juridora.processo.ProcessoAudienciaAgendadaEvent;
import br.com.juridora.processo.ProcessoAudienciaAlteradaEvent;
import br.com.juridora.processo.ProcessoAudienciaRemovidaEvent;
import br.com.juridora.processo.ProcessoAudienciaStatusAlteradoEvent;
import br.com.juridora.processo.ProcessoMovimentacaoAlteradaEvent;
import br.com.juridora.processo.ProcessoPrazoAlteradoEvent;
import br.com.juridora.processo.ProcessoPrazoRegistradoEvent;
import br.com.juridora.processo.ProcessoPrazoRemovidoEvent;
import br.com.juridora.processo.ProcessoPrazoStatusAlteradoEvent;
import br.com.juridora.processo.ProcessoMovimentacaoRegistradaEvent;
import br.com.juridora.processo.ProcessoMovimentacaoRemovidaEvent;
import br.com.juridora.processo.ProcessoParteAdicionadaEvent;
import br.com.juridora.processo.ProcessoParteAlteradaEvent;
import br.com.juridora.processo.ProcessoParteRemovidaEvent;
import br.com.juridora.processo.ProcessoStatusAlteradoEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Adaptador de entrada da auditoria (HU12, ADR-007): converte cada evento de domínio em um
 * registro com quem, quando, o quê e os valores antes e depois (RN24).
 * <p>
 * Roda depois do commit da operação, em outra thread ({@code @Async}): falha ao auditar não
 * desfaz nem atrasa a operação. A entrega fica no Event Publication Registry do Spring
 * Modulith; se a gravação falhar, a publicação continua pendente e é reentregue ao reiniciar
 * (a gravação ignora o mesmo fato repetido). Sem JWT nesta thread, o tenant vem do evento.
 */
@Component
class AuditoriaListener {

	private final TenantContext tenantContext;
	private final RegistrarAuditoriaServico registrar;

	AuditoriaListener(TenantContext tenantContext, RegistrarAuditoriaServico registrar) {
		this.tenantContext = tenantContext;
		this.registrar = registrar;
	}

	// ------------------------------------------------------------ escritorio

	@Async
	@TransactionalEventListener
	void aoCadastrarEscritorio(EscritorioCadastradoEvent evento) {
		// Cadastro público: ainda não existe usuário. O USUARIO_CADASTRADO do proprietário,
		// gravado na mesma transação, identifica quem fez.
		registrar(evento.tenantId(), null, AcaoAuditoria.ESCRITORIO_CADASTRADO, evento.tenantId(),
				evento.ocorridoEm(), null, dados("nome", evento.nome()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarEscritorio(EscritorioAlteradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.ESCRITORIO_ALTERADO, evento.tenantId(),
				evento.ocorridoEm(), dados("nome", evento.nomeAnterior()), dados("nome", evento.nomeNovo()));
	}

	// ------------------------------------------------------------ identidade

	@Async
	@TransactionalEventListener
	void aoCadastrarUsuario(UsuarioCadastradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_CADASTRADO, evento.usuarioId(),
				evento.ocorridoEm(), null, dados("nome", evento.nome(), "email", evento.email(),
						"grupoId", evento.grupoId(), "proprietario", evento.proprietario(), "ativo", true));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarUsuario(UsuarioAlteradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_ALTERADO, evento.usuarioId(),
				evento.ocorridoEm(), dados("nome", evento.nomeAnterior(), "email", evento.emailAnterior()),
				dados("nome", evento.nomeNovo(), "email", evento.emailNovo()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarPermissoesIndividuais(PermissoesIndividuaisAlteradasEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_PERMISSOES_ALTERADAS,
				evento.usuarioId(), evento.ocorridoEm(),
				dados("concedidas", ordenadas(evento.concedidasAnteriores()),
						"revogadas", ordenadas(evento.revogadasAnteriores())),
				dados("concedidas", ordenadas(evento.concedidas()), "revogadas", ordenadas(evento.revogadas())));
	}

	@Async
	@TransactionalEventListener
	void aoTrocarGrupo(UsuarioGrupoAlteradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_GRUPO_ALTERADO, evento.usuarioId(),
				evento.ocorridoEm(), dados("grupoId", evento.grupoAnteriorId()), dados("grupoId", evento.grupoNovoId()));
	}

	@Async
	@TransactionalEventListener
	void aoDesativarUsuario(UsuarioDesativadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_DESATIVADO, evento.usuarioId(),
				evento.ocorridoEm(), dados("ativo", true), dados("ativo", false));
	}

	@Async
	@TransactionalEventListener
	void aoReativarUsuario(UsuarioReativadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_REATIVADO, evento.usuarioId(),
				evento.ocorridoEm(), dados("ativo", false), dados("ativo", true));
	}

	// ----------------------------------------------------------- autorizacao

	@Async
	@TransactionalEventListener
	void aoCriarGrupo(GrupoCriadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.GRUPO_CRIADO, evento.grupoId(),
				evento.ocorridoEm(), null, dados("nome", evento.nome(), "permissoes", ordenadas(evento.permissoes())));
	}

	@Async
	@TransactionalEventListener
	void aoRenomearGrupo(GrupoRenomeadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.GRUPO_RENOMEADO, evento.grupoId(),
				evento.ocorridoEm(), dados("nome", evento.nomeAnterior()), dados("nome", evento.nomeNovo()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarPermissoes(PermissoesDoGrupoAlteradasEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.GRUPO_PERMISSOES_ALTERADAS,
				evento.grupoId(), evento.ocorridoEm(), dados("permissoes", ordenadas(evento.anteriores())),
				dados("permissoes", ordenadas(evento.atuais())));
	}

	@Async
	@TransactionalEventListener
	void aoExcluirGrupo(GrupoExcluidoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.GRUPO_EXCLUIDO, evento.grupoId(),
				evento.ocorridoEm(), dados("nome", evento.nome()), null);
	}

	// --------------------------------------------------------------- cliente

	@Async
	@TransactionalEventListener
	void aoCadastrarCliente(ClienteCadastradoEvent evento) {
		Map<String, Object> depois = informados(evento.dados().campos());
		depois.put("ativo", true);
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CLIENTE_CADASTRADO, evento.clienteId(),
				evento.ocorridoEm(), null, depois);
	}

	@Async
	@TransactionalEventListener
	void aoAlterarCliente(ClienteAlteradoEvent evento) {
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CLIENTE_ALTERADO,
				evento.clienteId(), evento.ocorridoEm(), evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoDesativarCliente(ClienteDesativadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CLIENTE_DESATIVADO, evento.clienteId(),
				evento.ocorridoEm(), dados("ativo", true), dados("ativo", false));
	}

	@Async
	@TransactionalEventListener
	void aoReativarCliente(ClienteReativadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CLIENTE_REATIVADO, evento.clienteId(),
				evento.ocorridoEm(), dados("ativo", false), dados("ativo", true));
	}

	@Async
	@TransactionalEventListener
	void aoExcluirCliente(ClienteExcluidoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CLIENTE_EXCLUIDO, evento.clienteId(),
				evento.ocorridoEm(), dados("tipo", evento.tipo(), "nome", evento.nome(), "documento",
						evento.documento()), null);
	}

	// -------------------------------------------------------------- processos

	@Async
	@TransactionalEventListener
	void aoCadastrarProcesso(ProcessoCadastradoEvent evento) {
		Map<String, Object> depois = informados(evento.dados().campos());
		depois.put("status", "ATIVO");
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PROCESSO_CADASTRADO, evento.processoId(),
				evento.ocorridoEm(), null, depois);
	}

	@Async
	@TransactionalEventListener
	void aoAlterarProcesso(ProcessoAlteradoEvent evento) {
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PROCESSO_ALTERADO,
				evento.processoId(), evento.ocorridoEm(), evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoMudarStatusDoProcesso(ProcessoStatusAlteradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PROCESSO_STATUS_ALTERADO,
				evento.processoId(), evento.ocorridoEm(), dados("status", evento.statusAnterior()),
				dados("status", evento.statusNovo()));
	}

	@Async
	@TransactionalEventListener
	void aoExcluirProcesso(ProcessoExcluidoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PROCESSO_EXCLUIDO, evento.processoId(),
				evento.ocorridoEm(), dados("numeroCnj", evento.numeroCnj()), null);
	}

	// ------------------------------------------------- envolvidos do processo (HU15)
	// A entidade é o processo: o histórico dele mostra quem entrou e saiu. Nas partes, o parteId
	// vai nos dados, para distinguir partes com o mesmo nome.

	@Async
	@TransactionalEventListener
	void aoAlterarClientesDoProcesso(ProcessoClientesAlteradosEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PROCESSO_CLIENTES_ALTERADOS,
				evento.processoId(), evento.ocorridoEm(), dados("clienteIds", ordenados(evento.anteriores())),
				dados("clienteIds", ordenados(evento.atuais())));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarAdvogadosDoProcesso(ProcessoAdvogadosAlteradosEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PROCESSO_ADVOGADOS_ALTERADOS,
				evento.processoId(), evento.ocorridoEm(), dados("advogadoIds", ordenados(evento.anteriores())),
				dados("advogadoIds", ordenados(evento.atuais())));
	}

	@Async
	@TransactionalEventListener
	void aoAdicionarParte(ProcessoParteAdicionadaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PROCESSO_PARTE_ADICIONADA,
				evento.processoId(), evento.ocorridoEm(), null, comParte(evento.parteId(),
						informados(evento.dados().campos())));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarParte(ProcessoParteAlteradaEvent evento) {
		registrarAlteracaoDoItem(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PROCESSO_PARTE_ALTERADA,
				evento.processoId(), evento.ocorridoEm(), "parteId", evento.parteId(), evento.anteriores().campos(),
				evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoRemoverParte(ProcessoParteRemovidaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PROCESSO_PARTE_REMOVIDA,
				evento.processoId(), evento.ocorridoEm(), comParte(evento.parteId(),
						informados(evento.dados().campos())), null);
	}

	// ------------------------------------------------------ movimentações (HU16)

	@Async
	@TransactionalEventListener
	void aoRegistrarMovimentacao(ProcessoMovimentacaoRegistradaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.MOVIMENTACAO_REGISTRADA,
				evento.processoId(), evento.ocorridoEm(), null,
				comItem("movimentacaoId", evento.movimentacaoId(), evento.dados().campos()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarMovimentacao(ProcessoMovimentacaoAlteradaEvent evento) {
		registrarAlteracaoDoItem(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.MOVIMENTACAO_ALTERADA,
				evento.processoId(), evento.ocorridoEm(), "movimentacaoId", evento.movimentacaoId(),
				evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoRemoverMovimentacao(ProcessoMovimentacaoRemovidaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.MOVIMENTACAO_REMOVIDA,
				evento.processoId(), evento.ocorridoEm(),
				comItem("movimentacaoId", evento.movimentacaoId(), evento.dados().campos()), null);
	}

	// ------------------------------------------------ prazos e audiências (HU27)

	@Async
	@TransactionalEventListener
	void aoRegistrarPrazo(ProcessoPrazoRegistradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PRAZO_REGISTRADO, evento.processoId(),
				evento.ocorridoEm(), null, comItem("prazoId", evento.prazoId(), informados(evento.dados().campos())));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarPrazo(ProcessoPrazoAlteradoEvent evento) {
		registrarAlteracaoDoItem(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PRAZO_ALTERADO,
				evento.processoId(), evento.ocorridoEm(), "prazoId", evento.prazoId(), evento.anteriores().campos(),
				evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoMudarStatusDoPrazo(ProcessoPrazoStatusAlteradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PRAZO_STATUS_ALTERADO, evento.processoId(),
				evento.ocorridoEm(), comItem("prazoId", evento.prazoId(), Map.of("status", evento.statusAnterior())),
				comItem("prazoId", evento.prazoId(), Map.of("status", evento.statusAtual())));
	}

	@Async
	@TransactionalEventListener
	void aoRemoverPrazo(ProcessoPrazoRemovidoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PRAZO_REMOVIDO, evento.processoId(),
				evento.ocorridoEm(), comItem("prazoId", evento.prazoId(), informados(evento.dados().campos())), null);
	}

	@Async
	@TransactionalEventListener
	void aoAgendarAudiencia(ProcessoAudienciaAgendadaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.AUDIENCIA_AGENDADA, evento.processoId(),
				evento.ocorridoEm(), null,
				comItem("audienciaId", evento.audienciaId(), informados(evento.dados().campos())));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarAudiencia(ProcessoAudienciaAlteradaEvent evento) {
		registrarAlteracaoDoItem(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.AUDIENCIA_ALTERADA,
				evento.processoId(), evento.ocorridoEm(), "audienciaId", evento.audienciaId(),
				evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoMudarStatusDaAudiencia(ProcessoAudienciaStatusAlteradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.AUDIENCIA_STATUS_ALTERADO,
				evento.processoId(), evento.ocorridoEm(),
				comItem("audienciaId", evento.audienciaId(), Map.of("status", evento.statusAnterior())),
				comItem("audienciaId", evento.audienciaId(), Map.of("status", evento.statusAtual())));
	}

	@Async
	@TransactionalEventListener
	void aoRemoverAudiencia(ProcessoAudienciaRemovidaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.AUDIENCIA_REMOVIDA, evento.processoId(),
				evento.ocorridoEm(), comItem("audienciaId", evento.audienciaId(), informados(evento.dados().campos())),
				null);
	}

	// ------------------------------------------------------------ atividades (HU18)

	@Async
	@TransactionalEventListener
	void aoCriarAtividade(AtividadeCriadaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.ATIVIDADE_CRIADA, evento.atividadeId(),
				evento.ocorridoEm(), null, informados(evento.dados().campos()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarAtividade(AtividadeAlteradaEvent evento) {
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.ATIVIDADE_ALTERADA,
				evento.atividadeId(), evento.ocorridoEm(), evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoExcluirAtividade(AtividadeExcluidaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.ATIVIDADE_EXCLUIDA, evento.atividadeId(),
				evento.ocorridoEm(), informados(evento.dados().campos()), null);
	}

	@Async
	@TransactionalEventListener
	void aoDelegarAtividade(AtividadeDelegadaEvent evento) {
		Map<String, Object> antes = dados("responsavelId", evento.responsavelAnterior());
		Map<String, Object> depois = dados("responsavelId", evento.responsavelId());
		// A equipe (HU28) só entra no registro quando a delegação envolve uma.
		if (evento.equipeAnterior() != null || evento.equipeId() != null) {
			antes.putAll(dados("equipeId", evento.equipeAnterior()));
			depois.putAll(dados("equipeId", evento.equipeId()));
		}
		registrar(evento.tenantId(), evento.delegadoPor(), AcaoAuditoria.ATIVIDADE_DELEGADA, evento.atividadeId(),
				evento.ocorridoEm(), antes, depois);
	}

	@Async
	@TransactionalEventListener
	void aoAssumirAtividade(AtividadeAssumidaEvent evento) {
		registrar(evento.tenantId(), evento.responsavelId(), AcaoAuditoria.ATIVIDADE_ASSUMIDA, evento.atividadeId(),
				evento.ocorridoEm(), dados("responsavelId", null),
				dados("responsavelId", evento.responsavelId(), "equipeId", evento.equipeId()));
	}

	@Async
	@TransactionalEventListener
	void aoComentarAtividade(AtividadeComentadaEvent evento) {
		registrar(evento.tenantId(), evento.autorId(), AcaoAuditoria.ATIVIDADE_COMENTADA, evento.atividadeId(),
				evento.ocorridoEm(), null, dados("comentarioId", evento.comentarioId(), "texto", evento.texto()));
	}

	// ------------------------------------------------------------- equipes (HU28)

	@Async
	@TransactionalEventListener
	void aoCriarEquipe(EquipeCriadaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.EQUIPE_CRIADA, evento.equipeId(),
				evento.ocorridoEm(), null, informados(dados("nome", evento.nome(), "descricao", evento.descricao(),
						"membroIds", ordenados(evento.membroIds()))));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarEquipe(EquipeAlteradaEvent evento) {
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.EQUIPE_ALTERADA, evento.equipeId(),
				evento.ocorridoEm(), dados("nome", evento.nomeAnterior(), "descricao", evento.descricaoAnterior()),
				dados("nome", evento.nome(), "descricao", evento.descricao()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarMembrosDaEquipe(EquipeMembrosAlteradosEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.EQUIPE_MEMBROS_ALTERADOS, evento.equipeId(),
				evento.ocorridoEm(), dados("membroIds", ordenados(evento.anteriores())),
				dados("membroIds", ordenados(evento.atuais())));
	}

	@Async
	@TransactionalEventListener
	void aoExcluirEquipe(EquipeExcluidaEvent evento) {
		Map<String, Object> antes = informados(dados("nome", evento.nome(), "descricao", evento.descricao(),
				"membroIds", ordenados(evento.membroIds())));
		antes.put("atividadesDesvinculadas", evento.atividadesDesvinculadas());
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.EQUIPE_EXCLUIDA, evento.equipeId(),
				evento.ocorridoEm(), antes, null);
	}

	@Async
	@TransactionalEventListener
	void aoMudarStatusDaAtividade(AtividadeStatusAlteradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.ATIVIDADE_STATUS_ALTERADO,
				evento.atividadeId(), evento.ocorridoEm(), dados("status", evento.anterior()),
				dados("status", evento.atual(), "acao", evento.acao()));
	}

	// ------------------------------------------------------------ honorários (HU22)

	@Async
	@TransactionalEventListener
	void aoRegistrarHonorario(HonorarioRegistradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.HONORARIO_REGISTRADO, evento.honorarioId(),
				evento.ocorridoEm(), null, informados(evento.dados().campos()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarHonorario(HonorarioAlteradoEvent evento) {
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.HONORARIO_ALTERADO,
				evento.honorarioId(), evento.ocorridoEm(), evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoExcluirHonorario(HonorarioExcluidoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.HONORARIO_EXCLUIDO, evento.honorarioId(),
				evento.ocorridoEm(), informados(evento.dados().campos()), null);
	}

	// ------------------------------------------------------------ contratos (HU31)

	@Async
	@TransactionalEventListener
	void aoRegistrarContrato(ContratoRegistradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CONTRATO_REGISTRADO, evento.contratoId(),
				evento.ocorridoEm(), null, informados(evento.dados().campos()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarContrato(ContratoAlteradoEvent evento) {
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CONTRATO_ALTERADO,
				evento.contratoId(), evento.ocorridoEm(), evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoMudarStatusDoContrato(ContratoStatusAlteradoEvent evento) {
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CONTRATO_STATUS_ALTERADO,
				evento.contratoId(), evento.ocorridoEm(), evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoExcluirContrato(ContratoExcluidoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CONTRATO_EXCLUIDO, evento.contratoId(),
				evento.ocorridoEm(), informados(evento.dados().campos()), null);
	}

	// -------------------------------------------------------------- documentos (HU33)

	@Async
	@TransactionalEventListener
	void aoAnexarDocumento(DocumentoAnexadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.DOCUMENTO_ANEXADO, evento.documentoId(),
				evento.ocorridoEm(), null, informados(evento.dados().campos()));
	}

	@Async
	@TransactionalEventListener
	void aoExcluirDocumento(DocumentoExcluidoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.DOCUMENTO_EXCLUIDO, evento.documentoId(),
				evento.ocorridoEm(), informados(evento.dados().campos()), null);
	}

	// ------------------------------------------------------- portabilidade (HU35)

	@Async
	@TransactionalEventListener
	void aoSolicitarPortabilidade(PortabilidadeSolicitadaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PORTABILIDADE_SOLICITADA, evento.solicitacaoId(),
				evento.ocorridoEm(), null,
				dados("tipo", evento.tipo(), "formato", evento.formato(), "conjuntos", evento.conjuntos()));
	}

	@Async
	@TransactionalEventListener
	void aoBaixarArquivoDePortabilidade(ArquivoDePortabilidadeBaixadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.PORTABILIDADE_BAIXADA, evento.solicitacaoId(),
				evento.ocorridoEm(), null, dados("tipo", evento.tipo()));
	}

	// -------------------------------------------------------------- contas (HU23)

	@Async
	@TransactionalEventListener
	void aoRegistrarConta(ContaRegistradaEvent evento) {
		AcaoAuditoria acao = evento.tipo() == TipoConta.RECEBER ? AcaoAuditoria.CONTA_RECEBER_REGISTRADA
				: AcaoAuditoria.CONTA_PAGAR_REGISTRADA;
		registrar(evento.tenantId(), evento.executadoPor(), acao, evento.contaId(), evento.ocorridoEm(), null,
				informados(evento.dados().campos()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarConta(ContaAlteradaEvent evento) {
		AcaoAuditoria acao = evento.tipo() == TipoConta.RECEBER ? AcaoAuditoria.CONTA_RECEBER_ALTERADA
				: AcaoAuditoria.CONTA_PAGAR_ALTERADA;
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), acao, evento.contaId(), evento.ocorridoEm(),
				evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoCancelarConta(ContaCanceladaEvent evento) {
		AcaoAuditoria acao = evento.tipo() == TipoConta.RECEBER ? AcaoAuditoria.CONTA_RECEBER_CANCELADA
				: AcaoAuditoria.CONTA_PAGAR_CANCELADA;
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), acao, evento.contaId(), evento.ocorridoEm(),
				evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoExcluirConta(ContaExcluidaEvent evento) {
		AcaoAuditoria acao = evento.tipo() == TipoConta.RECEBER ? AcaoAuditoria.CONTA_RECEBER_EXCLUIDA
				: AcaoAuditoria.CONTA_PAGAR_EXCLUIDA;
		registrar(evento.tenantId(), evento.executadoPor(), acao, evento.contaId(), evento.ocorridoEm(),
				informados(evento.dados().campos()), null);
	}

	// ---------------------------------------------------------- pagamentos (HU24)

	/** Na entidade da conta, como as movimentações ficam no processo. */
	@Async
	@TransactionalEventListener
	void aoRegistrarPagamento(PagamentoRegistradoEvent evento) {
		AcaoAuditoria acao = evento.tipo() == TipoConta.RECEBER ? AcaoAuditoria.RECEBIMENTO_REGISTRADO
				: AcaoAuditoria.PAGAMENTO_REGISTRADO;
		registrar(evento.tenantId(), evento.executadoPor(), acao, evento.contaId(), evento.ocorridoEm(), null,
				informados(evento.dados().campos()));
	}

	@Async
	@TransactionalEventListener
	void aoEstornarPagamento(PagamentoEstornadoEvent evento) {
		AcaoAuditoria acao = evento.tipo() == TipoConta.RECEBER ? AcaoAuditoria.RECEBIMENTO_ESTORNADO
				: AcaoAuditoria.PAGAMENTO_ESTORNADO;
		registrar(evento.tenantId(), evento.executadoPor(), acao, evento.contaId(), evento.ocorridoEm(),
				informados(evento.dados().campos()), null);
	}

	// ------------------------------------------- receitas e despesas avulsas (HU25)

	@Async
	@TransactionalEventListener
	void aoRegistrarLancamento(LancamentoRegistradoEvent evento) {
		AcaoAuditoria acao = evento.tipo() == TipoLancamento.RECEITA ? AcaoAuditoria.RECEITA_REGISTRADA
				: AcaoAuditoria.DESPESA_REGISTRADA;
		registrar(evento.tenantId(), evento.executadoPor(), acao, evento.lancamentoId(), evento.ocorridoEm(), null,
				informados(evento.dados().campos()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarLancamento(LancamentoAlteradoEvent evento) {
		AcaoAuditoria acao = evento.tipo() == TipoLancamento.RECEITA ? AcaoAuditoria.RECEITA_ALTERADA
				: AcaoAuditoria.DESPESA_ALTERADA;
		registrarAlteracao(evento.tenantId(), evento.executadoPor(), acao, evento.lancamentoId(), evento.ocorridoEm(),
				evento.anteriores().campos(), evento.atuais().campos());
	}

	@Async
	@TransactionalEventListener
	void aoExcluirLancamento(LancamentoExcluidoEvent evento) {
		AcaoAuditoria acao = evento.tipo() == TipoLancamento.RECEITA ? AcaoAuditoria.RECEITA_EXCLUIDA
				: AcaoAuditoria.DESPESA_EXCLUIDA;
		registrar(evento.tenantId(), evento.executadoPor(), acao, evento.lancamentoId(), evento.ocorridoEm(),
				informados(evento.dados().campos()), null);
	}

	// ---------------------------------------- categorias e centros de custo (HU31)

	@Async
	@TransactionalEventListener
	void aoCriarCategoria(CategoriaCriadaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CATEGORIA_CRIADA, evento.categoriaId(),
				evento.ocorridoEm(), null, dados("nome", evento.nome(), "tipo", evento.tipo()));
	}

	@Async
	@TransactionalEventListener
	void aoRenomearCategoria(CategoriaRenomeadaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CATEGORIA_RENOMEADA, evento.categoriaId(),
				evento.ocorridoEm(), dados("nome", evento.nomeAnterior()), dados("nome", evento.nome()));
	}

	@Async
	@TransactionalEventListener
	void aoExcluirCategoria(CategoriaExcluidaEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CATEGORIA_EXCLUIDA, evento.categoriaId(),
				evento.ocorridoEm(), dados("nome", evento.nome(), "tipo", evento.tipo()), null);
	}

	@Async
	@TransactionalEventListener
	void aoCriarCentroCusto(CentroCustoCriadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CENTRO_CUSTO_CRIADO, evento.centroCustoId(),
				evento.ocorridoEm(), null, dados("nome", evento.nome()));
	}

	@Async
	@TransactionalEventListener
	void aoRenomearCentroCusto(CentroCustoRenomeadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CENTRO_CUSTO_RENOMEADO,
				evento.centroCustoId(), evento.ocorridoEm(), dados("nome", evento.nomeAnterior()),
				dados("nome", evento.nome()));
	}

	@Async
	@TransactionalEventListener
	void aoExcluirCentroCusto(CentroCustoExcluidoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.CENTRO_CUSTO_EXCLUIDO,
				evento.centroCustoId(), evento.ocorridoEm(), dados("nome", evento.nome()), null);
	}

	// ----------------------------------------------------------------- apoio

	/** Os dados com o {@code parteId} na frente. */
	private static Map<String, Object> comParte(UUID parteId, Map<String, Object> campos) {
		return comItem("parteId", parteId, campos);
	}

	/** Os dados com o ID do item do processo (parte, movimentação) na frente. */
	private static Map<String, Object> comItem(String chave, UUID id, Map<String, Object> campos) {
		Map<String, Object> dados = dados(chave, id);
		dados.putAll(campos);
		return dados;
	}

	/** Alteração de um item do processo: só os campos que mudaram, com o ID do item na frente. */
	private void registrarAlteracaoDoItem(UUID tenantId, UUID usuarioId, AcaoAuditoria acao, UUID processoId,
			Instant ocorridoEm, String chave, UUID itemId, Map<String, Object> anteriores,
			Map<String, Object> atuais) {
		Map<String, Object> antes = new LinkedHashMap<>();
		Map<String, Object> depois = new LinkedHashMap<>();
		anteriores.forEach((campo, valor) -> {
			if (!Objects.equals(valor, atuais.get(campo))) {
				antes.put(campo, valor);
				depois.put(campo, atuais.get(campo));
			}
		});
		registrar(tenantId, usuarioId, acao, processoId, ocorridoEm, comItem(chave, itemId, antes),
				comItem(chave, itemId, depois));
	}

	private static List<String> ordenados(Collection<UUID> ids) {
		return ids.stream().map(UUID::toString).sorted().toList();
	}

	/** Registra só os campos que mudaram; um campo apagado aparece como {@code null} no depois. */
	private void registrarAlteracao(UUID tenantId, UUID usuarioId, AcaoAuditoria acao, UUID entidadeId,
			Instant ocorridoEm, Map<String, Object> anteriores, Map<String, Object> atuais) {
		Map<String, Object> antes = new LinkedHashMap<>();
		Map<String, Object> depois = new LinkedHashMap<>();
		anteriores.forEach((campo, valor) -> {
			if (!Objects.equals(valor, atuais.get(campo))) {
				antes.put(campo, valor);
				depois.put(campo, atuais.get(campo));
			}
		});
		registrar(tenantId, usuarioId, acao, entidadeId, ocorridoEm, antes, depois);
	}

	/** Só os campos com valor (nem nulo nem lista vazia), na mesma ordem. */
	private static Map<String, Object> informados(Map<String, Object> campos) {
		Map<String, Object> informados = new LinkedHashMap<>();
		campos.forEach((campo, valor) -> {
			if (valor != null && !(valor instanceof Collection<?> lista && lista.isEmpty())) {
				informados.put(campo, valor);
			}
		});
		return informados;
	}

	private void registrar(UUID tenantId, UUID usuarioId, AcaoAuditoria acao, UUID entidadeId, Instant ocorridoEm,
			Map<String, Object> antes, Map<String, Object> depois) {
		tenantContext.executarComo(tenantId, usuarioId, () -> registrar
				.registrar(new NovoRegistroAuditoria(usuarioId, acao, entidadeId, ocorridoEm, antes, depois)));
	}

	/** Pares campo, valor, na ordem informada; UUIDs viram texto. */
	private static Map<String, Object> dados(Object... camposEValores) {
		Map<String, Object> dados = new LinkedHashMap<>();
		for (int i = 0; i < camposEValores.length; i += 2) {
			Object valor = camposEValores[i + 1];
			dados.put((String) camposEValores[i], valor instanceof UUID uuid ? uuid.toString() : valor);
		}
		return dados;
	}

	private static List<String> ordenadas(Collection<String> permissoes) {
		return permissoes.stream().sorted().toList();
	}

}
