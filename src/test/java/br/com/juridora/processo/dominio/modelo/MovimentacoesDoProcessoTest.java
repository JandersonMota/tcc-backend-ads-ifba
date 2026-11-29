package br.com.juridora.processo.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** HU16: regras das movimentações conferidas pelo {@link Processo} (RF15, RN14). */
class MovimentacoesDoProcessoTest {

	private static final LocalDate HOJE = LocalDate.of(2026, 11, 29);

	/** Ajuizado em 2025 (AAAA do número). */
	private Processo processo;

	@BeforeEach
	void preparar() {
		processo = new Processo(NumeroCnj.de("0001234-28.2025.8.05.0001"), null, null, null, null, null, null, HOJE);
		ReflectionTestUtils.setField(processo, "id", UUID.randomUUID());
	}

	@Test
	void registraManualComDescricaoSemEspacosNasPontas() {
		Movimentacao movimentacao = processo.registrarMovimentacao(HOJE, "  Sentença publicada  ", HOJE);

		assertThat(movimentacao.getProcessoId()).isEqualTo(processo.getId());
		assertThat(movimentacao.getData()).isEqualTo(HOJE);
		assertThat(movimentacao.getDescricao()).isEqualTo("Sentença publicada");
		assertThat(movimentacao.getOrigem()).isEqualTo(OrigemMovimentacao.MANUAL);
	}

	@Test
	void dataNoFuturoOuAntesDoAnoDoNumeroERecusada() {
		assertThatThrownBy(() -> processo.registrarMovimentacao(HOJE.plusDays(1), "Audiência", HOJE))
				.isInstanceOf(ValidacaoException.class).hasMessage("A data da movimentação não pode estar no futuro.");
		assertThatThrownBy(() -> processo.registrarMovimentacao(LocalDate.of(2024, 12, 31), "Antiga", HOJE))
				.isInstanceOf(ValidacaoException.class).hasMessageContaining("ano do número CNJ");
		assertThatThrownBy(() -> processo.registrarMovimentacao(null, "Sem data", HOJE))
				.isInstanceOf(ValidacaoException.class);
		assertThat(processo.registrarMovimentacao(LocalDate.of(2025, 1, 1), "Distribuído", HOJE).getData())
				.isEqualTo(LocalDate.of(2025, 1, 1));
	}

	@Test
	void descricaoVaziaOuLongaDemaisERecusada() {
		assertThatThrownBy(() -> processo.registrarMovimentacao(HOJE, "   ", HOJE))
				.isInstanceOf(ValidacaoException.class).hasMessage("A descrição da movimentação é obrigatória.");
		assertThatThrownBy(() -> processo.registrarMovimentacao(HOJE, null, HOJE))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.registrarMovimentacao(HOJE,
				"x".repeat(Movimentacao.TAMANHO_DESCRICAO + 1), HOJE)).isInstanceOf(ValidacaoException.class);
		assertThat(processo.registrarMovimentacao(HOJE, "x".repeat(Movimentacao.TAMANHO_DESCRICAO), HOJE)
				.getDescricao()).hasSize(Movimentacao.TAMANHO_DESCRICAO);
	}

	@Test
	void alteraEDizSeMudou() {
		Movimentacao movimentacao = processo.registrarMovimentacao(HOJE, "Sentença publicada", HOJE);

		assertThat(processo.alterarMovimentacao(movimentacao, HOJE, " Sentença publicada ", HOJE)).isFalse();
		assertThat(processo.alterarMovimentacao(movimentacao, HOJE.minusDays(2), "Sentença publicada", HOJE))
				.isTrue();
		assertThat(processo.alterarMovimentacao(movimentacao, HOJE.minusDays(2), "Sentença", HOJE)).isTrue();
		assertThat(movimentacao.getData()).isEqualTo(HOJE.minusDays(2));
		assertThat(movimentacao.getDescricao()).isEqualTo("Sentença");
	}

	@Test
	void alteracaoInvalidaNaoMudaNada() {
		Movimentacao movimentacao = processo.registrarMovimentacao(HOJE, "Sentença publicada", HOJE);

		assertThatThrownBy(() -> processo.alterarMovimentacao(movimentacao, HOJE.plusDays(1), "Outra", HOJE))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.alterarMovimentacao(movimentacao, HOJE.minusDays(1), " ", HOJE))
				.isInstanceOf(ValidacaoException.class);
		assertThat(movimentacao.getData()).isEqualTo(HOJE);
		assertThat(movimentacao.getDescricao()).isEqualTo("Sentença publicada");
	}

	@Test
	void soProcessoAtivoMexeNasMovimentacoes() {
		Movimentacao movimentacao = processo.registrarMovimentacao(HOJE, "Petição protocolada", HOJE);

		for (StatusProcesso status : new StatusProcesso[] { StatusProcesso.SUSPENSO, StatusProcesso.DESATIVADO }) {
			processo.mudarStatus(status);
			assertThatThrownBy(() -> processo.registrarMovimentacao(HOJE, "Nova", HOJE))
					.isInstanceOf(ProcessoNaoAtivoException.class).hasMessageContaining("Reative o processo");
			assertThatThrownBy(() -> processo.alterarMovimentacao(movimentacao, HOJE, "Editada", HOJE))
					.isInstanceOf(ProcessoNaoAtivoException.class);
			assertThatThrownBy(() -> processo.removerMovimentacao(movimentacao))
					.isInstanceOf(ProcessoNaoAtivoException.class);
		}
		assertThat(movimentacao.getDescricao()).isEqualTo("Petição protocolada");

		processo.mudarStatus(StatusProcesso.ATIVO);
		processo.removerMovimentacao(movimentacao);
	}

	@Test
	void movimentacaoDeOutroProcessoNaoEEncontrada() {
		Processo outro = new Processo(NumeroCnj.de("0001234-91.2026.8.05.0001"), null, null, null, null, null, null,
				HOJE);
		ReflectionTestUtils.setField(outro, "id", UUID.randomUUID());
		Movimentacao doOutro = outro.registrarMovimentacao(HOJE, "Do outro", HOJE);

		assertThatThrownBy(() -> processo.alterarMovimentacao(doOutro, HOJE, "Invadida", HOJE))
				.isInstanceOf(MovimentacaoNaoEncontradaException.class);
		assertThatThrownBy(() -> processo.removerMovimentacao(doOutro))
				.isInstanceOf(MovimentacaoNaoEncontradaException.class);
	}

}
