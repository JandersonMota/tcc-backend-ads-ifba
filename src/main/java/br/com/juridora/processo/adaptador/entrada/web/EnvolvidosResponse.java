package br.com.juridora.processo.adaptador.entrada.web;

import java.util.List;
import java.util.UUID;

import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.identidade.UsuarioResumo;
import br.com.juridora.processo.aplicacao.consulta.DadosEnvolvidos;

/**
 * Resposta de {@code GET /api/processos/{id}/envolvidos} (HU15). Cliente ou advogado desativado
 * continua aparecendo, com {@code ativo = false}.
 */
record EnvolvidosResponse(List<Cliente> clientes, List<Advogado> advogados, List<ParteResponse> partes) {

	static EnvolvidosResponse de(DadosEnvolvidos envolvidos) {
		return new EnvolvidosResponse(envolvidos.clientes().stream().map(Cliente::de).toList(),
				envolvidos.advogados().stream().map(Advogado::de).toList(),
				envolvidos.partes().stream().map(ParteResponse::de).toList());
	}

	/** Cliente vinculado; o documento vem sem pontuação. */
	record Cliente(UUID id, String tipo, String nome, String documento, boolean ativo) {

		static Cliente de(ClienteResumo cliente) {
			return new Cliente(cliente.id(), cliente.tipo(), cliente.nome(), cliente.documento(), cliente.ativo());
		}

	}

	/** Usuário responsável pelo processo. */
	record Advogado(UUID id, String nome, String email, boolean ativo) {

		static Advogado de(UsuarioResumo usuario) {
			return new Advogado(usuario.id(), usuario.nome(), usuario.email(), usuario.ativo());
		}

	}

}
