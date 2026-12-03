package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Categoria;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;

/** Categoria como os casos de uso a expõem (HU31). */
public record DadosDaCategoria(UUID id, String nome, TipoCategoria tipo, UUID criadoPor, Instant criadoEm,
		Instant atualizadoEm) {

	public static DadosDaCategoria de(Categoria categoria) {
		return new DadosDaCategoria(categoria.getId(), categoria.getNome(), categoria.getTipo(),
				categoria.getCreatedBy(), categoria.getCreatedAt(), categoria.getUpdatedAt());
	}

}
