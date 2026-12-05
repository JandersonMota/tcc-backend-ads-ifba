package br.com.juridora.painel.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeResumo;
import br.com.juridora.financeiro.ContaPendente;
import br.com.juridora.financeiro.PendenciasDeContas;
import br.com.juridora.financeiro.ResumoFinanceiro;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.painel.aplicacao.DadosDoPainel;
import br.com.juridora.processo.AgendaJuridica;
import br.com.juridora.processo.AudienciaResumo;
import io.swagger.v3.oas.annotations.media.Schema;
import org.jspecify.annotations.Nullable;

/** O dashboard nas respostas (HU26); valores com duas casas (RN22). */
record PainelResponse(LocalDate hoje, Clientes clientes, Processos processos, Atividades atividades, Agenda agenda,
		@Schema(description = "Ausente (null) sem FINANCEIRO_VISUALIZAR") @Nullable Financeiro financeiro) {

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	static PainelResponse de(DadosDoPainel painel) {
		var processos = painel.processos();
		var atividades = painel.atividades();
		return new PainelResponse(painel.hoje(), new Clientes(painel.clientesAtivos()),
				new Processos(processos.ativos(), processos.suspensos(), processos.desativados()),
				new Atividades(atividades.pendentes(), atividades.minhas(),
						new Prazos(atividades.prazosVencidos(), atividades.prazosProximos(), painel.prazosAte()),
						painel.minhasAtividades().stream().map(atividade -> Atividade.de(atividade, painel.hoje()))
								.toList()),
				Agenda.de(painel.agenda(), painel.prazosAte()),
				painel.financeiro() == null ? null : Financeiro.de(painel.financeiro(), painel.prazosAte()));
	}

	record Clientes(long ativos) {
	}

	record Processos(long ativos, long suspensos, long desativados) {
	}

	/**
	 * @param pendentes      do escritório (tudo menos concluídas e canceladas)
	 * @param minhasPendentes as pendentes do usuário
	 * @param minhas         as primeiras pendentes do usuário, por prazo e prioridade
	 */
	record Atividades(long pendentes, long minhasPendentes, Prazos prazos, List<Atividade> minhas) {
	}

	/** Prazos das atividades pendentes do escritório: vencidos e de hoje até {@code ate}. */
	record Prazos(long vencidos, long proximos, LocalDate ate) {
	}

	record Atividade(UUID id, String titulo, String status, String prioridade, @Nullable LocalDate prazo,
			boolean atrasada) {

		static Atividade de(AtividadeResumo atividade, LocalDate hoje) {
			return new Atividade(atividade.id(), atividade.titulo(), atividade.status(), atividade.prioridade(),
					atividade.prazo(), atividade.prazo() != null && atividade.prazo().isBefore(hoje));
		}

	}

	/**
	 * Prazos processuais e audiências dos processos ativos (HU27).
	 *
	 * @param ate        último dia da janela dos próximos
	 * @param prazos     prazos pendentes vencidos e de hoje até {@code ate}
	 * @param audiencias audiências agendadas de hoje até {@code ate}, com as primeiras
	 */
	record Agenda(LocalDate ate, PrazosProcessuais prazos, Audiencias audiencias) {

		static Agenda de(AgendaJuridica agenda, LocalDate ate) {
			return new Agenda(ate, new PrazosProcessuais(agenda.prazosVencidos(), agenda.prazosProximos()),
					new Audiencias(agenda.audienciasProximas(),
							agenda.proximasAudiencias().stream().map(Audiencia::de).toList()));
		}

	}

	record PrazosProcessuais(long vencidos, long proximos) {
	}

	/**
	 * @param proximas quantidade de audiências agendadas na janela
	 * @param lista    as primeiras, da mais próxima para a mais distante
	 */
	record Audiencias(long proximas, List<Audiencia> lista) {
	}

	record Audiencia(UUID id, UUID processoId, String numeroCnj, String tipo, OffsetDateTime dataHora,
			@Nullable String local) {

		static Audiencia de(AudienciaResumo audiencia) {
			return new Audiencia(audiencia.id(), audiencia.processoId(), audiencia.numeroCnj(), audiencia.tipo(),
					audiencia.dataHora().atZone(FUSO).toOffsetDateTime(), audiencia.local());
		}

	}

	/**
	 * @param receitas        receitas com data no período (avulsas e geradas por recebimento)
	 * @param despesas        despesas com data no período
	 * @param saldo           receitas menos despesas
	 * @param aReceber        saldos das contas a receber abertas (sem período)
	 * @param aPagar          saldos das contas a pagar abertas (sem período)
	 * @param contasPendentes as primeiras contas atrasadas ou vencendo até {@code vencimentoAte}
	 */
	record Financeiro(Periodo periodo, BigDecimal receitas, BigDecimal despesas, BigDecimal saldo,
			Pendencias aReceber, Pendencias aPagar, LocalDate vencimentoAte, List<Conta> contasPendentes) {

		static Financeiro de(DadosDoPainel.Financeiro financeiro, LocalDate vencimentoAte) {
			ResumoFinanceiro resumo = financeiro.resumo();
			return new Financeiro(new Periodo(financeiro.de(), financeiro.ate()), resumo.receitas(),
					resumo.despesas(), resumo.saldo(), Pendencias.de(resumo.aReceber()),
					Pendencias.de(resumo.aPagar()), vencimentoAte,
					financeiro.contas().stream().map(Conta::de).toList());
		}

	}

	record Periodo(LocalDate de, LocalDate ate) {
	}

	/**
	 * @param contas    contas abertas, inclusive as atrasadas
	 * @param emAberto  o que falta pagar nelas
	 * @param atrasadas contas com o vencimento passado
	 * @param atrasado  o que falta pagar nas atrasadas
	 */
	record Pendencias(long contas, BigDecimal emAberto, long atrasadas, BigDecimal atrasado) {

		static Pendencias de(PendenciasDeContas pendencias) {
			return new Pendencias(pendencias.contas(), pendencias.emAberto(), pendencias.atrasadas(),
					pendencias.atrasado());
		}

	}

	record Conta(UUID id, TipoConta tipo, String descricao, @Nullable UUID clienteId, @Nullable String cliente,
			@Nullable String fornecedor, BigDecimal saldo, LocalDate vencimento, boolean atrasada) {

		static Conta de(DadosDoPainel.Conta dados) {
			ContaPendente conta = dados.conta();
			return new Conta(conta.id(), conta.tipo(), conta.descricao(), conta.clienteId(), dados.cliente(),
					conta.fornecedor(), conta.saldo(), conta.vencimento(), conta.atrasada());
		}

	}

}
