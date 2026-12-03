package br.com.juridora.notificacao.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;

class NotificacaoTest {

	private static final Instant AGORA = Instant.parse("2026-12-03T12:00:00Z");

	@Test
	void mensagemFicaNumaLinhaEEncurtaComReticencias() {
		assertThat(Notificacao.mensagem("  Novo\ncomentário   em\t“A”  ")).isEqualTo("Novo comentário em “A”");

		String longa = Notificacao.mensagem("x".repeat(600));
		assertThat(longa).hasSize(Notificacao.TAMANHO_MENSAGEM).endsWith("…");
		// Não corta um emoji (par substituto) ao meio.
		String comEmoji = Notificacao.mensagem("x".repeat(Notificacao.TAMANHO_MENSAGEM - 2) + "😀" + "fim");
		assertThat(comEmoji).endsWith("x…").hasSizeLessThanOrEqualTo(Notificacao.TAMANHO_MENSAGEM);

		assertThatThrownBy(() -> Notificacao.mensagem("  \n ")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void entidadeVemDoTipoELidaGuardaAPrimeiraLeitura() {
		UUID processo = UUID.randomUUID();
		Notificacao notificacao = new Notificacao(UUID.randomUUID(), TipoNotificacao.PRAZO_ATRIBUIDO, "Prazo",
				processo, UUID.randomUUID(), AGORA);

		assertThat(notificacao.getEntidade()).isEqualTo(EntidadeNotificada.PROCESSO);
		assertThat(notificacao.getEntidadeId()).isEqualTo(processo);
		assertThat(notificacao.isLida()).isFalse();

		assertThat(notificacao.marcarComoLida(AGORA.plusSeconds(60))).isTrue();
		assertThat(notificacao.marcarComoLida(AGORA.plusSeconds(120))).isFalse();
		assertThat(notificacao.getLidaEm()).isEqualTo(AGORA.plusSeconds(60));
		assertThat(notificacao.isLida()).isTrue();
	}

}
