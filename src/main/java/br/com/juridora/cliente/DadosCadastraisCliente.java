package br.com.juridora.cliente;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dados cadastrais de um cliente nos eventos do módulo (HU13), como o consumidor precisa para
 * registrar o antes e o depois (auditoria, HU12). Valores como ficam gravados: documento,
 * CEP e telefones sem pontuação; campos não informados são {@code null}, e {@code telefones}
 * é uma lista vazia quando não há nenhum.
 */
public record DadosCadastraisCliente(String tipo, String nome, String documento, String nacionalidade,
		String estadoCivil, String profissao, String email, List<String> telefones, String cep, String logradouro,
		String numero, String complemento, String bairro, String cidade, String uf) {

	public DadosCadastraisCliente {
		telefones = telefones == null ? List.of() : List.copyOf(telefones);
	}

	/** Campo → valor, na ordem do cadastro, incluindo os nulos. */
	public Map<String, Object> campos() {
		Map<String, Object> campos = new LinkedHashMap<>();
		campos.put("tipo", tipo);
		campos.put("nome", nome);
		campos.put("documento", documento);
		campos.put("nacionalidade", nacionalidade);
		campos.put("estadoCivil", estadoCivil);
		campos.put("profissao", profissao);
		campos.put("email", email);
		campos.put("telefones", telefones);
		campos.put("cep", cep);
		campos.put("logradouro", logradouro);
		campos.put("numero", numero);
		campos.put("complemento", complemento);
		campos.put("bairro", bairro);
		campos.put("cidade", cidade);
		campos.put("uf", uf);
		return campos;
	}

}
