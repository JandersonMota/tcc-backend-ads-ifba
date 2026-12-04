package br.com.juridora.escritorio.aplicacao.consulta;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.escritorio.LimitesDoPlano;
import br.com.juridora.escritorio.dominio.modelo.Escritorio;
import br.com.juridora.escritorio.dominio.modelo.Plano;

/** O escritório da execução e os limites do plano dele, como saem da aplicação. */
public record DadosDoEscritorio(UUID id, String nome, Plano plano, boolean ativo, Instant cadastradoEm,
		LimitesDoPlano limites) {

	public static DadosDoEscritorio de(Escritorio escritorio, LimitesDoPlano limites) {
		return new DadosDoEscritorio(escritorio.getId(), escritorio.getNome(), escritorio.getPlano(),
				escritorio.isAtivo(), escritorio.getCreatedAt(), limites);
	}

}
