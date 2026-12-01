package br.com.juridora.painel.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeApi;
import br.com.juridora.atividade.AtividadeResumo;
import br.com.juridora.atividade.IndicadoresDeAtividades;
import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaPendente;
import br.com.juridora.financeiro.FinanceiroApi;
import br.com.juridora.financeiro.PendenciasDeContas;
import br.com.juridora.financeiro.ResumoFinanceiro;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.processo.ContagemDeProcessos;
import br.com.juridora.processo.ProcessoApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * HU26 – regras do dashboard sem banco: período padrão no mês atual (fuso do escritório), período
 * invertido, bloco financeiro só com a permissão e nome do cliente nas contas (a integração fica no
 * {@code PainelIT}).
 */
class ConsultarPainelCasoDeUsoTest {

	/** 01/12/2026 01:00 UTC = 30/11/2026 22:00 em São Paulo. */
	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-01T01:00:00Z"), ZoneOffset.UTC);

	private static final LocalDate HOJE = LocalDate.of(2026, 11, 30);

	private static final UUID ESCRITORIO = UUID.randomUUID();

	private static final UUID USUARIO = UUID.randomUUID();

	private final ClienteApi clientes = mock(ClienteApi.class);

	private final ProcessoApi processos = mock(ProcessoApi.class);

	private final AtividadeApi atividades = mock(AtividadeApi.class);

	private final FinanceiroApi financeiro = mock(FinanceiroApi.class);

	private final TenantContext tenantContext = new TenantContext();

	private final ConsultarPainelCasoDeUso painel = new ConsultarPainelCasoDeUso(clientes, processos, atividades,
			financeiro, tenantContext, RELOGIO);

	private final PendenciasDeContas nenhuma = new PendenciasDeContas(0, BigDecimal.ZERO, 0, BigDecimal.ZERO);

	@BeforeEach
	void preparar() {
		when(clientes.contarAtivos()).thenReturn(4L);
		when(processos.contarPorStatus()).thenReturn(new ContagemDeProcessos(3, 1, 2));
		when(atividades.indicadores(any(), any(), any())).thenReturn(new IndicadoresDeAtividades(9, 2, 1, 3));
		when(atividades.pendentesDoResponsavel(USUARIO, 5)).thenReturn(List.of(
				new AtividadeResumo(UUID.randomUUID(), "Petição", "A_FAZER", "ALTA", HOJE)));
		when(financeiro.resumo(any(), any(), any())).thenReturn(new ResumoFinanceiro(new BigDecimal("100.00"),
				new BigDecimal("40.00"), nenhuma, nenhuma));
	}

	@Test
	void periodoPadraoEOMesAtualNoFusoDoEscritorio() {
		DadosDoPainel dados = consultar(null, null, true);

		assertThat(dados.hoje()).isEqualTo(HOJE);
		assertThat(dados.prazosAte()).isEqualTo(LocalDate.of(2026, 12, 7));
		assertThat(dados.financeiro().de()).isEqualTo(LocalDate.of(2026, 11, 1));
		assertThat(dados.financeiro().ate()).isEqualTo(LocalDate.of(2026, 11, 30));
		assertThat(dados.financeiro().resumo().saldo()).isEqualByComparingTo("60.00");
		verify(financeiro).resumo(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30), HOJE);
		verify(atividades).indicadores(USUARIO, HOJE, LocalDate.of(2026, 12, 7));
		verify(financeiro).contasPendentes(LocalDate.of(2026, 12, 7), HOJE, 5);
		verify(processos).agenda(HOJE, LocalDate.of(2026, 12, 7), 5);
	}

	@Test
	void juntaOsIndicadoresDosModulos() {
		DadosDoPainel dados = consultar(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), true);

		assertThat(dados.clientesAtivos()).isEqualTo(4);
		assertThat(dados.processos().ativos()).isEqualTo(3);
		assertThat(dados.atividades().pendentes()).isEqualTo(9);
		assertThat(dados.minhasAtividades()).extracting(AtividadeResumo::titulo).containsExactly("Petição");
		assertThat(dados.financeiro().de()).isEqualTo(LocalDate.of(2026, 1, 1));
		verify(financeiro).resumo(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 6, 30), HOJE);
	}

	@Test
	void periodoQueTerminaAntesDeComecarERecusado() {
		assertThatThrownBy(() -> consultar(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 1, 31), true))
				.isInstanceOf(ValidacaoException.class);
		verifyNoInteractions(financeiro);
	}

	@Test
	void semPermissaoFinanceiraNaoConsultaOFinanceiro() {
		DadosDoPainel dados = consultar(null, null, false);

		assertThat(dados.financeiro()).isNull();
		assertThat(dados.clientesAtivos()).isEqualTo(4);
		verifyNoInteractions(financeiro);
	}

	@Test
	void contasAReceberTrazemONomeDoCliente() {
		UUID cliente = UUID.randomUUID();
		ContaPendente receber = new ContaPendente(UUID.randomUUID(), TipoConta.RECEBER, "Parcela", cliente, null,
				new BigDecimal("400.00"), HOJE.minusDays(1), true);
		ContaPendente pagar = new ContaPendente(UUID.randomUUID(), TipoConta.PAGAR, "Aluguel", null, "Imobiliária",
				new BigDecimal("3500.00"), HOJE.plusDays(2), false);
		when(financeiro.contasPendentes(any(), any(), anyInt())).thenReturn(List.of(receber, pagar));
		when(clientes.resumos(Set.of(cliente))).thenReturn(List.of(new ClienteResumo(cliente, "PF", "João", "1", true)));

		DadosDoPainel dados = consultar(null, null, true);

		assertThat(dados.financeiro().contas()).extracting(DadosDoPainel.Conta::cliente).containsExactly("João", null);
	}

	private DadosDoPainel consultar(LocalDate de, LocalDate ate, boolean comFinanceiro) {
		return tenantContext.executarComo(ESCRITORIO, USUARIO, () -> painel.consultar(de, ate, comFinanceiro));
	}

}
