package br.com.juridora.financeiro.aplicacao.casodeuso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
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

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.ContaAlteradaEvent;
import br.com.juridora.financeiro.ContaCanceladaEvent;
import br.com.juridora.financeiro.ContaExcluidaEvent;
import br.com.juridora.financeiro.ContaRegistradaEvent;
import br.com.juridora.financeiro.TipoConta;
import br.com.juridora.financeiro.aplicacao.comando.SalvarContaPagarComando;
import br.com.juridora.financeiro.aplicacao.comando.SalvarContaReceberComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEditavelException;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ContaPagar;
import br.com.juridora.financeiro.dominio.modelo.ContaReceber;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.modelo.StatusConta;
import br.com.juridora.financeiro.dominio.modelo.TipoHonorario;
import br.com.juridora.financeiro.dominio.repositorio.ClassificacaoRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * HU23: casos de uso das contas, sem banco, com a API do cliente simulada (a integração fica no
 * {@code ContasIT}).
 */
class ContaCasosDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final Instant AGORA = Instant.parse("2026-12-01T13:00:00Z");
	private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

	private final ContaReceberRepositorio contasReceber = mock(ContaReceberRepositorio.class);
	private final ContaPagarRepositorio contasPagar = mock(ContaPagarRepositorio.class);
	private final HonorarioRepositorio honorarios = mock(HonorarioRepositorio.class);
	private final ClienteApi clienteApi = mock(ClienteApi.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);
	private final ConferenciaDaContaReceber conferencia = new ConferenciaDaContaReceber(clienteApi, honorarios,
			contasReceber);
	private final LancamentoRepositorio lancamentos = mock(LancamentoRepositorio.class);
	private final ConferenciaDaClassificacao classificacao = new ConferenciaDaClassificacao(
			mock(ClassificacaoRepositorio.class));

	@BeforeEach
	void preparar() {
		// Como o saveAndFlush: a conta nova ganha ID.
		when(contasReceber.gravar(any())).thenAnswer(chamada -> comId(chamada.getArgument(0)));
		when(contasPagar.gravar(any())).thenAnswer(chamada -> comId(chamada.getArgument(0)));
		when(contasReceber.somarDoHonorario(any(), any())).thenReturn(Dinheiro.ZERO);
		when(contasReceber.somarDoHonorario(any(), isNull())).thenReturn(Dinheiro.ZERO);
	}

	@Test
	void registraContaAvulsaDeClienteAtivoEPublica() {
		UUID cliente = cliente(true);

		DadosDaContaReceber nova = executar(() -> registrarReceber().registrar(comando(cliente, null, "1500",
				HOJE.minusDays(1))));

		assertThat(nova.valor()).isEqualByComparingTo("1500.00");
		assertThat(nova.status()).isEqualTo(StatusConta.ATRASADA);
		ContaRegistradaEvent evento = unicoEvento(ContaRegistradaEvent.class);
		assertThat(evento.tipo()).isEqualTo(TipoConta.RECEBER);
		assertThat(evento.contaId()).isEqualTo(nova.id());
		assertThat(evento.dados().clienteId()).isEqualTo(cliente.toString());
		assertThat(evento.dados().vencimento()).isEqualTo("2026-11-30");
		assertThat(evento.dados().status()).isEqualTo("ABERTA");
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
		verifyNoInteractions(honorarios);
	}

	@Test
	void recusaClienteDesativadoOuInexistenteSemGravar() {
		UUID desativado = cliente(false);
		UUID inexistente = UUID.randomUUID();
		when(clienteApi.travarParaVinculo(inexistente)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> registrarReceber().registrar(comando(desativado, null, "1", HOJE))))
				.isInstanceOf(ClienteNaoVinculavelException.class);
		assertThatThrownBy(() -> executar(() -> registrarReceber().registrar(comando(inexistente, null, "1", HOJE))))
				.isInstanceOf(ClienteNaoVinculavelException.class);
		verify(contasReceber, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void contaDoHonorarioEhDoMesmoClienteESomaAteOValorTotal() {
		UUID cliente = cliente(true);
		Honorario honorario = honorario(cliente, "3000");
		UUID inexistente = UUID.randomUUID();
		when(contasReceber.somarDoHonorario(honorario.getId(), null)).thenReturn(Dinheiro.de("2000"));

		assertThatThrownBy(() -> executar(() -> registrarReceber().registrar(comando(cliente, inexistente, "1", HOJE))))
				.isInstanceOf(HonorarioNaoVinculavelException.class);
		assertThatThrownBy(() -> executar(() -> registrarReceber().registrar(
				comando(cliente(true), honorario.getId(), "1", HOJE))))
				.isInstanceOf(HonorarioDeOutroClienteException.class);
		assertThatThrownBy(() -> executar(() -> registrarReceber().registrar(
				comando(cliente, honorario.getId(), "1000.01", HOJE))))
				.isInstanceOf(ContasExcedemHonorarioException.class).hasMessageContaining("R$ 1000.00");
		verify(contasReceber, never()).gravar(any());

		// Exatamente o que falta cabe.
		executar(() -> registrarReceber().registrar(comando(cliente, honorario.getId(), "1000", HOJE)));
		verify(contasReceber).gravar(any());
	}

	@Test
	void editarConfereASomaSemAPropriaContaEOClienteSoSeMudou() {
		UUID cliente = UUID.randomUUID();
		Honorario honorario = honorario(cliente, "3000");
		ContaReceber conta = contaReceber(cliente, honorario.getId(), "1000");
		// As outras contas do honorário somam 2000; esta pode ir até 1000.
		when(contasReceber.somarDoHonorario(honorario.getId(), conta.getId())).thenReturn(Dinheiro.de("2000"));

		executar(() -> alterarReceber().alterar(conta.getId(), comando(cliente, honorario.getId(), "1000",
				HOJE.plusDays(10))));
		assertThatThrownBy(() -> executar(() -> alterarReceber().alterar(conta.getId(),
				comando(cliente, honorario.getId(), "1000.01", HOJE))))
				.isInstanceOf(ContasExcedemHonorarioException.class);
		verifyNoInteractions(clienteApi);
		ContaAlteradaEvent evento = unicoEvento(ContaAlteradaEvent.class);
		assertThat(evento.anteriores().vencimento()).isEqualTo("2026-12-10");
		assertThat(evento.atuais().vencimento()).isEqualTo("2026-12-11");
	}

	@Test
	void alterarSemMudancaNaoGravaNemPublica() {
		UUID cliente = UUID.randomUUID();
		ContaReceber conta = contaReceber(cliente, null, "1000");

		executar(() -> alterarReceber().alterar(conta.getId(), comando(cliente, null, "1000.0",
				LocalDate.of(2026, 12, 10))));

		verify(contasReceber, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void canceladaNaoEEditadaECancelarDeNovoNaoPublica() {
		UUID cliente = UUID.randomUUID();
		ContaReceber conta = contaReceber(cliente, null, "1000");

		DadosDaContaReceber cancelada = executar(() -> cancelar().cancelarReceber(conta.getId()));
		executar(() -> cancelar().cancelarReceber(conta.getId()));

		assertThat(cancelada.status()).isEqualTo(StatusConta.CANCELADA);
		ContaCanceladaEvent evento = unicoEvento(ContaCanceladaEvent.class);
		assertThat(evento.anteriores().status()).isEqualTo("ABERTA");
		assertThat(evento.atuais().status()).isEqualTo("CANCELADA");
		assertThatThrownBy(() -> executar(() -> alterarReceber().alterar(conta.getId(),
				comando(cliente, null, "1", HOJE))))
				.isInstanceOf(ContaNaoEditavelException.class);
	}

	@Test
	void contaAPagarRegistraAlteraCancelaEExclui() {
		UUID id = executar(() -> registrarPagar().registrar(new SalvarContaPagarComando("Imobiliária", "Aluguel",
				new BigDecimal("2300"), HOJE))).id();
		ContaPagar conta = new ContaPagar("Imobiliária", "Aluguel", Dinheiro.de("2300"), HOJE);
		ReflectionTestUtils.setField(conta, "id", id);
		when(contasPagar.buscarParaAlterar(id)).thenReturn(Optional.of(conta));

		executar(() -> alterarPagar().alterar(id, new SalvarContaPagarComando("Imobiliária", "Aluguel",
				new BigDecimal("2400"), HOJE)));
		executar(() -> cancelar().cancelarPagar(id));
		executar(() -> {
			excluir().excluirPagar(id);
			return null;
		});

		ArgumentCaptor<Object> publicados = ArgumentCaptor.forClass(Object.class);
		verify(eventos, atLeastOnce()).publishEvent(publicados.capture());
		assertThat(publicados.getAllValues()).hasExactlyElementsOfTypes(ContaRegistradaEvent.class,
				ContaAlteradaEvent.class, ContaCanceladaEvent.class, ContaExcluidaEvent.class);
		assertThat(((ContaExcluidaEvent) publicados.getAllValues().get(3)).tipo()).isEqualTo(TipoConta.PAGAR);
		verify(contasPagar).excluir(conta);
	}

	@Test
	void contaInexistenteResponde404() {
		UUID id = UUID.randomUUID();

		assertThatThrownBy(() -> executar(() -> alterarReceber().alterar(id, comando(UUID.randomUUID(), null, "1",
				HOJE)))).isInstanceOf(ContaNaoEncontradaException.class);
		assertThatThrownBy(() -> executar(() -> cancelar().cancelarPagar(id)))
				.isInstanceOf(ContaNaoEncontradaException.class);
		assertThatThrownBy(() -> executar(() -> {
			excluir().excluirReceber(id);
			return null;
		})).isInstanceOf(ContaNaoEncontradaException.class);
	}

	// ----------------------------------------------------------------- apoio

	private static <T> T comId(T entidade) {
		if (ReflectionTestUtils.getField(entidade, "id") == null) {
			ReflectionTestUtils.setField(entidade, "id", UUID.randomUUID());
		}
		return entidade;
	}

	private static SalvarContaReceberComando comando(UUID cliente, UUID honorario, String valor, LocalDate vencimento) {
		return new SalvarContaReceberComando(cliente, honorario, "Parcela", new BigDecimal(valor), vencimento);
	}

	private UUID cliente(boolean ativo) {
		UUID id = UUID.randomUUID();
		when(clienteApi.travarParaVinculo(id))
				.thenReturn(Optional.of(new ClienteResumo(id, "PF", "Ana", "52998224725", ativo)));
		return id;
	}

	private Honorario honorario(UUID cliente, String valor) {
		Honorario honorario = new Honorario(cliente, UUID.randomUUID(), TipoHonorario.PARCELADO, Dinheiro.de(valor),
				"Honorário");
		ReflectionTestUtils.setField(honorario, "id", UUID.randomUUID());
		when(honorarios.buscarParaAlterar(honorario.getId())).thenReturn(Optional.of(honorario));
		return honorario;
	}

	private ContaReceber contaReceber(UUID cliente, UUID honorario, String valor) {
		ContaReceber conta = new ContaReceber(cliente, honorario, "Parcela", Dinheiro.de(valor),
				LocalDate.of(2026, 12, 10));
		ReflectionTestUtils.setField(conta, "id", UUID.randomUUID());
		when(contasReceber.buscarParaAlterar(conta.getId())).thenReturn(Optional.of(conta));
		return conta;
	}

	private RegistrarContaReceberCasoDeUso registrarReceber() {
		return new RegistrarContaReceberCasoDeUso(contasReceber, conferencia, classificacao, tenantContext, eventos,
				relogio);
	}

	private AlterarContaReceberCasoDeUso alterarReceber() {
		return new AlterarContaReceberCasoDeUso(contasReceber, conferencia, classificacao, lancamentos, tenantContext,
				eventos, relogio);
	}

	private RegistrarContaPagarCasoDeUso registrarPagar() {
		return new RegistrarContaPagarCasoDeUso(contasPagar, classificacao, tenantContext, eventos, relogio);
	}

	private AlterarContaPagarCasoDeUso alterarPagar() {
		return new AlterarContaPagarCasoDeUso(contasPagar, classificacao, lancamentos, tenantContext, eventos, relogio);
	}

	private CancelarContaCasoDeUso cancelar() {
		return new CancelarContaCasoDeUso(contasReceber, contasPagar, tenantContext, eventos, relogio);
	}

	private ExcluirContaCasoDeUso excluir() {
		return new ExcluirContaCasoDeUso(contasReceber, contasPagar, tenantContext, eventos, relogio);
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
