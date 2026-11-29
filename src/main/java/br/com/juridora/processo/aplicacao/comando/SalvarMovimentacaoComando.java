package br.com.juridora.processo.aplicacao.comando;

import java.time.LocalDate;

/** Data e descrição de uma movimentação para registrar ou substituir (HU16); o domínio valida. */
public record SalvarMovimentacaoComando(LocalDate data, String descricao) {
}
