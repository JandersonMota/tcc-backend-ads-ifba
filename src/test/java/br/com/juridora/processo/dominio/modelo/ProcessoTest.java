package br.com.juridora.processo.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;

/** HU14: dados do processo normalizados e validados, e a mudança de status. */
class ProcessoTest {

	private static final LocalDate HOJE = LocalDate.of(2026, 11, 28);
	private static final NumeroCnj NUMERO = NumeroCnj.de("0001234-91.2026.8.05.0001");

	@Test
	void processoNovoFicaAtivoComTribunalDerivadoDoNumero() {
		Processo processo = new Processo(NUMERO, " Salvador ", "1ª Vara Cível", " Procedimento Comum Cível ",
				"Dano Moral", new BigDecimal("15000.5"), LocalDate.of(2026, 3, 10), HOJE);

		assertThat(processo.getStatus()).isEqualTo(StatusProcesso.ATIVO);
		assertThat(processo.getNumeroCnj()).isEqualTo(NUMERO);
		assertThat(processo.getTribunal()).isEqualTo("TJBA");
		assertThat(processo.getComarca()).isEqualTo("Salvador");
		assertThat(processo.getClasse()).isEqualTo("Procedimento Comum Cível");
		assertThat(processo.getValorCausa()).isEqualByComparingTo("15000.50").hasToString("15000.50");
		assertThat(processo.getDataDistribuicao()).isEqualTo(LocalDate.of(2026, 3, 10));
	}

	@Test
	void soONumeroEObrigatorio() {
		Processo processo = new Processo(NUMERO, " ", "", null, null, null, null, HOJE);

		assertThat(processo.getComarca()).isNull();
		assertThat(processo.getVara()).isNull();
		assertThat(processo.getValorCausa()).isNull();
		assertThat(processo.getDataDistribuicao()).isNull();
		assertThatThrownBy(() -> new Processo(null, null, null, null, null, null, null, HOJE))
				.hasMessage("O número CNJ é obrigatório.");
	}

	@Test
	void valorDaCausaNaoENegativoNemTemMaisDeDuasCasas() {
		assertThatThrownBy(() -> processoCom(new BigDecimal("-1"), null))
				.hasMessage("O valor da causa não pode ser negativo.");
		assertThatThrownBy(() -> processoCom(new BigDecimal("10.123"), null))
				.hasMessage("O valor da causa deve ter no máximo 2 casas decimais.");
		assertThatThrownBy(() -> processoCom(new BigDecimal("10000000000000.00"), null))
				.hasMessage("O valor da causa passa do máximo permitido.");
		assertThat(processoCom(new BigDecimal("10.100"), null).getValorCausa()).hasToString("10.10");
	}

	@Test
	void dataDeDistribuicaoNaoFicaNoFuturoNemAntesDoAnoDoNumero() {
		assertThatThrownBy(() -> processoCom(null, HOJE.plusDays(1)))
				.hasMessage("A data de distribuição não pode estar no futuro.");
		assertThatThrownBy(() -> processoCom(null, LocalDate.of(2025, 12, 31)))
				.hasMessage("A data de distribuição não pode ser anterior ao ano do número CNJ.");
		assertThat(processoCom(null, HOJE).getDataDistribuicao()).isEqualTo(HOJE);
	}

	@Test
	void anoDoNumeroNaoFicaNoFuturo() {
		assertThatThrownBy(() -> new Processo(NUMERO, null, null, null, null, null, null, LocalDate.of(2025, 12, 31)))
				.hasMessage("Número CNJ inválido: o ano do ajuizamento está no futuro.");
	}

	@Test
	void textoAlemDoTamanhoERecusado() {
		assertThatThrownBy(() -> new Processo(NUMERO, "x".repeat(101), null, null, null, null, null, HOJE))
				.hasMessage("A comarca deve ter até 100 caracteres.");
	}

	@Test
	void alterarTrocaONumeroEOTribunalSemMudarOStatus() {
		Processo processo = processoCom(null, null);
		processo.mudarStatus(StatusProcesso.SUSPENSO);
		NumeroCnj trabalhista = NumeroCnj.de(br.com.juridora.ApoioApi.numeroCnj("5", "05"));

		processo.alterar(trabalhista, null, "2ª Vara do Trabalho", null, null, null, null, HOJE);

		assertThat(processo.getNumeroCnj()).isEqualTo(trabalhista);
		assertThat(processo.getTribunal()).isEqualTo("TRT5");
		assertThat(processo.getVara()).isEqualTo("2ª Vara do Trabalho");
		assertThat(processo.getStatus()).isEqualTo(StatusProcesso.SUSPENSO);
	}

	@Test
	void mudarStatusDizSeMudouEAceitaQualquerTransicao() {
		Processo processo = processoCom(null, null);

		assertThat(processo.mudarStatus(StatusProcesso.ATIVO)).isFalse();
		assertThat(processo.mudarStatus(StatusProcesso.DESATIVADO)).isTrue();
		assertThat(processo.mudarStatus(StatusProcesso.SUSPENSO)).isTrue();
		assertThat(processo.mudarStatus(StatusProcesso.ATIVO)).isTrue();
		assertThat(processo.getStatus()).isEqualTo(StatusProcesso.ATIVO);
	}

	private static Processo processoCom(BigDecimal valorCausa, LocalDate dataDistribuicao) {
		return new Processo(NUMERO, null, null, null, null, valorCausa, dataDistribuicao, HOJE);
	}

}
