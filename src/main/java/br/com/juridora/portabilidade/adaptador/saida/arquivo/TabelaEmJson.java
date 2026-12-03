package br.com.juridora.portabilidade.adaptador.saida.arquivo;

import java.io.OutputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import br.com.juridora.compartilhado.exportacao.ValorJson;
import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tabela em JSON: um array de objetos, um por linha, com o nome das colunas. Datas em ISO 8601
 * ({@code 2026-08-20}), momentos em UTC ({@code 2026-12-03T15:20:00Z}), valores em reais como
 * números com duas casas e colunas {@code jsonb} como JSON.
 */
final class TabelaEmJson implements EscritorDeTabela {

	private final JsonGenerator gerador;

	private final List<String> colunas;

	TabelaEmJson(JsonMapper json, OutputStream destino, List<String> colunas) {
		this.gerador = json.createGenerator(destino);
		this.colunas = List.copyOf(colunas);
		gerador.writeStartArray();
	}

	@Override
	public void linha(List<?> valores) {
		gerador.writeStartObject();
		for (int i = 0; i < colunas.size(); i++) {
			gerador.writeName(colunas.get(i));
			valor(valores.get(i));
		}
		gerador.writeEndObject();
	}

	@Override
	public void terminar() {
		gerador.writeEndArray();
		gerador.close();
	}

	private void valor(Object valor) {
		switch (valor) {
			case null -> gerador.writeNull();
			case String texto -> gerador.writeString(texto);
			case Boolean logico -> gerador.writeBoolean(logico);
			case BigDecimal decimal -> gerador.writeNumber(decimal);
			case Integer inteiro -> gerador.writeNumber(inteiro);
			case Long longo -> gerador.writeNumber(longo);
			case Number numero -> gerador.writeNumber(numero.toString());
			case UUID id -> gerador.writeString(id.toString());
			case LocalDate data -> gerador.writeString(data.toString());
			case Instant momento -> gerador.writeString(momento.toString());
			case ValorJson bruto -> gerador.writeRawValue(bruto.json());
			case List<?> lista -> {
				gerador.writeStartArray();
				lista.forEach(this::valor);
				gerador.writeEndArray();
			}
			default -> gerador.writeString(valor.toString());
		}
	}

}
