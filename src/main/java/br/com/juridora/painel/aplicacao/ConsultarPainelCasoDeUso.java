package br.com.juridora.painel.aplicacao;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import br.com.juridora.atividade.AtividadeApi;
import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaPendente;
import br.com.juridora.financeiro.FinanceiroApi;
import br.com.juridora.processo.ProcessoApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Monta o dashboard do escritório (HU26, RF24) pelas APIs públicas dos módulos, numa só transação
 * de leitura: clientes ativos, processos por status, atividades pendentes com os prazos (vencidos e
 * nos próximos dias) e as primeiras do usuário, a agenda jurídica (prazos processuais e audiências,
 * HU27); com {@code FINANCEIRO_VISUALIZAR}, as receitas e despesas do período, os saldos a receber e
 * a pagar e as primeiras contas atrasadas ou vencendo.
 * <p>
 * Decisões do autor em 01/12/2026: período padrão no mês atual (fuso {@code America/Sao_Paulo}),
 * as cinco primeiras de cada lista; os prazos das atividades continuam, e os processuais vêm no
 * bloco da agenda (HU27).
 */
@Service
public class ConsultarPainelCasoDeUso {

	/** O "hoje" do escritório. */
	static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	/** Prazos e vencimentos de hoje até daqui a tantos dias contam como próximos. */
	public static final int DIAS_PROXIMOS = 7;

	/** Itens em cada lista curta (minhas atividades, contas vencendo). */
	public static final int LIMITE_LISTAS = 5;

	private final ClienteApi clientes;

	private final ProcessoApi processos;

	private final AtividadeApi atividades;

	private final FinanceiroApi financeiro;

	private final TenantContext tenantContext;

	private final Clock relogio;

	ConsultarPainelCasoDeUso(ClienteApi clientes, ProcessoApi processos, AtividadeApi atividades,
			FinanceiroApi financeiro, TenantContext tenantContext, Clock relogio) {
		this.clientes = clientes;
		this.processos = processos;
		this.atividades = atividades;
		this.financeiro = financeiro;
		this.tenantContext = tenantContext;
		this.relogio = relogio;
	}

	/**
	 * @param dataDe        início do período das receitas e despesas; {@code null} = primeiro dia do mês atual
	 * @param dataAte       fim do período; {@code null} = último dia do mês atual
	 * @param comFinanceiro o usuário tem {@code FINANCEIRO_VISUALIZAR}
	 * @throws ValidacaoException se o período terminar antes de começar
	 */
	@Transactional(readOnly = true)
	public DadosDoPainel consultar(LocalDate dataDe, LocalDate dataAte, boolean comFinanceiro) {
		LocalDate hoje = LocalDate.now(relogio.withZone(FUSO));
		LocalDate de = dataDe != null ? dataDe : hoje.withDayOfMonth(1);
		LocalDate ate = dataAte != null ? dataAte : hoje.with(TemporalAdjusters.lastDayOfMonth());
		if (de.isAfter(ate)) {
			throw new ValidacaoException("O período do dashboard termina antes de começar (dataDe depois de dataAte).");
		}
		LocalDate prazosAte = hoje.plusDays(DIAS_PROXIMOS);
		UUID usuario = tenantContext.usuarioAtual();
		return new DadosDoPainel(hoje, prazosAte, clientes.contarAtivos(), processos.contarPorStatus(),
				atividades.indicadores(usuario, hoje, prazosAte),
				atividades.pendentesDoResponsavel(usuario, LIMITE_LISTAS),
				processos.agenda(hoje, prazosAte, LIMITE_LISTAS),
				comFinanceiro ? financeiro(de, ate, hoje, prazosAte) : null);
	}

	private DadosDoPainel.Financeiro financeiro(LocalDate de, LocalDate ate, LocalDate hoje, LocalDate prazosAte) {
		List<ContaPendente> contas = financeiro.contasPendentes(prazosAte, hoje, LIMITE_LISTAS);
		Map<UUID, String> nomes = clientes.resumos(contas.stream().map(ContaPendente::clienteId)
						.filter(Objects::nonNull).collect(Collectors.toSet()))
				.stream().collect(Collectors.toMap(ClienteResumo::id, ClienteResumo::nome));
		return new DadosDoPainel.Financeiro(de, ate, financeiro.resumo(de, ate, hoje), contas.stream()
				.map(conta -> new DadosDoPainel.Conta(conta, conta.clienteId() == null ? null
						: nomes.get(conta.clienteId())))
				.toList());
	}

}
