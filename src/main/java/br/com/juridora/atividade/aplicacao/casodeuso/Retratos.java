package br.com.juridora.atividade.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.atividade.DadosAtividade;
import br.com.juridora.atividade.dominio.modelo.Atividade;

/** Apoio dos casos de uso: o retrato da atividade para os eventos. */
final class Retratos {

	private Retratos() {
	}

	static DadosAtividade dados(Atividade atividade) {
		return new DadosAtividade(atividade.getTitulo(), atividade.getDescricao(), atividade.getTipo(),
				atividade.getPrioridade().name(), atividade.getPrazo() == null ? null : atividade.getPrazo().toString(),
				texto(atividade.getClienteId()), texto(atividade.getProcessoId()));
	}

	private static String texto(UUID id) {
		return id == null ? null : id.toString();
	}

}
