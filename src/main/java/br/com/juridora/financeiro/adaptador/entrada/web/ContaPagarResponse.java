package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaPagar;
import br.com.juridora.financeiro.dominio.modelo.StatusConta;

/** Conta a pagar nas respostas (HU23); o valor vem com duas casas (RN22) e o status, como o usuário vê. */
record ContaPagarResponse(UUID id, String fornecedor, String descricao, BigDecimal valor, LocalDate vencimento,
		StatusConta status, UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

	static ContaPagarResponse de(DadosDaContaPagar conta) {
		return new ContaPagarResponse(conta.id(), conta.fornecedor(), conta.descricao(), conta.valor(),
				conta.vencimento(), conta.status(), conta.criadoPor(), conta.criadoEm(), conta.atualizadoEm());
	}

}
