package br.com.juridora.processo.dominio.modelo;

import static br.com.juridora.ApoioApi.numeroCnj;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** RN11: número CNJ no formato da Resolução CNJ 65/2008, com dígito verificador e tribunal. */
class NumeroCnjTest {

	/** Dígito verificador calculado pelo Anexo VIII da Resolução (98 − resto da divisão por 97). */
	private static final String VALIDO = "0001234-91.2026.8.05.0001";

	@Test
	void aceitaComOuSemPontuacaoEGuardaSoOsDigitos() {
		NumeroCnj comPontuacao = NumeroCnj.de(VALIDO);
		NumeroCnj semPontuacao = NumeroCnj.de(" 00012349120268050001 ");

		assertThat(comPontuacao).isEqualTo(semPontuacao);
		assertThat(comPontuacao.valor()).isEqualTo("00012349120268050001");
		assertThat(comPontuacao.formatado()).isEqualTo(VALIDO);
		assertThat(comPontuacao.ano()).isEqualTo(2026);
		assertThat(comPontuacao.tribunal()).isEqualTo("TJBA");
	}

	@Test
	void recusaDigitoVerificadorErrado() {
		// O exemplo antigo da documentação tinha 56 no lugar de 91.
		assertThatThrownBy(() -> NumeroCnj.de("0001234-56.2026.8.05.0001"))
				.isInstanceOf(ValidacaoException.class)
				.hasMessage("Número CNJ inválido: o dígito verificador não confere.");
	}

	@ParameterizedTest
	@ValueSource(strings = {"0001234-91.2026.8.05.000", "0001234912026805000123", "0001234-9A.2026.8.05.0001",
			"abc"})
	void recusaTamanhoOuCaractereFora(String numero) {
		assertThatThrownBy(() -> NumeroCnj.de(numero))
				.hasMessage("O número CNJ deve ter 20 dígitos (NNNNNNN-DD.AAAA.J.TR.OOOO).");
	}

	@Test
	void numeroEObrigatorio() {
		assertThatThrownBy(() -> NumeroCnj.de("  ")).hasMessage("O número CNJ é obrigatório.");
		assertThatThrownBy(() -> NumeroCnj.de(null)).hasMessage("O número CNJ é obrigatório.");
	}

	@ParameterizedTest(name = "{0}.{1} → {2}")
	@CsvSource({
			"1, 00, STF", "2, 00, CNJ", "3, 00, STJ",
			"4, 01, TRF1", "4, 06, TRF6", "4, 90, CJF",
			"5, 00, TST", "5, 05, TRT5", "5, 24, TRT24", "5, 90, CSJT",
			"6, 00, TSE", "6, 26, TRE-SP",
			"7, 00, STM", "7, 12, CJM12",
			"8, 01, TJAC", "8, 05, TJBA", "8, 07, TJDFT", "8, 13, TJMG", "8, 19, TJRJ", "8, 26, TJSP", "8, 27, TJTO",
			"9, 13, TJMMG", "9, 21, TJMRS", "9, 26, TJMSP"})
	void identificaOTribunalPeloSegmentoEPeloCodigo(String segmento, String tribunal, String sigla) {
		assertThat(NumeroCnj.de(numeroCnj(segmento, tribunal)).tribunal()).isEqualTo(sigla);
	}

	@ParameterizedTest(name = "{0}.{1}")
	@CsvSource({"0, 01", "1, 01", "4, 07", "5, 25", "6, 28", "7, 13", "8, 00", "8, 28", "9, 05"})
	void recusaSegmentoOuTribunalInexistente(String segmento, String tribunal) {
		assertThatThrownBy(() -> NumeroCnj.de(numeroCnj(segmento, tribunal)))
				.hasMessage("Número CNJ inválido: segmento da Justiça ou tribunal inexistente.");
	}

}
