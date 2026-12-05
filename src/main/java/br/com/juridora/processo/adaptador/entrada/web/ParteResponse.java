package br.com.juridora.processo.adaptador.entrada.web;

import java.util.UUID;

import br.com.juridora.processo.aplicacao.consulta.DadosDaParte;
import br.com.juridora.processo.dominio.modelo.Polo;
import br.com.juridora.processo.dominio.modelo.TipoPessoa;
import org.jspecify.annotations.Nullable;

/** Parte do processo nas respostas (HU15); o documento vem sem pontuação ou {@code null}. */
record ParteResponse(UUID id, String nome, TipoPessoa tipoPessoa, @Nullable String documento, Polo polo) {

	static ParteResponse de(DadosDaParte parte) {
		return new ParteResponse(parte.id(), parte.nome(), parte.tipoPessoa(), parte.documento(), parte.polo());
	}

}
