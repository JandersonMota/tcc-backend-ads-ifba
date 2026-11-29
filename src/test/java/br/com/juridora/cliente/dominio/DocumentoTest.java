package br.com.juridora.cliente.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

/** HU13, RN10: CPF e CNPJ (inclusive alfanumérico) válidos, guardados sem pontuação. */
class DocumentoTest {

	@Test
	void cpfComOuSemPontuacaoFicaSoComOsDigitos() {
		assertThat(Documento.de(TipoCliente.PF, "529.982.247-25").valor()).isEqualTo("52998224725");
		assertThat(Documento.de(TipoCliente.PF, " 52998224725 ").valor()).isEqualTo("52998224725");
	}

	@ParameterizedTest
	@ValueSource(strings = {"529.982.247-24", "111.111.111-11", "5299822472", "529982247250", "52998224A25"})
	void cpfInvalidoERecusado(String cpf) {
		assertThatThrownBy(() -> Documento.de(TipoCliente.PF, cpf))
				.isInstanceOf(ValidacaoException.class).hasMessage("CPF inválido.");
	}

	@Test
	void cnpjNumericoContinuaValido() {
		assertThat(Documento.de(TipoCliente.PJ, "11.222.333/0001-81").valor()).isEqualTo("11222333000181");
	}

	@Test
	void cnpjAlfanumericoDaReceitaEValidoEFicaEmMaiusculas() {
		// Exemplo da Receita Federal para o CNPJ alfanumérico (IN RFB 2.229/2024).
		assertThat(Documento.de(TipoCliente.PJ, "12.ABC.345/01DE-35").valor()).isEqualTo("12ABC34501DE35");
		assertThat(Documento.de(TipoCliente.PJ, "12.abc.345/01de-35").valor()).isEqualTo("12ABC34501DE35");
	}

	@ParameterizedTest
	@ValueSource(strings = {"11.222.333/0001-82", "12.ABC.345/01DE-36", "00.000.000/0000-00", "12ABC34501DE3A",
			"1122233300018"})
	void cnpjInvalidoERecusado(String cnpj) {
		assertThatThrownBy(() -> Documento.de(TipoCliente.PJ, cnpj))
				.isInstanceOf(ValidacaoException.class).hasMessage("CNPJ inválido.");
	}

	@Test
	void documentoDoTipoErradoERecusado() {
		assertThatThrownBy(() -> Documento.de(TipoCliente.PJ, "529.982.247-25")).hasMessage("CNPJ inválido.");
		assertThatThrownBy(() -> Documento.de(TipoCliente.PF, "11.222.333/0001-81")).hasMessage("CPF inválido.");
	}

	@Test
	void documentoVazioERecusado() {
		assertThatThrownBy(() -> Documento.de(TipoCliente.PF, " "))
				.isInstanceOf(ValidacaoException.class).hasMessage("O documento é obrigatório.");
	}

}
