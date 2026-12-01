package br.com.juridora.financeiro.adaptador.entrada.web;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.aplicacao.consulta.DadosDaContaReceber;
import br.com.juridora.financeiro.dominio.modelo.StatusConta;

/** Conta a receber nas respostas (HU23); o valor vem com duas casas (RN22) e o status, como o usuário vê. */
record ContaReceberResponse(UUID id, UUID clienteId, UUID honorarioId, String descricao, BigDecimal valor,
		LocalDate vencimento, StatusConta status, UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

	static ContaReceberResponse de(DadosDaContaReceber conta) {
		return new ContaReceberResponse(conta.id(), conta.clienteId(), conta.honorarioId(), conta.descricao(),
				conta.valor(), conta.vencimento(), conta.status(), conta.criadoPor(), conta.criadoEm(),
				conta.atualizadoEm());
	}

}
