package br.com.juridora.cliente.adaptador.entrada.web;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.com.juridora.cliente.aplicacao.DadosCliente;
import br.com.juridora.cliente.aplicacao.DadosEndereco;
import br.com.juridora.cliente.dominio.EstadoCivil;
import br.com.juridora.cliente.dominio.TipoCliente;
import org.jspecify.annotations.Nullable;

/**
 * Cliente nas respostas de {@code /api/clientes} (HU13). Documento, CEP e telefones vêm sem
 * pontuação (a máscara é do frontend); {@code telefones} é vazia se não há nenhum, e
 * {@code endereco} é {@code null} se não foi informado.
 */
record ClienteResponse(UUID id, TipoCliente tipo, String nome, String documento, @Nullable String nacionalidade,
		@Nullable EstadoCivil estadoCivil, @Nullable String profissao, @Nullable String email,
		List<String> telefones, @Nullable EnderecoResponse endereco, boolean ativo, Instant cadastradoEm) {

	static ClienteResponse de(DadosCliente cliente) {
		return new ClienteResponse(cliente.id(), cliente.tipo(), cliente.nome(), cliente.documento(),
				cliente.nacionalidade(), cliente.estadoCivil(), cliente.profissao(), cliente.email(),
				cliente.telefones(), EnderecoResponse.de(cliente.endereco()), cliente.ativo(), cliente.cadastradoEm());
	}

	record EnderecoResponse(@Nullable String cep, @Nullable String logradouro, @Nullable String numero,
			@Nullable String complemento, @Nullable String bairro, @Nullable String cidade, @Nullable String uf) {

		static EnderecoResponse de(DadosEndereco endereco) {
			if (endereco == null) {
				return null;
			}
			return new EnderecoResponse(endereco.cep(), endereco.logradouro(), endereco.numero(),
					endereco.complemento(), endereco.bairro(), endereco.cidade(), endereco.uf());
		}

	}

}
