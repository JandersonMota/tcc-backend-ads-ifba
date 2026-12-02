package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.CentroCusto;

/** Centro de custo como os casos de uso o expõem (HU31). */
public record DadosDoCentroCusto(UUID id, String nome, UUID criadoPor, Instant criadoEm, Instant atualizadoEm) {

	public static DadosDoCentroCusto de(CentroCusto centroCusto) {
		return new DadosDoCentroCusto(centroCusto.getId(), centroCusto.getNome(), centroCusto.getCreatedBy(),
				centroCusto.getCreatedAt(), centroCusto.getUpdatedAt());
	}

}
