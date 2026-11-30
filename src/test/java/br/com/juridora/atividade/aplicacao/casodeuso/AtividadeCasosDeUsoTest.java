package br.com.juridora.atividade.aplicacao.casodeuso;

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
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.atividade.AtividadeAlteradaEvent;
import br.com.juridora.atividade.AtividadeCriadaEvent;
import br.com.juridora.atividade.AtividadeExcluidaEvent;
import br.com.juridora.atividade.aplicacao.comando.SalvarAtividadeComando;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.modelo.Prioridade;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoApi;
import br.com.juridora.processo.ProcessoResumo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * HU18: casos de uso das atividades, sem banco, com as APIs do cliente e do processo simuladas
 * (a integração fica no {@code AtividadesIT}).
 */
class AtividadeCasosDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final Instant AGORA = Instant.parse("2026-11-29T13:00:00Z");

	private final AtividadeRepositorio atividades = mock(AtividadeRepositorio.class);
	private final ClienteApi clienteApi = mock(ClienteApi.class);
	private final ProcessoApi processoApi = mock(ProcessoApi.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);
	private final ConferenciaDeVinculos vinculos = new ConferenciaDeVinculos(clienteApi, processoApi);

	@BeforeEach
	void preparar() {
		// Como o saveAndFlush: a atividade nova ganha ID.
		when(atividades.gravar(any())).thenAnswer(chamada -> {
			Atividade gravada = chamada.getArgument(0);
			if (gravada.getId() == null) {
				ReflectionTestUtils.setField(gravada, "id", UUID.randomUUID());
			}
			return gravada;
		});
	}

	@Test
	void criaComClienteAtivoEProcessoSuspensoEPublica() {
		UUID cliente = cliente(true);
		UUID processo = processo("SUSPENSO");

		DadosDaAtividade nova = executar(() -> criar().criar(comando(cliente, processo)));

		assertThat(nova.responsavelId()).isEqualTo(USUARIO);
		AtividadeCriadaEvent evento = unicoEvento(AtividadeCriadaEvent.class);
		assertThat(evento.atividadeId()).isEqualTo(nova.id());
		assertThat(evento.dados().clienteId()).isEqualTo(cliente.toString());
		assertThat(evento.dados().processoId()).isEqualTo(processo.toString());
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
		assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
	}

	@Test
	void semVinculoNaoConsultaOutrosModulos() {
		executar(() -> criar().criar(comando(null, null)));

		verifyNoInteractions(clienteApi, processoApi);
		unicoEvento(AtividadeCriadaEvent.class);
	}

	@Test
	void clienteDesativadoOuInexistenteEProcessoDesativadoOuInexistenteNaoEntram() {
		UUID desativado = cliente(false);
		UUID inexistente = UUID.randomUUID();
		when(clienteApi.travarParaVinculo(inexistente)).thenReturn(Optional.empty());
		UUID processoDesativado = processo("DESATIVADO");
		UUID processoInexistente = UUID.randomUUID();
		when(processoApi.travarParaVinculo(processoInexistente)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> criar().criar(comando(desativado, null))))
				.isInstanceOf(ClienteNaoVinculavelException.class).hasMessageContaining("desativado");
		assertThatThrownBy(() -> executar(() -> criar().criar(comando(inexistente, null))))
				.isInstanceOf(ClienteNaoVinculavelException.class).hasMessageContaining("não encontrado");
		assertThatThrownBy(() -> executar(() -> criar().criar(comando(null, processoDesativado))))
				.isInstanceOf(ProcessoNaoVinculavelException.class).hasMessageContaining("desativado");
		assertThatThrownBy(() -> executar(() -> criar().criar(comando(null, processoInexistente))))
				.isInstanceOf(ProcessoNaoVinculavelException.class).hasMessageContaining("não encontrado");
		verify(atividades, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void vinculoAntigoContinuaSemNovaConferenciaESemEventoQuandoNadaMuda() {
		UUID clienteAntigo = UUID.randomUUID();
		Atividade atividade = existente(clienteAntigo);

		executar(() -> alterar().alterar(atividade.getId(), comando(clienteAntigo, null)));

		verify(clienteApi, never()).travarParaVinculo(any());
		verify(atividades, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void alteraPublicandoAntesEDepois() {
		Atividade atividade = existente(UUID.randomUUID());

		DadosDaAtividade alterada = executar(() -> alterar().alterar(atividade.getId(),
				new SalvarAtividadeComando("Contestação", null, null, Prioridade.ALTA, null, null, null)));

		assertThat(alterada.clienteId()).isNull();
		AtividadeAlteradaEvent evento = unicoEvento(AtividadeAlteradaEvent.class);
		assertThat(evento.anteriores().titulo()).isEqualTo("Petição");
		assertThat(evento.atuais().titulo()).isEqualTo("Contestação");
		assertThat(evento.atuais().prioridade()).isEqualTo("ALTA");
		assertThat(evento.atuais().clienteId()).isNull();
	}

	@Test
	void excluiPublicandoOQueSaiuE404QuandoNaoExiste() {
		Atividade atividade = existente(null);
		UUID outra = UUID.randomUUID();
		when(atividades.buscar(outra)).thenReturn(Optional.empty());

		executar(() -> {
			excluir().excluir(atividade.getId());
			return null;
		});

		verify(atividades).excluir(atividade);
		assertThat(unicoEvento(AtividadeExcluidaEvent.class).dados().titulo()).isEqualTo("Petição");
		assertThatThrownBy(() -> executar(() -> alterar().alterar(outra, comando(null, null))))
				.isInstanceOf(AtividadeNaoEncontradaException.class);
	}

	// ----------------------------------------------------------------- apoio

	private static SalvarAtividadeComando comando(UUID cliente, UUID processo) {
		return new SalvarAtividadeComando("Petição", null, null, Prioridade.MEDIA, null, cliente, processo);
	}

	private Atividade existente(UUID cliente) {
		Atividade atividade = new Atividade("Petição", null, null, Prioridade.MEDIA, null, cliente, null, USUARIO);
		ReflectionTestUtils.setField(atividade, "id", UUID.randomUUID());
		when(atividades.buscar(atividade.getId())).thenReturn(Optional.of(atividade));
		return atividade;
	}

	private UUID cliente(boolean ativo) {
		UUID id = UUID.randomUUID();
		when(clienteApi.travarParaVinculo(id))
				.thenReturn(Optional.of(new ClienteResumo(id, "PF", "Ana", "52998224725", ativo)));
		return id;
	}

	private UUID processo(String status) {
		UUID id = UUID.randomUUID();
		when(processoApi.travarParaVinculo(id))
				.thenReturn(Optional.of(new ProcessoResumo(id, "0001234-91.2026.8.05.0001", status)));
		return id;
	}

	private CriarAtividadeCasoDeUso criar() {
		return new CriarAtividadeCasoDeUso(atividades, vinculos, tenantContext, eventos, relogio);
	}

	private AlterarAtividadeCasoDeUso alterar() {
		return new AlterarAtividadeCasoDeUso(atividades, vinculos, tenantContext, eventos, relogio);
	}

	private ExcluirAtividadeCasoDeUso excluir() {
		return new ExcluirAtividadeCasoDeUso(atividades, tenantContext, eventos, relogio);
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
