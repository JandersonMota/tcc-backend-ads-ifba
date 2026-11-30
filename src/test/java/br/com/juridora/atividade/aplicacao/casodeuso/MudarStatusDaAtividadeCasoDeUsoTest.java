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

import br.com.juridora.atividade.AtividadeStatusAlteradoEvent;
import br.com.juridora.atividade.aplicacao.consulta.DadosDaAtividade;
import br.com.juridora.atividade.dominio.modelo.AcaoDeStatus;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.AtividadeNaoEncontradaException;
import br.com.juridora.atividade.dominio.modelo.Prioridade;
import br.com.juridora.atividade.dominio.modelo.StatusAtividade;
import br.com.juridora.atividade.dominio.modelo.TransicaoDeStatusInvalidaException;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/** HU20: mudança de status da atividade, sem banco (a integração fica no {@code StatusDaAtividadeIT}). */
class MudarStatusDaAtividadeCasoDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final Instant AGORA = Instant.parse("2026-11-30T13:00:00Z");

	private final AtividadeRepositorio atividades = mock(AtividadeRepositorio.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final MudarStatusDaAtividadeCasoDeUso mudar = new MudarStatusDaAtividadeCasoDeUso(atividades,
			tenantContext, eventos, Clock.fixed(AGORA, ZoneOffset.UTC));

	private Atividade atividade;

	@BeforeEach
	void preparar() {
		atividade = new Atividade("Petição", null, null, Prioridade.MEDIA, null, null, null, USUARIO);
		ReflectionTestUtils.setField(atividade, "id", UUID.randomUUID());
		when(atividades.buscar(atividade.getId())).thenReturn(Optional.of(atividade));
		when(atividades.gravar(any())).thenAnswer(chamada -> chamada.getArgument(0));
	}

	@Test
	void mudaEPublicaAAcaoEOsStatus() {
		DadosDaAtividade iniciada = executar(() -> mudar.aplicar(atividade.getId(), AcaoDeStatus.INICIAR));

		assertThat(iniciada.status()).isEqualTo(StatusAtividade.EM_ANDAMENTO);
		ArgumentCaptor<Object> publicados = ArgumentCaptor.forClass(Object.class);
		verify(eventos).publishEvent(publicados.capture());
		AtividadeStatusAlteradoEvent evento = (AtividadeStatusAlteradoEvent) publicados.getValue();
		assertThat(evento.acao()).isEqualTo("iniciar");
		assertThat(evento.anterior()).isEqualTo("A_FAZER");
		assertThat(evento.atual()).isEqualTo("EM_ANDAMENTO");
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
		assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
	}

	@Test
	void acaoQueNaoMudaNadaNaoGravaNemPublica() {
		atividade.aplicar(AcaoDeStatus.INICIAR);

		executar(() -> mudar.aplicar(atividade.getId(), AcaoDeStatus.INICIAR));

		verify(atividades, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void transicaoInvalidaOuAtividadeInexistenteNaoGravam() {
		UUID outra = UUID.randomUUID();
		when(atividades.buscar(outra)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> mudar.aplicar(atividade.getId(), AcaoDeStatus.CONCLUIR)))
				.isInstanceOf(TransicaoDeStatusInvalidaException.class);
		assertThatThrownBy(() -> executar(() -> mudar.aplicar(outra, AcaoDeStatus.INICIAR)))
				.isInstanceOf(AtividadeNaoEncontradaException.class);
		verify(atividades, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	private <T> T executar(Supplier<T> acao) {
		return tenantContext.executarComo(ESCRITORIO, USUARIO, acao);
	}

}
