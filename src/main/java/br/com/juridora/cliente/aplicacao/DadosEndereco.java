package br.com.juridora.cliente.aplicacao;

import br.com.juridora.cliente.dominio.Endereco;

/** Endereço do cliente na entrada e na saída da gestão de clientes; todos os campos são opcionais. */
public record DadosEndereco(String cep, String logradouro, String numero, String complemento, String bairro,
		String cidade, String uf) {

	Endereco paraDominio() {
		return new Endereco(cep, logradouro, numero, complemento, bairro, cidade, uf);
	}

	static DadosEndereco de(Endereco endereco) {
		if (endereco == null) {
			return null;
		}
		return new DadosEndereco(endereco.getCep(), endereco.getLogradouro(), endereco.getNumero(),
				endereco.getComplemento(), endereco.getBairro(), endereco.getCidade(), endereco.getUf());
	}

}
