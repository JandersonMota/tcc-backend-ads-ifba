package br.com.juridora.escritorio.adaptador.entrada.web;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.escritorio.LimitesDoPlano;
import br.com.juridora.escritorio.aplicacao.consulta.DadosDoEscritorio;
import br.com.juridora.escritorio.dominio.modelo.Plano;

/** O escritório do usuário autenticado e os limites do plano (RN09). */
record EscritorioResponse(UUID id, String nome, Plano plano, boolean ativo, Instant cadastradoEm,
		LimitesResponse limites) {

	/**
	 * @param usuariosAtivos     máximo de usuários ativos, contando o proprietário
	 * @param clientes           máximo de clientes cadastrados, ativos ou desativados
	 * @param processos          máximo de processos cadastrados, em qualquer status
	 * @param armazenamentoBytes espaço máximo dos documentos, em bytes
	 */
	record LimitesResponse(int usuariosAtivos, int clientes, int processos, long armazenamentoBytes) {

		static LimitesResponse de(LimitesDoPlano limites) {
			return new LimitesResponse(limites.usuariosAtivos(), limites.clientes(), limites.processos(),
					limites.armazenamento().toBytes());
		}

	}

	static EscritorioResponse de(DadosDoEscritorio dados) {
		return new EscritorioResponse(dados.id(), dados.nome(), dados.plano(), dados.ativo(), dados.cadastradoEm(),
				LimitesResponse.de(dados.limites()));
	}

}
