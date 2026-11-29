package br.com.juridora.processo.aplicacao.casodeuso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import br.com.juridora.processo.DadosParte;
import br.com.juridora.processo.ProcessoAdvogadosAlteradosEvent;
import br.com.juridora.processo.ProcessoClientesAlteradosEvent;
import br.com.juridora.processo.ProcessoParteAdicionadaEvent;
import br.com.juridora.processo.ProcessoParteAlteradaEvent;
import br.com.juridora.processo.ProcessoParteRemovidaEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarParteComando;
import br.com.juridora.processo.aplicacao.consulta.DadosDaParte;
import br.com.juridora.processo.dominio.modelo.NumeroCnj;
import br.com.juridora.processo.dominio.modelo.Polo;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.modelo.TipoPessoa;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/** HU15: regras dos casos de uso dos envolvidos, sem banco, e os eventos para a auditoria (a integração fica no {@code EnvolvidosIT}). */
class EnvolvidosCasosDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final Instant AGORA = Instant.parse("2026-11-29T13:00:00Z");
	private static final String CPF = "52998224725";

	private final ProcessoRepositorio processos = mock(ProcessoRepositorio.class);
	private final ClienteApi clienteApi = mock(ClienteApi.class);
	private final IdentidadeApi identidadeApi = mock(IdentidadeApi.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);

	private Processo processo;

	@BeforeEach
	void preparar() {
		processo = new Processo(NumeroCnj.de("0001234-91.2026.8.05.0001"), null, null, null, null, null, null,
				LocalDate.of(2026, 11, 29));
		ReflectionTestUtils.setField(processo, "id", UUID.randomUUID());
		when(processos.buscarParaAlterar(processo.getId())).thenReturn(Optional.of(processo));
		// Como o flush: as partes novas ganham ID.
		when(processos.atualizar(any())).thenAnswer(chamada -> {
			Processo gravado = chamada.getArgument(0);
			gravado.getPartes().stream().filter(parte -> parte.getId() == null)
					.forEach(parte -> ReflectionTestUtils.setField(parte, "id", UUID.randomUUID()));
			return gravado;
		});
	}

	// ------------------------------------------------------------------- clientes

	@Test
	void vinculaClientesAtivosEPublicaAntesEDepois() {
		UUID ana = cliente(true);
		UUID bruno = cliente(true);

		executar(() -> definirClientes().definir(processo.getId(), Set.of(ana, bruno)));

		assertThat(processo.getClienteIds()).containsExactlyInAnyOrder(ana, bruno);
		ProcessoClientesAlteradosEvent evento = unicoEvento(ProcessoClientesAlteradosEvent.class);
		assertThat(evento.anteriores()).isEmpty();
		assertThat(evento.atuais()).containsExactlyInAnyOrder(ana, bruno);
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
		assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
	}

	@Test
	void clienteDesativadoOuInexistenteNaoEntra() {
		UUID desativado = cliente(false);
		UUID inexistente = UUID.randomUUID();
		when(clienteApi.travarParaVinculo(inexistente)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> definirClientes().definir(processo.getId(), Set.of(desativado))))
				.isInstanceOf(ClienteNaoVinculavelException.class).hasMessageContaining("desativado");
		assertThatThrownBy(() -> executar(() -> definirClientes().definir(processo.getId(), Set.of(inexistente))))
				.isInstanceOf(ClienteNaoVinculavelException.class).hasMessageContaining("não encontrado");
		assertThat(processo.getClienteIds()).isEmpty();
		verify(processos, never()).atualizar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void clienteJaVinculadoContinuaMesmoDesativadoESemEventoQuandoNadaMuda() {
		UUID antigo = UUID.randomUUID();
		processo.definirClientes(Set.of(antigo));

		executar(() -> definirClientes().definir(processo.getId(), Set.of(antigo)));

		verify(clienteApi, never()).travarParaVinculo(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void processoDeOutroEscritorioNaoEEncontrado() {
		UUID outro = UUID.randomUUID();
		when(processos.buscarParaAlterar(outro)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> definirClientes().definir(outro, Set.of())))
				.isInstanceOf(ProcessoNaoEncontradoException.class);
		assertThatThrownBy(() -> executar(() -> adicionar().adicionar(outro, parte("Ana", CPF, Polo.ATIVO))))
				.isInstanceOf(ProcessoNaoEncontradoException.class);
		verifyNoInteractions(eventos);
	}

	// ------------------------------------------------------------------ advogados

	@Test
	void defineAdvogadosAtivosERecusaDesativadoEInexistente() {
		UUID ativo = UUID.randomUUID();
		UUID desativado = UUID.randomUUID();
		when(identidadeApi.usuarios(any())).thenAnswer(chamada -> {
			Set<UUID> ids = Set.copyOf(chamada.getArgument(0));
			return List.of(new UsuarioResumo(ativo, "Ativa", "a@exemplo.com", true),
					new UsuarioResumo(desativado, "Saiu", "s@exemplo.com", false)).stream()
					.filter(usuario -> ids.contains(usuario.id())).toList();
		});
		DefinirAdvogadosDoProcessoCasoDeUso definir = new DefinirAdvogadosDoProcessoCasoDeUso(processos,
				identidadeApi, tenantContext, eventos, relogio);

		assertThatThrownBy(() -> executar(() -> definir.definir(processo.getId(), Set.of(ativo, desativado))))
				.isInstanceOf(AdvogadoNaoVinculavelException.class).hasMessageContaining("desativado");
		assertThatThrownBy(() -> executar(() -> definir.definir(processo.getId(), Set.of(UUID.randomUUID()))))
				.isInstanceOf(AdvogadoNaoVinculavelException.class).hasMessageContaining("não encontrado");
		verifyNoInteractions(eventos);

		List<UsuarioResumo> responsaveis = executar(() -> definir.definir(processo.getId(), Set.of(ativo)));

		assertThat(responsaveis).extracting(UsuarioResumo::id).containsExactly(ativo);
		ProcessoAdvogadosAlteradosEvent evento = unicoEvento(ProcessoAdvogadosAlteradosEvent.class);
		assertThat(evento.atuais()).containsExactly(ativo);
	}

	// --------------------------------------------------------------------- partes

	@Test
	void adicionaAlteraERemoveParteComEventos() {
		DadosDaParte nova = executar(() -> adicionar().adicionar(processo.getId(), parte(" Ana ", "529.982.247-25",
				Polo.ATIVO)));

		assertThat(nova.id()).isNotNull();
		assertThat(nova.documento()).isEqualTo(CPF);
		ProcessoParteAdicionadaEvent adicionada = unicoEvento(ProcessoParteAdicionadaEvent.class);
		assertThat(adicionada.parteId()).isEqualTo(nova.id());
		assertThat(adicionada.dados()).isEqualTo(new DadosParte("Ana", "PF", CPF, "ATIVO"));

		AlterarParteCasoDeUso alterar = new AlterarParteCasoDeUso(processos, tenantContext, eventos, relogio);
		org.mockito.Mockito.clearInvocations(eventos);
		// Mesmos dados: nada muda.
		executar(() -> alterar.alterar(processo.getId(), nova.id(), parte("Ana", CPF, Polo.ATIVO)));
		verifyNoInteractions(eventos);
		executar(() -> alterar.alterar(processo.getId(), nova.id(), parte("Ana", CPF, Polo.PASSIVO)));
		ProcessoParteAlteradaEvent alterada = unicoEvento(ProcessoParteAlteradaEvent.class);
		assertThat(alterada.anteriores().polo()).isEqualTo("ATIVO");
		assertThat(alterada.atuais().polo()).isEqualTo("PASSIVO");

		org.mockito.Mockito.clearInvocations(eventos);
		RemoverParteCasoDeUso remover = new RemoverParteCasoDeUso(processos, tenantContext, eventos, relogio);
		executar(() -> {
			remover.remover(processo.getId(), nova.id());
			return null;
		});
		assertThat(processo.getPartes()).isEmpty();
		assertThat(unicoEvento(ProcessoParteRemovidaEvent.class).dados())
				.isEqualTo(new DadosParte("Ana", "PF", CPF, "PASSIVO"));
	}

	@Test
	void parteInvalidaNaoGravaNemPublica() {
		assertThatThrownBy(() -> executar(() -> adicionar().adicionar(processo.getId(),
				parte("Ana", "111.111.111-11", Polo.ATIVO))))
				.isInstanceOf(br.com.juridora.compartilhado.excecao.ValidacaoException.class);
		assertThat(processo.getPartes()).isEmpty();
		verify(processos, never()).atualizar(any());
		verifyNoInteractions(eventos);
	}

	// ---------------------------------------------------------------------- apoio

	private DefinirClientesDoProcessoCasoDeUso definirClientes() {
		return new DefinirClientesDoProcessoCasoDeUso(processos, clienteApi, tenantContext, eventos, relogio);
	}

	private AdicionarParteCasoDeUso adicionar() {
		return new AdicionarParteCasoDeUso(processos, tenantContext, eventos, relogio);
	}

	private UUID cliente(boolean ativo) {
		UUID id = UUID.randomUUID();
		when(clienteApi.travarParaVinculo(id)).thenReturn(Optional.of(new ClienteResumo(id, "PF", "Cliente", CPF,
				ativo)));
		return id;
	}

	private static SalvarParteComando parte(String nome, String documento, Polo polo) {
		return new SalvarParteComando(nome, TipoPessoa.PF, documento, polo);
	}

	private <T> T executar(Supplier<T> acao) {
		return tenantContext.executarComo(ESCRITORIO, USUARIO, acao);
	}

	private <E> E unicoEvento(Class<E> tipo) {
		ArgumentCaptor<Object> publicados = ArgumentCaptor.forClass(Object.class);
		verify(eventos, org.mockito.Mockito.atLeastOnce()).publishEvent(publicados.capture());
		assertThat(publicados.getAllValues()).hasSize(1).first().isInstanceOf(tipo);
		return tipo.cast(publicados.getValue());
	}

}
