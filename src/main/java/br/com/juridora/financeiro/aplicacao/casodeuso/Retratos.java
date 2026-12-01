package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.financeiro.DadosHonorario;
import br.com.juridora.financeiro.dominio.modelo.Honorario;

/** Apoio dos casos de uso: o retrato do honorário para os eventos. */
final class Retratos {

	private Retratos() {
	}

	static DadosHonorario dados(Honorario honorario) {
		return new DadosHonorario(texto(honorario.getClienteId()), texto(honorario.getProcessoId()),
				honorario.getTipo().name(), honorario.getValor().toString(), honorario.getDescricao());
	}

	private static String texto(UUID id) {
		return id == null ? null : id.toString();
	}

}
