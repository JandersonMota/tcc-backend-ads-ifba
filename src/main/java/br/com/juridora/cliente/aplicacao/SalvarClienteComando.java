package br.com.juridora.cliente.aplicacao;

import java.util.List;

import br.com.juridora.cliente.dominio.EstadoCivil;
import br.com.juridora.cliente.dominio.TipoCliente;

/**
 * Dados do cliente no cadastro e na edição (HU13). A edição substitui o cadastro inteiro:
 * campo opcional não enviado fica vazio.
 *
 * @param nacionalidade só para PF, como {@code estadoCivil} e {@code profissao}
 * @param telefones     {@code null} ou vazia para cliente sem telefone; o primeiro é o principal
 * @param endereco      {@code null} para cliente sem endereço
 */
public record SalvarClienteComando(TipoCliente tipo, String nome, String documento, String nacionalidade,
		EstadoCivil estadoCivil, String profissao, String email, List<String> telefones, DadosEndereco endereco) {
}
