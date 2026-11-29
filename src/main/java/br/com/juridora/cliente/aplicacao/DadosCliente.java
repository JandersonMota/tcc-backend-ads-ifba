package br.com.juridora.cliente.aplicacao;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import br.com.juridora.cliente.dominio.Cliente;
import br.com.juridora.cliente.dominio.EstadoCivil;
import br.com.juridora.cliente.dominio.QualificacaoCivil;
import br.com.juridora.cliente.dominio.TipoCliente;

/** Cliente como a gestão de clientes o expõe (HU13). */
public record DadosCliente(UUID id, TipoCliente tipo, String nome, String documento, String nacionalidade,
		EstadoCivil estadoCivil, String profissao, String email, List<String> telefones, DadosEndereco endereco,
		boolean ativo, Instant cadastradoEm) {

	static DadosCliente de(Cliente cliente) {
		QualificacaoCivil qualificacao = cliente.getQualificacao();
		boolean semQualificacao = qualificacao == null;
		return new DadosCliente(cliente.getId(), cliente.getTipo(), cliente.getNome(), cliente.getDocumento(),
				semQualificacao ? null : qualificacao.getNacionalidade(),
				semQualificacao ? null : qualificacao.getEstadoCivil(),
				semQualificacao ? null : qualificacao.getProfissao(),
				cliente.getEmail(), cliente.getTelefones(), DadosEndereco.de(cliente.getEndereco()), cliente.isAtivo(),
				cliente.getCreatedAt());
	}

}
