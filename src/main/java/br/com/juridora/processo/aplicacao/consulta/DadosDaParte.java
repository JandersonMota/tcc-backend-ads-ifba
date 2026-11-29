package br.com.juridora.processo.aplicacao.consulta;

import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Parte;
import br.com.juridora.processo.dominio.modelo.Polo;
import br.com.juridora.processo.dominio.modelo.TipoPessoa;

/**
 * Parte do processo como os casos de uso a expõem (HU15).
 *
 * @param documento CPF ou CNPJ sem pontuação, ou {@code null} se não informado
 */
public record DadosDaParte(UUID id, String nome, TipoPessoa tipoPessoa, String documento, Polo polo) {

	public static DadosDaParte de(Parte parte) {
		return new DadosDaParte(parte.getId(), parte.getNome(), parte.getTipoPessoa(), parte.getDocumento(),
				parte.getPolo());
	}

}
