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
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.HonorarioAlteradoEvent;
import br.com.juridora.financeiro.HonorarioExcluidoEvent;
import br.com.juridora.financeiro.HonorarioRegistradoEvent;
import br.com.juridora.financeiro.aplicacao.comando.SalvarHonorarioComando;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoHonorario;
import br.com.juridora.financeiro.dominio.modelo.Contrato;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.modelo.HonorarioNaoEncontradoException;
import br.com.juridora.financeiro.dominio.modelo.TipoHonorario;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContratoRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import br.com.juridora.processo.ProcessoApi;
import br.com.juridora.processo.ProcessoResumo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * HU22: casos de uso dos honorários, sem banco, com as APIs do cliente e do processo simuladas
 * (a integração fica no {@code HonorariosIT}).
 */
class HonorarioCasosDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final Instant AGORA = Instant.parse("2026-11-30T13:00:00Z");

	private final HonorarioRepositorio honorarios = mock(HonorarioRepositorio.class);
	private final ContaReceberRepositorio contas = mock(ContaReceberRepositorio.class);
	private final ClienteApi clienteApi = mock(ClienteApi.class);
	private final ProcessoApi processoApi = mock(ProcessoApi.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);
	private final ContratoRepositorio contratos = mock(ContratoRepositorio.class);
	private final ConferenciaDeClienteEProcesso vinculos = new ConferenciaDeClienteEProcesso(clienteApi, processoApi);
	private final ConferenciaDoContratoDoHonorario contrato = new ConferenciaDoContratoDoHonorario(contratos, honorarios);

	@BeforeEach
	void preparar() {
		// Como o saveAndFlush: o honorário novo ganha ID.
		when(honorarios.gravar(any())).thenAnswer(chamada -> {
			Honorario gravado = chamada.getArgument(0);
			if (gravado.getId() == null) {
				ReflectionTestUtils.setField(gravado, "id", UUID.randomUUID());
			}
			return gravado;
		});
	}

	@Test
	void registraComClienteDoProcessoSuspensoEPublica() {
		UUID cliente = cliente(true);
		UUID processo = processo("SUSPENSO", cliente);

		DadosDoHonorario novo = executar(() -> registrar().registrar(comando(cliente, processo, "4500")));

		assertThat(novo.valor()).isEqualByComparingTo("4500.00");
		HonorarioRegistradoEvent evento = unicoEvento(HonorarioRegistradoEvent.class);
		assertThat(evento.honorarioId()).isEqualTo(novo.id());
		assertThat(evento.dados().clienteId()).isEqualTo(cliente.toString());
		assertThat(evento.dados().processoId()).isEqualTo(processo.toString());
		assertThat(evento.dados().tipo()).isEqualTo("PARCELADO");
		assertThat(evento.dados().valor()).isEqualTo("4500.00");
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
		assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
	}

	@Test
	void recusaClienteDesativadoOuInexistenteSemGravar() {
		UUID desativado = cliente(false);
		UUID inexistente = UUID.randomUUID();
		when(clienteApi.travarParaVinculo(inexistente)).thenReturn(Optional.empty());
		UUID processo = UUID.randomUUID();

		assertThatThrownBy(() -> executar(() -> registrar().registrar(comando(desativado, processo, "1"))))
				.isInstanceOf(ClienteNaoVinculavelException.class).hasMessageContaining("desativado");
		assertThatThrownBy(() -> executar(() -> registrar().registrar(comando(inexistente, processo, "1"))))
				.isInstanceOf(ClienteNaoVinculavelException.class).hasMessageContaining("não encontrado");
		verify(honorarios, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void recusaProcessoDesativadoInexistenteOuSemOCliente() {
		UUID cliente = cliente(true);
		UUID desativado = processo("DESATIVADO", cliente);
		UUID semOCliente = processo("ATIVO", UUID.randomUUID());
		UUID inexistente = UUID.randomUUID();
		when(processoApi.travarParaVinculo(inexistente)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> registrar().registrar(comando(cliente, desativado, "1"))))
				.isInstanceOf(ProcessoNaoVinculavelException.class);
		assertThatThrownBy(() -> executar(() -> registrar().registrar(comando(cliente, inexistente, "1"))))
				.isInstanceOf(ProcessoNaoVinculavelException.class);
		assertThatThrownBy(() -> executar(() -> registrar().registrar(comando(cliente, semOCliente, "1"))))
				.isInstanceOf(ClienteForaDoProcessoException.class);
		verify(honorarios, never()).gravar(any());
	}

	@Test
	void dadosInvalidosSaoRecusadosAntesDosVinculos() {
		UUID cliente = cliente(true);
		UUID processo = processo("ATIVO", cliente);

		assertThatThrownBy(() -> executar(() -> registrar().registrar(comando(cliente, null, "800"))))
				.isInstanceOf(ValidacaoException.class).hasMessage("O processo do honorário é obrigatório.");
		assertThatThrownBy(() -> executar(() -> registrar().registrar(comando(cliente, processo, "0"))))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> executar(() -> registrar().registrar(comando(cliente, processo, "1.001"))))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> executar(() -> registrar().registrar(
				new SalvarHonorarioComando(cliente, processo, TipoHonorario.FIXO, null, "D"))))
				.isInstanceOf(ValidacaoException.class);
		verifyNoInteractions(clienteApi, processoApi);
		verify(honorarios, never()).gravar(any());
	}

	@Test
	void vinculosAntigosFicamMesmoDesativadosSemNovaConferencia() {
		UUID cliente = UUID.randomUUID();
		UUID processo = UUID.randomUUID();
		Honorario honorario = existente(cliente, processo);

		DadosDoHonorario alterado = executar(() -> alterar().alterar(honorario.getId(),
				new SalvarHonorarioComando(cliente, processo, TipoHonorario.FIXO, new BigDecimal("2000"), "Nova")));

		assertThat(alterado.descricao()).isEqualTo("Nova");
		verifyNoInteractions(clienteApi, processoApi);
	}

	@Test
	void trocarOClienteConfereQueEleEstaNoProcessoAtual() {
		UUID processo = UUID.randomUUID();
		Honorario honorario = existente(UUID.randomUUID(), processo);
		UUID outroCliente = cliente(true);
		// O processo atual (agora desativado) não tem o cliente novo.
		when(processoApi.travarParaVinculo(processo)).thenReturn(Optional.of(
				new ProcessoResumo(processo, "0001234-91.2026.8.05.0001", "DESATIVADO", Set.of())));

		assertThatThrownBy(() -> executar(() -> alterar().alterar(honorario.getId(),
				new SalvarHonorarioComando(outroCliente, processo, TipoHonorario.FIXO, new BigDecimal("1"), "D"))))
				.isInstanceOf(ClienteForaDoProcessoException.class);
	}

	@Test
	void alterarPublicaAntesEDepoisESoQuandoMuda() {
		UUID cliente = UUID.randomUUID();
		UUID processo = UUID.randomUUID();
		Honorario honorario = existente(cliente, processo);

		executar(() -> alterar().alterar(honorario.getId(),
				new SalvarHonorarioComando(cliente, processo, TipoHonorario.FIXO, new BigDecimal("1500.0"), "Inicial")));
		verifyNoInteractions(eventos);

		executar(() -> alterar().alterar(honorario.getId(),
				new SalvarHonorarioComando(cliente, processo, TipoHonorario.FIXO, new BigDecimal("1750"), "Inicial")));

		HonorarioAlteradoEvent evento = unicoEvento(HonorarioAlteradoEvent.class);
		assertThat(evento.anteriores().valor()).isEqualTo("1500.00");
		assertThat(evento.atuais().valor()).isEqualTo("1750.00");
	}

	@Test
	void excluiEPublicaOQueEleTinha() {
		Honorario honorario = existente(UUID.randomUUID(), UUID.randomUUID());

		executar(() -> {
			excluir().excluir(honorario.getId());
			return null;
		});

		verify(honorarios).excluir(honorario);
		assertThat(unicoEvento(HonorarioExcluidoEvent.class).dados().descricao()).isEqualTo("Inicial");
	}

	@Test
	void comContasNaoSaiNemMudaDeClienteNemFicaAbaixoDaSoma() {
		UUID cliente = UUID.randomUUID();
		UUID processo = UUID.randomUUID();
		Honorario honorario = existente(cliente, processo);
		when(contas.existeDoHonorario(honorario.getId())).thenReturn(true);
		when(contas.somarDoHonorario(honorario.getId(), null)).thenReturn(Dinheiro.de("1000"));

		assertThatThrownBy(() -> executar(() -> {
			excluir().excluir(honorario.getId());
			return null;
		})).isInstanceOf(HonorarioComContasException.class).hasMessageContaining("excluído");
		assertThatThrownBy(() -> executar(() -> alterar().alterar(honorario.getId(),
				new SalvarHonorarioComando(UUID.randomUUID(), processo, TipoHonorario.FIXO, new BigDecimal("1500"),
						"Inicial"))))
				.isInstanceOf(HonorarioComContasException.class).hasMessageContaining("cliente");
		assertThatThrownBy(() -> executar(() -> alterar().alterar(honorario.getId(),
				new SalvarHonorarioComando(cliente, processo, TipoHonorario.FIXO, new BigDecimal("999.99"),
						"Inicial"))))
				.isInstanceOf(HonorarioAbaixoDasContasException.class);
		// Igual à soma pode.
		executar(() -> alterar().alterar(honorario.getId(),
				new SalvarHonorarioComando(cliente, processo, TipoHonorario.FIXO, new BigDecimal("1000"), "Inicial")));
		verify(honorarios, never()).excluir(any());
		assertThat(honorario.getValor()).isEqualTo(Dinheiro.de("1000"));
	}

	@Test
	void honorarioInexistenteResponde404() {
		UUID id = UUID.randomUUID();
		when(honorarios.buscar(id)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> alterar().alterar(id, comando(UUID.randomUUID(), UUID.randomUUID(), "1"))))
				.isInstanceOf(HonorarioNaoEncontradoException.class);
		assertThatThrownBy(() -> executar(() -> {
			excluir().excluir(id);
			return null;
		})).isInstanceOf(HonorarioNaoEncontradoException.class);
		verify(honorarios, never()).excluir(any());
	}

	// ------------------------------------------------------------ contrato (HU31)

	@Test
	void registraNoContratoVigenteDoMesmoClienteAteOValorDele() {
		UUID cliente = cliente(true);
		UUID processo = processo("ATIVO", cliente);
		Contrato contrato = contrato(cliente, null, "5000");
		when(honorarios.somarDoContrato(contrato.getId(), null)).thenReturn(Dinheiro.de("4000"));

		assertThatThrownBy(() -> executar(() -> registrar().registrar(noContrato(cliente, processo, "1000.01",
				contrato.getId())))).isInstanceOf(HonorariosExcedemContratoException.class)
				.hasMessageContaining("1000.00");
		DadosDoHonorario novo = executar(() -> registrar().registrar(noContrato(cliente, processo, "1000",
				contrato.getId())));

		assertThat(novo.contratoId()).isEqualTo(contrato.getId());
		assertThat(unicoEvento(HonorarioRegistradoEvent.class).dados().contratoId())
				.isEqualTo(contrato.getId().toString());
	}

	@Test
	void recusaContratoInexistenteNaoVigenteOuDeOutroClienteOuProcesso() {
		UUID cliente = cliente(true);
		UUID processo = processo("ATIVO", cliente);
		UUID inexistente = UUID.randomUUID();
		when(contratos.buscarParaAlterar(inexistente)).thenReturn(Optional.empty());
		Contrato encerrado = contrato(cliente, null, "5000");
		encerrado.encerrar();
		Contrato deOutroCliente = contrato(UUID.randomUUID(), null, "5000");
		Contrato deOutroProcesso = contrato(cliente, UUID.randomUUID(), "5000");
		when(honorarios.somarDoContrato(any(), any())).thenReturn(Dinheiro.ZERO);

		assertThatThrownBy(() -> executar(() -> registrar().registrar(noContrato(cliente, processo, "1", inexistente))))
				.isInstanceOf(ContratoNaoVinculavelException.class).hasMessageContaining("não encontrado");
		assertThatThrownBy(() -> executar(() -> registrar().registrar(noContrato(cliente, processo, "1",
				encerrado.getId())))).isInstanceOf(ContratoNaoVinculavelException.class)
				.hasMessageContaining("não está vigente");
		assertThatThrownBy(() -> executar(() -> registrar().registrar(noContrato(cliente, processo, "1",
				deOutroCliente.getId())))).isInstanceOf(HonorarioForaDoContratoException.class);
		assertThatThrownBy(() -> executar(() -> registrar().registrar(noContrato(cliente, processo, "1",
				deOutroProcesso.getId())))).isInstanceOf(HonorarioForaDoContratoException.class);
		verify(honorarios, never()).gravar(any());
	}

	@Test
	void honorarioQueJaEstavaNoContratoEncerradoContinuaESaiComNulo() {
		UUID cliente = cliente(true);
		UUID processo = processo("ATIVO", cliente);
		Contrato contrato = contrato(cliente, processo, "5000");
		Honorario honorario = existente(cliente, processo);
		honorario.vincularAoContrato(contrato.getId());
		contrato.encerrar();
		when(honorarios.somarDoContrato(contrato.getId(), honorario.getId())).thenReturn(Dinheiro.ZERO);

		DadosDoHonorario mantido = executar(() -> alterar().alterar(honorario.getId(),
				noContrato(cliente, processo, "1500", contrato.getId())));
		assertThat(mantido.contratoId()).isEqualTo(contrato.getId());
		assertThat(mantido.valor()).isEqualByComparingTo("1500");

		DadosDoHonorario fora = executar(() -> alterar().alterar(honorario.getId(),
				noContrato(cliente, processo, "1500", null)));
		assertThat(fora.contratoId()).isNull();
		HonorarioAlteradoEvent evento = unicoEvento(HonorarioAlteradoEvent.class);
		assertThat(evento.anteriores().contratoId()).isEqualTo(contrato.getId().toString());
		assertThat(evento.atuais().contratoId()).isNull();
	}

	// ----------------------------------------------------------------- apoio

	private static SalvarHonorarioComando comando(UUID cliente, UUID processo, String valor) {
		return new SalvarHonorarioComando(cliente, processo, TipoHonorario.PARCELADO, new BigDecimal(valor),
				"Ação trabalhista");
	}

	private static SalvarHonorarioComando noContrato(UUID cliente, UUID processo, String valor, UUID contrato) {
		return new SalvarHonorarioComando(cliente, processo, TipoHonorario.FIXO, new BigDecimal(valor), "Inicial",
				contrato);
	}

	private Contrato contrato(UUID cliente, UUID processo, String valor) {
		Contrato contrato = new Contrato(cliente, processo, "Objeto", Dinheiro.de(valor),
				java.time.LocalDate.of(2026, 1, 1), null);
		ReflectionTestUtils.setField(contrato, "id", UUID.randomUUID());
		when(contratos.buscarParaAlterar(contrato.getId())).thenReturn(Optional.of(contrato));
		return contrato;
	}

	private Honorario existente(UUID cliente, UUID processo) {
		Honorario honorario = new Honorario(cliente, processo, TipoHonorario.FIXO, Dinheiro.de("1500"), "Inicial");
		ReflectionTestUtils.setField(honorario, "id", UUID.randomUUID());
		when(honorarios.buscar(honorario.getId())).thenReturn(Optional.of(honorario));
		when(honorarios.buscarParaAlterar(honorario.getId())).thenReturn(Optional.of(honorario));
		return honorario;
	}

	private UUID cliente(boolean ativo) {
		UUID id = UUID.randomUUID();
		when(clienteApi.travarParaVinculo(id))
				.thenReturn(Optional.of(new ClienteResumo(id, "PF", "Ana", "52998224725", ativo)));
		return id;
	}

	private UUID processo(String status, UUID... clientes) {
		UUID id = UUID.randomUUID();
		when(processoApi.travarParaVinculo(id)).thenReturn(Optional.of(
				new ProcessoResumo(id, "0001234-91.2026.8.05.0001", status, Set.of(clientes))));
		return id;
	}

	private RegistrarHonorarioCasoDeUso registrar() {
		return new RegistrarHonorarioCasoDeUso(honorarios, vinculos, contrato, tenantContext, eventos, relogio);
	}

	private AlterarHonorarioCasoDeUso alterar() {
		return new AlterarHonorarioCasoDeUso(honorarios, contas, vinculos, contrato, tenantContext, eventos, relogio);
	}

	private ExcluirHonorarioCasoDeUso excluir() {
		return new ExcluirHonorarioCasoDeUso(honorarios, contas, tenantContext, eventos, relogio);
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
