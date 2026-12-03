package br.com.juridora.notificacao.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeApi;
import br.com.juridora.atividade.AtividadeComentadaEvent;
import br.com.juridora.atividade.AtividadeDelegadaEvent;
import br.com.juridora.atividade.EquipeResumo;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import br.com.juridora.notificacao.dominio.Notificacao;
import br.com.juridora.notificacao.dominio.NotificacaoRepositorio;
import br.com.juridora.notificacao.dominio.TipoNotificacao;
import br.com.juridora.processo.DadosAudiencia;
import br.com.juridora.processo.DadosPrazo;
import br.com.juridora.processo.ProcessoApi;
import br.com.juridora.processo.ProcessoAudienciaAlteradaEvent;
import br.com.juridora.processo.ProcessoPrazoAlteradoEvent;
import br.com.juridora.processo.ProcessoPrazoRegistradoEvent;
import br.com.juridora.processo.ProcessoResumo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class GerarNotificacoesServicoTest {

	private static final UUID TENANT = UUID.randomUUID();

	private static final Instant AGORA = Instant.parse("2026-12-03T12:00:00Z");

	private final NotificacaoRepositorio notificacoes = mock(NotificacaoRepositorio.class);

	private final AtividadeApi atividades = mock(AtividadeApi.class);

	private final ProcessoApi processos = mock(ProcessoApi.class);

	private final IdentidadeApi identidade = mock(IdentidadeApi.class);

	private final GerarNotificacoesServico servico =
			new GerarNotificacoesServico(notificacoes, atividades, processos, identidade);

	private final UUID autor = UUID.randomUUID();

	private final UUID outro = UUID.randomUUID();

	private final UUID atividade = UUID.randomUUID();

	private final UUID processo = UUID.randomUUID();

	@BeforeEach
	void preparar() {
		when(atividades.existe(atividade)).thenReturn(true);
		when(processos.resumo(processo))
				.thenReturn(Optional.of(new ProcessoResumo(processo, "0001234-56.2025.8.05.0001", "ATIVO", Set.of())));
	}

	@Test
	void delegadaAOutroNotificaSoEle() {
		servico.aoDelegarAtividade(delegada(outro, null));

		Notificacao gravada = gravadas(1).getFirst();
		assertThat(gravada.getDestinatarioId()).isEqualTo(outro);
		assertThat(gravada.getTipo()).isEqualTo(TipoNotificacao.ATIVIDADE_DELEGADA);
		assertThat(gravada.getEntidadeId()).isEqualTo(atividade);
		assertThat(gravada.getItemId()).isNull();
		assertThat(gravada.getOcorridaEm()).isEqualTo(AGORA);
	}

	@Test
	void delegadaASiMesmoOuAtividadeJaExcluidaOuEventoRepetidoNaoNotifica() {
		servico.aoDelegarAtividade(delegada(autor, null));

		when(atividades.existe(atividade)).thenReturn(false);
		servico.aoDelegarAtividade(delegada(outro, null));

		when(atividades.existe(atividade)).thenReturn(true);
		when(notificacoes.existe(outro, TipoNotificacao.ATIVIDADE_DELEGADA, atividade, null, AGORA)).thenReturn(true);
		servico.aoDelegarAtividade(delegada(outro, null));

		verify(notificacoes, never()).adicionar(any());
	}

	@Test
	void filaDaEquipeNotificaOsMembrosAtivosMenosQuemDelegou() {
		UUID equipe = UUID.randomUUID();
		UUID desativado = UUID.randomUUID();
		when(atividades.equipe(equipe))
				.thenReturn(Optional.of(new EquipeResumo(equipe, "Cível", Set.of(autor, outro, desativado))));
		when(identidade.usuarios(Set.of(autor, outro, desativado))).thenReturn(List.of(
				new UsuarioResumo(autor, "Autor", "a@x.com", true), new UsuarioResumo(outro, "Outro", "o@x.com", true),
				new UsuarioResumo(desativado, "Saiu", "s@x.com", false)));

		servico.aoDelegarAtividade(delegada(null, equipe));

		Notificacao gravada = gravadas(1).getFirst();
		assertThat(gravada.getDestinatarioId()).isEqualTo(outro);
		assertThat(gravada.getTipo()).isEqualTo(TipoNotificacao.ATIVIDADE_NA_FILA_DA_EQUIPE);
		assertThat(gravada.getMensagem()).contains("equipe Cível");
	}

	@Test
	void comentarioNotificaOResponsavelQueNaoEhOAutor() {
		UUID comentario = UUID.randomUUID();

		servico.aoComentarAtividade(comentada(comentario, outro));
		servico.aoComentarAtividade(comentada(UUID.randomUUID(), autor));
		servico.aoComentarAtividade(comentada(UUID.randomUUID(), null));

		Notificacao gravada = gravadas(1).getFirst();
		assertThat(gravada.getDestinatarioId()).isEqualTo(outro);
		assertThat(gravada.getItemId()).isEqualTo(comentario);
	}

	@Test
	void prazoNotificaOResponsavelNovo() {
		UUID prazo = UUID.randomUUID();

		servico.aoRegistrarPrazo(new ProcessoPrazoRegistradoEvent(TENANT, processo, prazo, prazo(outro), autor, AGORA));
		servico.aoRegistrarPrazo(new ProcessoPrazoRegistradoEvent(TENANT, processo, prazo, prazo(autor), autor, AGORA));
		// Editar sem trocar o responsável não notifica de novo.
		servico.aoAlterarPrazo(new ProcessoPrazoAlteradoEvent(TENANT, processo, prazo, prazo(outro), prazo(outro),
				autor, AGORA.plusSeconds(1)));

		Notificacao gravada = gravadas(1).getFirst();
		assertThat(gravada.getTipo()).isEqualTo(TipoNotificacao.PRAZO_ATRIBUIDO);
		assertThat(gravada.getEntidadeId()).isEqualTo(processo);
		assertThat(gravada.getItemId()).isEqualTo(prazo);
		assertThat(gravada.getMensagem()).contains("0001234-56.2025.8.05.0001", "20/08/2026");
	}

	@Test
	void audienciaComOutroResponsavelEhAtribuidaComOutraDataEhRedesignada() {
		UUID audiencia = UUID.randomUUID();
		DadosAudiencia doAutor = audiencia(autor, "2026-08-20T13:00:00Z");
		DadosAudiencia doOutro = audiencia(outro, "2026-08-20T13:00:00Z");
		DadosAudiencia doOutroRemarcada = audiencia(outro, "2026-08-27T13:00:00Z");

		servico.aoAlterarAudiencia(alterada(audiencia, doAutor, doOutro, AGORA));
		servico.aoAlterarAudiencia(alterada(audiencia, doOutro, doOutroRemarcada, AGORA.plusSeconds(1)));
		// Só o local mudou: nada.
		servico.aoAlterarAudiencia(alterada(audiencia, doOutroRemarcada,
				new DadosAudiencia("CONCILIACAO", "2026-08-27T13:00:00Z", "Sala 9", outro.toString(), null, "AGENDADA"),
				AGORA.plusSeconds(2)));

		List<Notificacao> gravadas = gravadas(2);
		assertThat(gravadas).extracting(Notificacao::getTipo)
				.containsExactly(TipoNotificacao.AUDIENCIA_ATRIBUIDA, TipoNotificacao.AUDIENCIA_REDESIGNADA);
		assertThat(gravadas.getLast().getMensagem()).contains("27/08/2026 às 10:00");
	}

	@Test
	void processoJaExcluidoNaoNotifica() {
		when(processos.resumo(processo)).thenReturn(Optional.empty());

		servico.aoRegistrarPrazo(new ProcessoPrazoRegistradoEvent(TENANT, processo, UUID.randomUUID(), prazo(outro),
				autor, AGORA));

		verify(notificacoes, never()).adicionar(any());
	}

	private List<Notificacao> gravadas(int quantidade) {
		ArgumentCaptor<Notificacao> captor = ArgumentCaptor.forClass(Notificacao.class);
		verify(notificacoes, times(quantidade)).adicionar(captor.capture());
		return captor.getAllValues();
	}

	private AtividadeDelegadaEvent delegada(UUID responsavel, UUID equipe) {
		return new AtividadeDelegadaEvent(TENANT, atividade, "Protocolar recurso", autor, responsavel, null, equipe,
				autor, AGORA);
	}

	private AtividadeComentadaEvent comentada(UUID comentario, UUID responsavel) {
		return new AtividadeComentadaEvent(TENANT, atividade, "Recurso", comentario, "Cliente ligou", autor,
				responsavel, AGORA);
	}

	private static DadosPrazo prazo(UUID responsavel) {
		return new DadosPrazo("Contestação", responsavel.toString(), null, "2026-08-20", "MEDIA", "PENDENTE");
	}

	private static DadosAudiencia audiencia(UUID responsavel, String dataHora) {
		return new DadosAudiencia("CONCILIACAO", dataHora, "Sala 3", responsavel.toString(), null, "AGENDADA");
	}

	private ProcessoAudienciaAlteradaEvent alterada(UUID audiencia, DadosAudiencia antes, DadosAudiencia depois,
			Instant quando) {
		return new ProcessoAudienciaAlteradaEvent(TENANT, processo, audiencia, antes, depois, autor, quando);
	}

}
