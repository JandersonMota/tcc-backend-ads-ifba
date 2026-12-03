package br.com.juridora.notificacao.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MensagensDeNotificacaoTest {

	private static final String NUMERO = "0001234-56.2025.8.05.0001";

	@Test
	void atividades() {
		assertThat(MensagensDeNotificacao.atividadeDelegada("Protocolar recurso"))
				.isEqualTo("Atividade delegada a você: “Protocolar recurso”.");
		assertThat(MensagensDeNotificacao.atividadeNaFila("Cível", "Protocolar recurso"))
				.isEqualTo("Nova atividade na fila da equipe Cível: “Protocolar recurso”.");
		assertThat(MensagensDeNotificacao.atividadeComentada("Recurso", " Cliente ligou. "))
				.isEqualTo("Novo comentário em “Recurso”: Cliente ligou.");
		assertThat(MensagensDeNotificacao.atividadeComentada("Recurso", "a".repeat(300)))
				.endsWith("a…")
				.hasSize("Novo comentário em “Recurso”: ".length() + MensagensDeNotificacao.TRECHO_DO_COMENTARIO);
	}

	@Test
	void agendaComDataNoFusoDoEscritorio() {
		assertThat(MensagensDeNotificacao.prazoAtribuido(NUMERO, "Contestação", "2026-08-20"))
				.isEqualTo("Prazo atribuído a você no processo " + NUMERO + ": “Contestação”, até 20/08/2026.");
		// 13:00 UTC = 10:00 em São Paulo.
		assertThat(MensagensDeNotificacao.audienciaAtribuida(NUMERO, "INSTRUCAO_E_JULGAMENTO", "2026-08-20T13:00:00Z"))
				.isEqualTo("Audiência de instrução e julgamento atribuída a você no processo " + NUMERO
						+ ": 20/08/2026 às 10:00.");
		// 01:30 UTC ainda é o dia anterior em São Paulo.
		assertThat(MensagensDeNotificacao.audienciaRedesignada(NUMERO, "OUTRA", "2026-08-21T01:30:00Z"))
				.isEqualTo("Audiência redesignada no processo " + NUMERO + ": 20/08/2026 às 22:30.");
	}

}
