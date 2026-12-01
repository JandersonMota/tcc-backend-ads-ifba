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
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import br.com.juridora.processo.DadosPrazo;
import br.com.juridora.processo.ProcessoAudienciaAgendadaEvent;
import br.com.juridora.processo.ProcessoAudienciaStatusAlteradoEvent;
import br.com.juridora.processo.ProcessoPrazoAlteradoEvent;
import br.com.juridora.processo.ProcessoPrazoRegistradoEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarAudienciaComando;
import br.com.juridora.processo.aplicacao.comando.SalvarPrazoComando;
import br.com.juridora.processo.aplicacao.consulta.DadosDoPrazo;
import br.com.juridora.processo.dominio.modelo.AcaoDaAudiencia;
import br.com.juridora.processo.dominio.modelo.NumeroCnj;
import br.com.juridora.processo.dominio.modelo.PrioridadePrazo;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.modelo.TipoAudiencia;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * HU27: casos de uso dos prazos e das audiências, sem banco: responsável e eventos para a auditoria
 * (a integração fica no {@code PrazosEAudienciasIT}).
 */
class CompromissosCasosDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	/** 02/12/2026 em UTC, mas 23h30 de 01/12 em São Paulo (fuso dos escritórios). */
	private static final Instant AGORA = Instant.parse("2026-12-02T02:30:00Z");

	private final ProcessoRepositorio processos = mock(ProcessoRepositorio.class);
	private final IdentidadeApi identidadeApi = mock(IdentidadeApi.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);

	private Processo processo;

	@BeforeEach
	void preparar() {
		processo = new Processo(NumeroCnj.de("0001234-91.2026.8.05.0001"), null, null, null, null, null, null,
				LocalDate.of(2026, 12, 1));
		ReflectionTestUtils.setField(processo, "id", UUID.randomUUID());
		when(processos.buscarParaAlterar(processo.getId())).thenReturn(Optional.of(processo));
		// Como o flush: os itens novos ganham ID.
		when(processos.atualizar(any())).thenAnswer(chamada -> {
			Processo gravado = chamada.getArgument(0);
			gravado.getPrazos().stream().filter(prazo -> prazo.getId() == null)
					.forEach(prazo -> ReflectionTestUtils.setField(prazo, "id", UUID.randomUUID()));
			gravado.getAudiencias().stream().filter(audiencia -> audiencia.getId() == null)
					.forEach(audiencia -> ReflectionTestUtils.setField(audiencia, "id", UUID.randomUUID()));
			return gravado;
		});
	}

	@Test
	void semResponsavelQuemAgendaEOResponsavelEOEventoLevaOQueEntrou() {
		DadosDoPrazo prazo = executar(() -> prazos().registrar(processo.getId(),
				new SalvarPrazoComando("Contestação", null, null, LocalDate.of(2026, 11, 30), PrioridadePrazo.ALTA)));

		assertThat(prazo.id()).isNotNull();
		assertThat(prazo.responsavelId()).isEqualTo(USUARIO);
		// Hoje é 01/12 no escritório (em UTC já é 02/12): a data final de 30/11 venceu.
		assertThat(prazo.vencido()).isTrue();
		verifyNoInteractions(identidadeApi);
		ProcessoPrazoRegistradoEvent evento = unicoEvento(ProcessoPrazoRegistradoEvent.class);
		assertThat(evento.prazoId()).isEqualTo(prazo.id());
		assertThat(evento.dados()).isEqualTo(new DadosPrazo("Contestação", USUARIO.toString(), null, "2026-11-30",
				"ALTA", "PENDENTE"));
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
		assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
	}

	@Test
	void responsavelNovoPrecisaEstarAtivo() {
		UUID desativado = UUID.randomUUID();
		UUID inexistente = UUID.randomUUID();
		when(identidadeApi.usuarios(any())).thenAnswer(chamada -> chamada.getArgument(0, java.util.Collection.class)
				.contains(desativado) ? List.of(new UsuarioResumo(desativado, "Ex", "ex@exemplo.com", false))
						: List.of());

		assertThatThrownBy(() -> executar(() -> prazos().registrar(processo.getId(),
				new SalvarPrazoComando("Recurso", desativado, null, LocalDate.of(2026, 12, 10), null))))
				.isInstanceOf(ResponsavelNaoVinculavelException.class).hasMessageContaining("desativado");
		assertThatThrownBy(() -> executar(() -> audiencias().agendar(processo.getId(),
				new SalvarAudienciaComando(TipoAudiencia.UNA, AGORA, null, inexistente, null))))
				.isInstanceOf(ResponsavelNaoVinculavelException.class).hasMessageContaining("não encontrado");
		assertThat(processo.getPrazos()).isEmpty();
		verify(processos, never()).atualizar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void editarSemMudarNaoPublicaEMudarPublicaOAntesEODepois() {
		UUID id = executar(() -> prazos().registrar(processo.getId(),
				new SalvarPrazoComando("Recurso", null, null, LocalDate.of(2026, 12, 10), null))).id();
		org.mockito.Mockito.clearInvocations(eventos);

		executar(() -> prazos().alterar(processo.getId(), id,
				new SalvarPrazoComando("Recurso", null, null, LocalDate.of(2026, 12, 10), null)));
		verifyNoInteractions(eventos);

		executar(() -> prazos().alterar(processo.getId(), id,
				new SalvarPrazoComando("Recurso", null, null, LocalDate.of(2026, 12, 12), null)));
		ProcessoPrazoAlteradoEvent evento = unicoEvento(ProcessoPrazoAlteradoEvent.class);
		assertThat(evento.anteriores().dataFim()).isEqualTo("2026-12-10");
		assertThat(evento.atuais().dataFim()).isEqualTo("2026-12-12");
	}

	@Test
	void agendaERealizaAudienciaPublicandoOStatus() {
		UUID id = executar(() -> audiencias().agendar(processo.getId(), new SalvarAudienciaComando(
				TipoAudiencia.CONCILIACAO, AGORA.minusSeconds(3600), "Sala 1", null, null))).id();
		assertThat(unicoEvento(ProcessoAudienciaAgendadaEvent.class).dados().tipo()).isEqualTo("CONCILIACAO");
		org.mockito.Mockito.clearInvocations(eventos);

		executar(() -> audiencias().mudarStatus(processo.getId(), id, AcaoDaAudiencia.REALIZAR));

		ProcessoAudienciaStatusAlteradoEvent evento = unicoEvento(ProcessoAudienciaStatusAlteradoEvent.class);
		assertThat(evento.statusAnterior()).isEqualTo("AGENDADA");
		assertThat(evento.statusAtual()).isEqualTo("REALIZADA");
	}

	@Test
	void processoDeOutroEscritorioNaoEEncontrado() {
		UUID outro = UUID.randomUUID();
		when(processos.buscarParaAlterar(outro)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> prazos().registrar(outro,
				new SalvarPrazoComando("Recurso", null, null, LocalDate.of(2026, 12, 10), null))))
				.isInstanceOf(ProcessoNaoEncontradoException.class);
		verifyNoInteractions(eventos);
	}

	// ----------------------------------------------------------------- apoio

	private PrazosDoProcessoCasoDeUso prazos() {
		return new PrazosDoProcessoCasoDeUso(processos, conferencia(), tenantContext, eventos, relogio);
	}

	private AudienciasDoProcessoCasoDeUso audiencias() {
		return new AudienciasDoProcessoCasoDeUso(processos, conferencia(), tenantContext, eventos, relogio);
	}

	private ConferenciaDoResponsavel conferencia() {
		return new ConferenciaDoResponsavel(identidadeApi, tenantContext);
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
