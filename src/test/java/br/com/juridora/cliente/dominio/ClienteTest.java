package br.com.juridora.cliente.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Arrays;
import java.util.List;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;

/** HU13: dados do cliente normalizados e validados, e a desativação (RN09). */
class ClienteTest {

	private static final String CPF = "529.982.247-25";
	private static final String CNPJ = "11.222.333/0001-81";

	@Test
	void clienteNovoFicaAtivoComOsDadosNormalizados() {
		Cliente cliente = new Cliente(TipoCliente.PF, "  Ana Souza ", CPF,
				new QualificacaoCivil(" brasileira ", EstadoCivil.CASADO, " Engenheira "), " Ana@Exemplo.COM ",
				List.of("(71) 99999-0000", "+55 71 3333-4444"),
				new Endereco("40000-000", " Av. Sete ", "100", null, "Centro", "Salvador", "ba"));

		assertThat(cliente.isAtivo()).isTrue();
		assertThat(cliente.getNome()).isEqualTo("Ana Souza");
		assertThat(cliente.getDocumento()).isEqualTo("52998224725");
		assertThat(cliente.getQualificacao().getNacionalidade()).isEqualTo("brasileira");
		assertThat(cliente.getQualificacao().getEstadoCivil()).isEqualTo(EstadoCivil.CASADO);
		assertThat(cliente.getQualificacao().getProfissao()).isEqualTo("Engenheira");
		assertThat(cliente.getEmail()).isEqualTo("ana@exemplo.com");
		assertThat(cliente.getTelefones()).containsExactly("71999990000", "557133334444");
		assertThat(cliente.getEndereco().getCep()).isEqualTo("40000000");
		assertThat(cliente.getEndereco().getLogradouro()).isEqualTo("Av. Sete");
		assertThat(cliente.getEndereco().getComplemento()).isNull();
		assertThat(cliente.getEndereco().getUf()).isEqualTo("BA");
	}

	@Test
	void camposOpcionaisVaziosFicamNulos() {
		Cliente cliente = new Cliente(TipoCliente.PF, "Ana", CPF, new QualificacaoCivil(" ", null, ""), " ",
				Arrays.asList("", null, " "), new Endereco("", null, " ", null, null, null, ""));

		assertThat(cliente.getQualificacao()).isNull();
		assertThat(cliente.getEmail()).isNull();
		assertThat(cliente.getTelefones()).isEmpty();
		assertThat(cliente.getEndereco()).isNull();
	}

	@Test
	void telefonesRepetidosEntramUmaVezNaOrdemInformada() {
		Cliente cliente = new Cliente(TipoCliente.PF, "Ana", CPF, null, null,
				List.of("71 3333-4444", "(71) 99999-0000", "7133334444"), null);

		assertThat(cliente.getTelefones()).containsExactly("7133334444", "71999990000");
	}

	@Test
	void qualificacaoCivilESoDePessoaFisica() {
		QualificacaoCivil qualificacao = new QualificacaoCivil(null, null, "Comércio");

		assertThatThrownBy(() -> new Cliente(TipoCliente.PJ, "Empresa", CNPJ, qualificacao, null, null, null))
				.hasMessage("Nacionalidade, estado civil e profissão são só de pessoa física.");
		assertThat(new Cliente(TipoCliente.PJ, "Empresa", CNPJ, new QualificacaoCivil(null, null, " "), null, null,
				null).getQualificacao()).isNull();
	}

	@Test
	void dadosInvalidosSaoRecusados() {
		assertThatThrownBy(() -> new Cliente(null, "Ana", CPF, null, null, null, null))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Cliente(TipoCliente.PF, " ", CPF, null, null, null, null))
				.hasMessage("O nome é obrigatório.");
		assertThatThrownBy(() -> new Cliente(TipoCliente.PF, "Ana", CPF, null, "sem-arroba", null, null))
				.hasMessage("O e-mail é inválido.");
		assertThatThrownBy(() -> new Cliente(TipoCliente.PF, "Ana", CPF, null, null, List.of("9999-0000"), null))
				.hasMessage("Cada telefone deve ter DDD e de 10 a 13 dígitos.");
		assertThatThrownBy(() -> new Cliente(TipoCliente.PF, "Ana", CPF, null, null, List.of("7130000001",
				"7130000002", "7130000003", "7130000004", "7130000005", "7130000006"), null))
				.hasMessage("O cliente pode ter até 5 telefones.");
		assertThatThrownBy(() -> new QualificacaoCivil("x".repeat(61), null, null))
				.hasMessage("A nacionalidade deve ter até 60 caracteres.");
		assertThatThrownBy(() -> new Endereco("4000-000", null, null, null, null, null, null))
				.hasMessage("O CEP deve ter 8 dígitos.");
		assertThatThrownBy(() -> new Endereco(null, null, null, null, null, null, "XX"))
				.hasMessage("UF inválida.");
	}

	@Test
	void alterarPodeCorrigirOTipoEODocumento() {
		Cliente cliente = new Cliente(TipoCliente.PF, "Ana", CPF,
				new QualificacaoCivil("brasileira", EstadoCivil.SOLTEIRO, null), null, List.of("71999990000"), null);

		cliente.alterar(TipoCliente.PJ, "Ana Ltda", CNPJ, null, null, null, null);

		assertThat(cliente.getTipo()).isEqualTo(TipoCliente.PJ);
		assertThat(cliente.getDocumento()).isEqualTo("11222333000181");
		assertThat(cliente.getQualificacao()).isNull();
		assertThat(cliente.getTelefones()).isEmpty();
	}

	@Test
	void desativarEReativarDizemSeMudaramAlgo() {
		Cliente cliente = new Cliente(TipoCliente.PF, "Ana", CPF, null, null, null, null);

		assertThat(cliente.desativar()).isTrue();
		assertThat(cliente.isAtivo()).isFalse();
		assertThat(cliente.desativar()).isFalse();
		assertThat(cliente.reativar()).isTrue();
		assertThat(cliente.isAtivo()).isTrue();
		assertThat(cliente.reativar()).isFalse();
	}

}
