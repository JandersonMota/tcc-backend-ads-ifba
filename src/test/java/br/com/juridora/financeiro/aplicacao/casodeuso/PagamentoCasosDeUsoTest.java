package br.com.juridora.financeiro.aplicacao.casodeuso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.PagamentoEstornadoEvent;
import br.com.juridora.financeiro.PagamentoRegistradoEvent;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.comando.RegistrarPagamentoComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoPagamento;
import br.com.juridora.financeiro.dominio.modelo.ContaComPagamentosException;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Despesa;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FormaPagamento;
import br.com.juridora.financeiro.dominio.modelo.Pagamento;
import br.com.juridora.financeiro.dominio.modelo.PagamentoAcimaDoSaldoException;
import br.com.juridora.financeiro.dominio.modelo.Receita;
import br.com.juridora.financeiro.dominio.modelo.StatusConta;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/** HU24: pagamentos das contas, sem banco (a integração fica no {@code PagamentosIT}). */
class PagamentoCasosDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final Instant AGORA = Instant.parse("2026-12-01T13:00:00Z");
	private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

	private final ContaReceberRepositorio contasReceber = mock(ContaReceberRepositorio.class);
	private final ContaPagarRepositorio contasPagar = mock(ContaPagarRepositorio.class);
	private final LancamentoRepositorio lancamentos = mock(LancamentoRepositorio.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);

	@BeforeEach
	void preparar() {
		// Como o flush da conta: o pagamento novo ganha ID.
		when(contasReceber.gravar(any())).thenAnswer(chamada -> comIdsNosPagamentos(chamada.getArgument(0)));
		when(contasPagar.gravar(any())).thenAnswer(chamada -> comIdsNosPagamentos(chamada.getArgument(0)));
	}

	@Test
	void recebimentoGeraReceitaQuitaEPublica() {
		ContaReceber conta = contaReceber("500");

		DadosDoPagamento pagamento = executar(() -> registrar().registrarNaContaReceber(conta.getId(),
				comando("500", HOJE)));

		assertThat(pagamento.id()).isNotNull();
		assertThat(pagamento.contaId()).isEqualTo(conta.getId());
		assertThat(conta.getStatus()).isEqualTo(StatusConta.PAGA);
		ArgumentCaptor<Receita> receita = ArgumentCaptor.forClass(Receita.class);
		verify(lancamentos).gravar(receita.capture());
		assertThat(receita.getValue().getPagamentoId()).isEqualTo(pagamento.id());
		assertThat(receita.getValue().getValor()).isEqualTo(Dinheiro.de("500"));
		assertThat(receita.getValue().getDescricao()).isEqualTo("Parcela");
		PagamentoRegistradoEvent evento = unicoEvento(PagamentoRegistradoEvent.class);
		assertThat(evento.tipo()).isEqualTo(TipoConta.RECEBER);
		assertThat(evento.dados().pagamentoId()).isEqualTo(pagamento.id().toString());
		assertThat(evento.dados().statusDaConta()).isEqualTo("PAGA");
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
	}

	@Test
	void pagamentoDeContaAPagarGeraDespesa() {
		ContaPagar conta = new ContaPagar("Imobiliária", "Aluguel", Dinheiro.de("2300"), HOJE);
		ReflectionTestUtils.setField(conta, "id", UUID.randomUUID());
		when(contasPagar.buscarParaAlterar(conta.getId())).thenReturn(Optional.of(conta));

		executar(() -> registrar().registrarNaContaPagar(conta.getId(), comando("1000", HOJE.minusDays(3))));

		ArgumentCaptor<Despesa> despesa = ArgumentCaptor.forClass(Despesa.class);
		verify(lancamentos).gravar(despesa.capture());
		assertThat(despesa.getValue().getData()).isEqualTo(HOJE.minusDays(3));
		assertThat(conta.getStatus()).isEqualTo(StatusConta.ABERTA);
		assertThat(unicoEvento(PagamentoRegistradoEvent.class).tipo()).isEqualTo(TipoConta.PAGAR);
	}

	@Test
	void pagamentoRecusadoNaoGravaNemGeraReceita() {
		ContaReceber conta = contaReceber("100");

		assertThatThrownBy(() -> executar(() -> registrar().registrarNaContaReceber(conta.getId(),
				comando("100.01", HOJE)))).isInstanceOf(PagamentoAcimaDoSaldoException.class);
		assertThatThrownBy(() -> executar(() -> registrar().registrarNaContaReceber(UUID.randomUUID(),
				comando("1", HOJE)))).isInstanceOf(ContaNaoEncontradaException.class);
		verify(contasReceber, never()).gravar(any());
		verifyNoInteractions(lancamentos, eventos);
	}

	@Test
	void estornoTiraOPagamentoEPublicaOQueEleTinha() {
		ContaReceber conta = contaReceber("100");
		Pagamento pagamento = conta.registrarPagamento(HOJE, Dinheiro.de("100"), FormaPagamento.PIX, HOJE);
		ReflectionTestUtils.setField(pagamento, "id", UUID.randomUUID());

		executar(() -> {
			estornar().estornarDaContaReceber(conta.getId(), pagamento.getId());
			return null;
		});

		assertThat(conta.getPagamentos()).isEmpty();
		assertThat(conta.getStatus()).isEqualTo(StatusConta.ABERTA);
		PagamentoEstornadoEvent evento = unicoEvento(PagamentoEstornadoEvent.class);
		assertThat(evento.dados().valor()).isEqualTo("100.00");
		assertThat(evento.dados().statusDaConta()).isEqualTo("ABERTA");
		verify(contasReceber).gravar(conta);
	}

	@Test
	void contaComPagamentoNaoEExcluidaNemCancelada() {
		ContaReceber conta = contaReceber("100");
		conta.registrarPagamento(HOJE, Dinheiro.de("10"), FormaPagamento.PIX, HOJE);

		assertThatThrownBy(() -> executar(() -> {
			new ExcluirContaCasoDeUso(contasReceber, contasPagar, tenantContext, eventos, relogio)
					.excluirReceber(conta.getId());
			return null;
		})).isInstanceOf(ContaComPagamentosException.class);
		assertThatThrownBy(() -> executar(() -> new CancelarContaCasoDeUso(contasReceber, contasPagar,
				tenantContext, eventos, relogio).cancelarReceber(conta.getId())))
				.isInstanceOf(ContaComPagamentosException.class);
		verify(contasReceber, never()).excluir(any());
		verifyNoInteractions(eventos);
	}

	// ----------------------------------------------------------------- apoio

	private static <C> C comIdsNosPagamentos(C conta) {
		((br.com.juridora.financeiro.dominio.modelo.Conta) conta).getPagamentos().stream()
				.filter(pagamento -> pagamento.getId() == null)
				.forEach(pagamento -> ReflectionTestUtils.setField(pagamento, "id", UUID.randomUUID()));
		return conta;
	}

	private static RegistrarPagamentoComando comando(String valor, LocalDate data) {
		return new RegistrarPagamentoComando(data, new BigDecimal(valor), FormaPagamento.PIX);
	}

	private ContaReceber contaReceber(String valor) {
		ContaReceber conta = new ContaReceber(UUID.randomUUID(), null, "Parcela", Dinheiro.de(valor),
				LocalDate.of(2026, 12, 10));
		ReflectionTestUtils.setField(conta, "id", UUID.randomUUID());
		when(contasReceber.buscarParaAlterar(conta.getId())).thenReturn(Optional.of(conta));
		return conta;
	}

	private RegistrarPagamentoCasoDeUso registrar() {
		return new RegistrarPagamentoCasoDeUso(contasReceber, contasPagar, lancamentos, tenantContext, eventos,
				relogio);
	}

	private EstornarPagamentoCasoDeUso estornar() {
		return new EstornarPagamentoCasoDeUso(contasReceber, contasPagar, tenantContext, eventos, relogio);
	}

	private <T> T executar(Supplier<T> acao) {
		return tenantContext.executarComo(ESCRITORIO, USUARIO, acao);
	}

	private <E> E unicoEvento(Class<E> tipo) {
		ArgumentCaptor<Object> publicados = ArgumentCaptor.forClass(Object.class);
		verify(eventos, atLeastOnce()).publishEvent(publicados.capture());
		assertThat(publicados.getAllValues()).hasSize(1).first().isInstanceOf(tipo);
		return tipo.cast(publicados.getValue());
	}

}
