package br.com.juridora.portabilidade.adaptador.saida.arquivo;

import java.io.OutputStream;

import br.com.juridora.portabilidade.aplicacao.EmpacotadorDeDados;
import br.com.juridora.portabilidade.dominio.FormatoDosDados;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Monta o pacote do backup ou da exportação como ZIP (HU35, ADR-006: JSON/CSV em ZIP). */
@Component
class EmpacotadorZip implements EmpacotadorDeDados {

	private final JsonMapper json;

	EmpacotadorZip(JsonMapper json) {
		this.json = json;
	}

	@Override
	public Pacote abrir(OutputStream destino, FormatoDosDados formato) {
		return new PacoteZip(destino, formato, json);
	}

}
