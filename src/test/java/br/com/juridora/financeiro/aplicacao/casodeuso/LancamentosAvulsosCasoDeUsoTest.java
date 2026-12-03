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

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.LancamentoAlteradoEvent;
import br.com.juridora.financeiro.LancamentoExcluidoEvent;
import br.com.juridora.financeiro.LancamentoRegistradoEvent;
import br.com.juridora.financeiro.TipoLancamento;
import br.com.juridora.financeiro.aplicacao.comando.SalvarLancamentoComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoLancamento;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.Despesa;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FormaPagamento;
import br.com.juridora.financeiro.dominio.modelo.LancamentoDePagamentoException;
import br.com.juridora.financeiro.dominio.modelo.LancamentoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.modelo.OrigemLancamento;
import br.com.juridora.financeiro.dominio.modelo.Pagamento;
import br.com.juridora.financeiro.dominio.modelo.Receita;
import br.com.juridora.financeiro.dominio.repositorio.ClassificacaoRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/** HU25: receitas e despesas avulsas, sem banco (a integração fica no {@code LancamentosIT}). */
class LancamentosAvulsosCasoDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final Instant AGORA = Instant.parse("2026-12-01T13:00:00Z");
	private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

	private final LancamentoRepositorio lancamentos = mock(LancamentoRepositorio.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final LancamentosAvulsosCasoDeUso avulsos = new LancamentosAvulsosCasoDeUso(lancamentos,
			new ConferenciaDaClassificacao(mock(ClassificacaoRepositorio.class)), tenantContext, eventos,
			Clock.fixed(AGORA, ZoneOffset.UTC));

	@BeforeEach
	void preparar() {
		when(lancamentos.gravar(any(Receita.class))).thenAnswer(chamada -> comId(chamada.getArgument(0)));
		when(lancamentos.gravar(any(Despesa.class))).thenAnswer(chamada -> comId(chamada.getArgument(0)));
	}

	@Test
	void registraReceitaAvulsaEPublica() {
		DadosDoLancamento nova = executar(() -> avulsos.registrarReceita(comando("Venda de móveis", "350", HOJE)));

		assertThat(nova.origem()).isEqualTo(OrigemLancamento.AVULSA);
		assertThat(nova.pagamentoId()).isNull();
		LancamentoRegistradoEvent evento = unicoEvento(LancamentoRegistradoEvent.class);
		assertThat(evento.tipo()).isEqualTo(TipoLancamento.RECEITA);
		assertThat(evento.lancamentoId()).isEqualTo(nova.id());
		assertThat(evento.dados().valor()).isEqualTo("350.00");
		assertThat(evento.dados().data()).isEqualTo("2026-12-01");
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
	}

	@Test
	void dataFuturaERecusadaSemGravar() {
		assertThatThrownBy(() -> executar(() -> avulsos.registrarDespesa(comando("D", "1", HOJE.plusDays(1)))))
				.isInstanceOf(ValidacaoException.class);
		verify(lancamentos, never()).gravar(any(Despesa.class));
		verifyNoInteractions(eventos);
	}

	@Test
	void alterarPublicaAntesEDepoisESoQuandoMuda() {
		Despesa despesa = existente(Despesa.avulsa("Papelaria", Dinheiro.de("80"), HOJE, HOJE));

		executar(() -> avulsos.alterarDespesa(despesa.getId(), comando("Papelaria", "80.00", HOJE)));
		verifyNoInteractions(eventos);
		executar(() -> avulsos.alterarDespesa(despesa.getId(), comando("Papelaria", "95", HOJE)));

		LancamentoAlteradoEvent evento = unicoEvento(LancamentoAlteradoEvent.class);
		assertThat(evento.tipo()).isEqualTo(TipoLancamento.DESPESA);
		assertThat(evento.anteriores().valor()).isEqualTo("80.00");
		assertThat(evento.atuais().valor()).isEqualTo("95.00");
	}

	@Test
	void excluiAAvulsaEPublicaOQueElaTinha() {
		Receita receita = existente(Receita.avulsa("Venda", Dinheiro.de("10"), HOJE, HOJE));

		executar(() -> {
			avulsos.excluirReceita(receita.getId());
			return null;
		});

		verify(lancamentos).excluir(receita);
		assertThat(unicoEvento(LancamentoExcluidoEvent.class).dados().descricao()).isEqualTo("Venda");
	}

	@Test
	void geradaPorPagamentoNaoEAlteradaNemExcluida() {
		ContaPagar conta = new ContaPagar("Fornecedor", "Aluguel", Dinheiro.de("100"), HOJE);
		Pagamento pagamento = conta.registrarPagamento(HOJE, Dinheiro.de("100"), FormaPagamento.PIX, HOJE);
		ReflectionTestUtils.setField(pagamento, "id", UUID.randomUUID());
		Despesa despesa = existente(Despesa.doPagamento(conta, pagamento));

		assertThatThrownBy(() -> executar(() -> avulsos.alterarDespesa(despesa.getId(), comando("Outra", "1", HOJE))))
				.isInstanceOf(LancamentoDePagamentoException.class);
		assertThatThrownBy(() -> executar(() -> {
			avulsos.excluirDespesa(despesa.getId());
			return null;
		})).isInstanceOf(LancamentoDePagamentoException.class);
		verify(lancamentos, never()).excluir(any(Despesa.class));
		verifyNoInteractions(eventos);
	}

	@Test
	void inexistenteResponde404() {
		UUID id = UUID.randomUUID();

		assertThatThrownBy(() -> executar(() -> avulsos.alterarReceita(id, comando("D", "1", HOJE))))
				.isInstanceOf(LancamentoNaoEncontradoException.class).hasMessage("Receita não encontrada.");
		assertThatThrownBy(() -> executar(() -> {
			avulsos.excluirDespesa(id);
			return null;
		})).isInstanceOf(LancamentoNaoEncontradoException.class).hasMessage("Despesa não encontrada.");
	}

	// ----------------------------------------------------------------- apoio

	private static <T> T comId(T lancamento) {
		if (ReflectionTestUtils.getField(lancamento, "id") == null) {
			ReflectionTestUtils.setField(lancamento, "id", UUID.randomUUID());
		}
		return lancamento;
	}

	private Receita existente(Receita receita) {
		comId(receita);
		when(lancamentos.buscarReceita(receita.getId())).thenReturn(Optional.of(receita));
		return receita;
	}

	private Despesa existente(Despesa despesa) {
		comId(despesa);
		when(lancamentos.buscarDespesa(despesa.getId())).thenReturn(Optional.of(despesa));
		return despesa;
	}

	private static SalvarLancamentoComando comando(String descricao, String valor, LocalDate data) {
		return new SalvarLancamentoComando(descricao, new BigDecimal(valor), data);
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
