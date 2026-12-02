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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.atividade.AtividadeDelegadaEvent;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.modelo.Equipe;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.atividade.dominio.modelo.Prioridade;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.atividade.dominio.repositorio.EquipeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * HU19 e HU28: delegação de atividade a usuário e a equipe, sem banco (a integração fica no
 * {@code DelegacaoIT} e no {@code EquipesIT}).
 */
class DelegarAtividadeCasoDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID GERENTE = UUID.randomUUID();
	private static final Instant AGORA = Instant.parse("2026-11-29T13:00:00Z");

	private final AtividadeRepositorio atividades = mock(AtividadeRepositorio.class);
	private final IdentidadeApi identidadeApi = mock(IdentidadeApi.class);
	private final EquipeRepositorio equipes = mock(EquipeRepositorio.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final DelegarAtividadeCasoDeUso delegar = new DelegarAtividadeCasoDeUso(atividades, equipes,
			identidadeApi,
			tenantContext, eventos, Clock.fixed(AGORA, ZoneOffset.UTC));

	private Atividade atividade;

	@BeforeEach
	void preparar() {
		atividade = new Atividade("Contestação", null, null, Prioridade.ALTA, null, null, null, GERENTE);
		ReflectionTestUtils.setField(atividade, "id", UUID.randomUUID());
		when(atividades.buscarParaAlterar(atividade.getId())).thenReturn(Optional.of(atividade));
		when(atividades.gravar(any())).thenAnswer(chamada -> chamada.getArgument(0));
	}

	@Test
	void delegaAUsuarioAtivoEPublicaAntesEDepois() {
		UUID helena = usuario(true);

		executar(() -> delegar.delegar(atividade.getId(), helena));

		assertThat(atividade.getResponsavelId()).isEqualTo(helena);
		ArgumentCaptor<Object> publicados = ArgumentCaptor.forClass(Object.class);
		verify(eventos).publishEvent(publicados.capture());
		AtividadeDelegadaEvent evento = (AtividadeDelegadaEvent) publicados.getValue();
		assertThat(evento.responsavelAnterior()).isEqualTo(GERENTE);
		assertThat(evento.responsavelId()).isEqualTo(helena);
		assertThat(evento.delegadoPor()).isEqualTo(GERENTE);
		assertThat(evento.titulo()).isEqualTo("Contestação");
		assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
	}

	@Test
	void usuarioDesativadoOuInexistenteNaoRecebe() {
		UUID desativado = usuario(false);
		UUID inexistente = UUID.randomUUID();
		when(identidadeApi.usuarios(List.of(inexistente))).thenReturn(List.of());

		assertThatThrownBy(() -> executar(() -> delegar.delegar(atividade.getId(), desativado)))
				.isInstanceOf(ResponsavelNaoDelegavelException.class).hasMessageContaining("desativado");
		assertThatThrownBy(() -> executar(() -> delegar.delegar(atividade.getId(), inexistente)))
				.isInstanceOf(ResponsavelNaoDelegavelException.class).hasMessageContaining("não encontrado");
		assertThat(atividade.getResponsavelId()).isEqualTo(GERENTE);
		verify(atividades, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void mesmoResponsavelNaoConsultaNemPublica() {
		executar(() -> delegar.delegar(atividade.getId(), GERENTE));

		verifyNoInteractions(identidadeApi, eventos);
		verify(atividades, never()).gravar(any());
	}

	@Test
	void atividadeDeOutroEscritorioNaoEEncontrada() {
		UUID outra = UUID.randomUUID();
		when(atividades.buscarParaAlterar(outra)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> delegar.delegar(outra, UUID.randomUUID())))
				.isInstanceOf(AtividadeNaoEncontradaException.class);
		verifyNoInteractions(identidadeApi, eventos);
	}

	// ------------------------------------------------------------- equipes (HU28)

	@Test
	void soAEquipeLevaParaAFilaSemResponsavel() {
		UUID helena = UUID.randomUUID();
		Equipe equipe = equipe(helena);
		when(identidadeApi.usuarios(equipe.getMembroIds()))
				.thenReturn(List.of(new UsuarioResumo(helena, "Helena", "helena@exemplo.com", true)));

		executar(() -> delegar.delegar(atividade.getId(), null, equipe.getId()));

		assertThat(atividade.getResponsavelId()).isNull();
		assertThat(atividade.getEquipeId()).isEqualTo(equipe.getId());
		ArgumentCaptor<Object> publicados = ArgumentCaptor.forClass(Object.class);
		verify(eventos).publishEvent(publicados.capture());
		AtividadeDelegadaEvent evento = (AtividadeDelegadaEvent) publicados.getValue();
		assertThat(evento.responsavelAnterior()).isEqualTo(GERENTE);
		assertThat(evento.responsavelId()).isNull();
		assertThat(evento.equipeAnterior()).isNull();
		assertThat(evento.equipeId()).isEqualTo(equipe.getId());
	}

	@Test
	void equipeInexistenteOuSemMembroAtivoNaoRecebe() {
		UUID inexistente = UUID.randomUUID();
		when(equipes.buscarParaVincular(inexistente)).thenReturn(Optional.empty());
		Equipe vazia = equipe();
		UUID saiu = UUID.randomUUID();
		Equipe soDesativados = equipe(saiu);
		when(identidadeApi.usuarios(soDesativados.getMembroIds()))
				.thenReturn(List.of(new UsuarioResumo(saiu, "Saiu", "saiu@exemplo.com", false)));

		for (UUID recusada : List.of(inexistente, vazia.getId(), soDesativados.getId())) {
			assertThatThrownBy(() -> executar(() -> delegar.delegar(atividade.getId(), null, recusada)))
					.isInstanceOf(EquipeNaoDelegavelException.class);
		}
		assertThat(atividade.getEquipeId()).isNull();
		verifyNoInteractions(eventos);
	}

	@Test
	void responsavelComEquipePrecisaSerMembro() {
		UUID helena = usuario(true);
		UUID joao = usuario(true);
		Equipe equipe = equipe(helena);

		assertThatThrownBy(() -> executar(() -> delegar.delegar(atividade.getId(), joao, equipe.getId())))
				.isInstanceOf(ResponsavelForaDaEquipeException.class);

		executar(() -> delegar.delegar(atividade.getId(), helena, equipe.getId()));
		assertThat(atividade.getResponsavelId()).isEqualTo(helena);
		assertThat(atividade.getEquipeId()).isEqualTo(equipe.getId());
	}

	@Test
	void semResponsavelNemEquipeEInvalido() {
		assertThatThrownBy(() -> executar(() -> delegar.delegar(atividade.getId(), null, null)))
				.isInstanceOf(ValidacaoException.class);
		verifyNoInteractions(eventos);
	}

	private Equipe equipe(UUID... membros) {
		Equipe equipe = new Equipe("Trabalhista " + UUID.randomUUID(), null, Set.of(membros));
		ReflectionTestUtils.setField(equipe, "id", UUID.randomUUID());
		when(equipes.buscarParaVincular(equipe.getId())).thenReturn(Optional.of(equipe));
		return equipe;
	}

	private UUID usuario(boolean ativo) {
		UUID id = UUID.randomUUID();
		when(identidadeApi.usuarios(List.of(id)))
				.thenReturn(List.of(new UsuarioResumo(id, "Helena", "helena@exemplo.com", ativo)));
		return id;
	}

	private <T> T executar(Supplier<T> acao) {
		return tenantContext.executarComo(ESCRITORIO, GERENTE, acao);
	}

}
