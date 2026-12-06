package br.com.juridora.cliente.adaptador.entrada.web;

import java.util.List;

import br.com.juridora.cliente.aplicacao.DadosEndereco;
import br.com.juridora.cliente.aplicacao.SalvarClienteComando;
import br.com.juridora.cliente.dominio.Cliente;
import br.com.juridora.cliente.dominio.Endereco;
import br.com.juridora.cliente.dominio.EstadoCivil;
import br.com.juridora.cliente.dominio.QualificacaoCivil;
import br.com.juridora.cliente.dominio.TipoCliente;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Corpo de {@code POST /api/clientes} e {@code PUT /api/clientes/{id}} (HU13). A edição
 * substitui o cadastro inteiro. Não tem {@code tenantId}: o cliente é do escritório do token.
 * O documento é validado (dígitos verificadores) pelo domínio. Nacionalidade, estado civil e
 * profissão são só de pessoa física: enviados para PJ, a resposta é {@code 400}.
 */
record ClienteRequest(
		@Schema(description = "PF (CPF) ou PJ (CNPJ)", example = "PF")
		@NotNull(message = "O tipo do cliente é obrigatório (PF ou PJ).")
		TipoCliente tipo,

		@Schema(description = "Nome ou razão social", example = "Ana Souza")
		@NotBlank(message = "O nome é obrigatório.")
		@Size(max = Cliente.TAMANHO_MAXIMO_NOME, message = "O nome deve ter até {max} caracteres.")
		String nome,

		@Schema(description = "CPF ou CNPJ (inclusive alfanumérico), com ou sem pontuação",
				example = "529.982.247-25")
		@NotBlank(message = "O documento é obrigatório.")
		@Size(max = 20, message = "O documento deve ter até {max} caracteres.")
		String documento,

		@Schema(description = "Só para PF", example = "brasileira")
		@Size(max = QualificacaoCivil.TAMANHO_NACIONALIDADE,
				message = "A nacionalidade deve ter até {max} caracteres.")
		String nacionalidade,

		@Schema(description = "Só para PF", example = "CASADO")
		EstadoCivil estadoCivil,

		@Schema(description = "Só para PF", example = "Engenheira")
		@Size(max = QualificacaoCivil.TAMANHO_PROFISSAO,
				message = "A profissão deve ter até {max} caracteres.")
		String profissao,

		@Schema(example = "ana@exemplo.com")
		@Email(message = "O e-mail é inválido.")
		@Size(max = Cliente.TAMANHO_MAXIMO_EMAIL, message = "O e-mail deve ter até {max} caracteres.")
		String email,

		@ArraySchema(arraySchema = @Schema(description = "De 1 a 5, com DDD; o primeiro é o principal"),
				schema = @Schema(description = "Pontuação é ignorada", example = "(71) 99999-0000"))
		@NotEmpty(message = Cliente.TELEFONE_OBRIGATORIO)
		@Size(max = Cliente.MAXIMO_TELEFONES, message = "O cliente pode ter até {max} telefones.")
		List<@Size(max = 25, message = "Cada telefone deve ter até {max} caracteres.") String> telefones,

		@Valid
		EnderecoRequest endereco) {

	SalvarClienteComando paraComando() {
		return new SalvarClienteComando(tipo, nome, documento, nacionalidade, estadoCivil, profissao, email,
				telefones, endereco == null ? null : endereco.paraDados());
	}

	/** Endereço opcional; o domínio valida o CEP (8 dígitos) e a UF. */
	record EnderecoRequest(
			@Schema(example = "40000-000") @Size(max = 10, message = "O CEP deve ter até {max} caracteres.")
			String cep,

			@Schema(example = "Avenida Sete de Setembro")
			@Size(max = Endereco.TAMANHO_LOGRADOURO, message = "O logradouro deve ter até {max} caracteres.")
			String logradouro,

			@Schema(example = "100")
			@Size(max = Endereco.TAMANHO_NUMERO, message = "O número deve ter até {max} caracteres.")
			String numero,

			@Schema(example = "Sala 2")
			@Size(max = Endereco.TAMANHO_COMPLEMENTO, message = "O complemento deve ter até {max} caracteres.")
			String complemento,

			@Schema(example = "Centro")
			@Size(max = Endereco.TAMANHO_BAIRRO, message = "O bairro deve ter até {max} caracteres.")
			String bairro,

			@Schema(example = "Salvador")
			@Size(max = Endereco.TAMANHO_CIDADE, message = "A cidade deve ter até {max} caracteres.")
			String cidade,

			@Schema(example = "BA") @Size(max = 2, message = "A UF deve ter {max} letras.")
			String uf) {

		DadosEndereco paraDados() {
			return new DadosEndereco(cep, logradouro, numero, complemento, bairro, cidade, uf);
		}

	}

}
