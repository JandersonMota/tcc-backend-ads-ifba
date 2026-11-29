package br.com.juridora.processo.aplicacao.comando;

import br.com.juridora.processo.dominio.modelo.Polo;
import br.com.juridora.processo.dominio.modelo.TipoPessoa;

/** Dados de uma parte para adicionar ou substituir (HU15); o domínio valida. */
public record SalvarParteComando(String nome, TipoPessoa tipoPessoa, String documento, Polo polo) {
}
