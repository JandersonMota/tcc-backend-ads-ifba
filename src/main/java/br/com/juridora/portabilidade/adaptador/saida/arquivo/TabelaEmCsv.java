package br.com.juridora.portabilidade.adaptador.saida.arquivo;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

import br.com.juridora.compartilhado.exportacao.ValorJson;

/**
 * Tabela em CSV para planilha em português, como os relatórios (HU32): UTF-8 com BOM (o Excel
 * reconhece os acentos), ponto e vírgula, vírgula decimal, datas {@code dd/MM/aaaa}, momentos no
 * fuso do escritório, {@code sim}/{@code não}, listas separadas por vírgula e fim de linha CRLF
 * (RFC 4180). Texto que começa com {@code = + - @}, tabulação ou retorno ganha um apóstrofo, para a
 * planilha não o executar como fórmula (OWASP CSV Injection).
 */
final class TabelaEmCsv implements EscritorDeTabela {

	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private static final DateTimeFormatter MOMENTO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss");

	/** Marca de ordem de bytes (U+FEFF): o Excel lê o arquivo como UTF-8. */
	private static final String BOM = String.valueOf((char) 0xFEFF);

	private static final String FIM_DE_LINHA = "\r\n";

	private final Writer escritor;

	TabelaEmCsv(OutputStream destino, List<String> colunas) {
		this.escritor = new BufferedWriter(new OutputStreamWriter(destino, StandardCharsets.UTF_8));
		escrever(BOM + colunas.stream().map(TabelaEmCsv::campo).collect(Collectors.joining(";")) + FIM_DE_LINHA);
	}

	@Override
	public void linha(List<?> valores) {
		escrever(valores.stream().map(TabelaEmCsv::texto).map(TabelaEmCsv::campo).collect(Collectors.joining(";"))
				+ FIM_DE_LINHA);
	}

	@Override
	public void terminar() {
		try {
			escritor.flush();
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
	}

	/** O valor como texto para a planilha. */
	static String texto(Object valor) {
		return switch (valor) {
			case null -> "";
			case String texto -> contraFormula(texto);
			case Boolean logico -> logico ? "sim" : "não";
			case BigDecimal decimal -> decimal.toPlainString().replace('.', ',');
			case Double real -> BigDecimal.valueOf(real).toPlainString().replace('.', ',');
			case Float real -> BigDecimal.valueOf(real).toPlainString().replace('.', ',');
			case LocalDate data -> data.format(DATA);
			case Instant momento -> momento.atZone(FUSO).format(MOMENTO);
			case ValorJson bruto -> bruto.json();
			case List<?> lista -> lista.stream().map(TabelaEmCsv::texto).collect(Collectors.joining(", "));
			default -> valor.toString();
		};
	}

	private static String contraFormula(String texto) {
		if (!texto.isEmpty() && "=+-@\t\r".indexOf(texto.charAt(0)) >= 0) {
			return "'" + texto;
		}
		return texto;
	}

	/** Entre aspas quando tem separador, aspas ou quebra de linha; aspas internas dobradas. */
	private static String campo(String texto) {
		if (texto.indexOf(';') < 0 && texto.indexOf('"') < 0 && texto.indexOf('\n') < 0 && texto.indexOf('\r') < 0) {
			return texto;
		}
		return "\"" + texto.replace("\"", "\"\"") + "\"";
	}

	private void escrever(String texto) {
		try {
			escritor.write(texto);
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
	}

}
