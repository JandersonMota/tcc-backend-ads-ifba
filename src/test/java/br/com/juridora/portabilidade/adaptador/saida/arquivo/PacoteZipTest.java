package br.com.juridora.portabilidade.adaptador.saida.arquivo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.exportacao.ValorJson;
import br.com.juridora.portabilidade.dominio.FormatoDosDados;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class PacoteZipTest {

	private static final UUID ID = UUID.fromString("0192c3a0-0000-7000-8000-000000000001");

	private static final List<String> COLUNAS = List.of("id", "nome", "valor", "ativo", "vencimento", "criado_em",
			"telefones", "dados");

	private static final List<Object> LINHA = Arrays.asList(ID, "=SOMA(A1)", new BigDecimal("1234.50"), true,
			LocalDate.of(2026, 8, 20), Instant.parse("2026-12-03T15:20:00Z"), List.of("71999990000", "7133330000"),
			new ValorJson("{\"a\": 1}"));

	private final JsonMapper json = JsonMapper.builder().build();

	@Test
	void tabelaEmJsonComTiposPreservadosEManifestoComSha256() throws IOException {
		Map<String, byte[]> arquivos = gerar(FormatoDosDados.JSON);

		String tabela = new String(arquivos.get("clientes/cliente.json"), StandardCharsets.UTF_8);
		assertThat(JsonPath.<String>read(tabela, "$[0].id")).isEqualTo(ID.toString());
		assertThat(JsonPath.<String>read(tabela, "$[0].nome")).isEqualTo("=SOMA(A1)");
		assertThat(JsonPath.<Double>read(tabela, "$[0].valor")).isEqualTo(1234.5);
		assertThat(tabela).contains("1234.50");
		assertThat(JsonPath.<Boolean>read(tabela, "$[0].ativo")).isTrue();
		assertThat(JsonPath.<String>read(tabela, "$[0].vencimento")).isEqualTo("2026-08-20");
		assertThat(JsonPath.<String>read(tabela, "$[0].criado_em")).isEqualTo("2026-12-03T15:20:00Z");
		assertThat(JsonPath.<List<String>>read(tabela, "$[0].telefones")).containsExactly("71999990000", "7133330000");
		assertThat(JsonPath.<Integer>read(tabela, "$[0].dados.a")).isEqualTo(1);
		assertThat(JsonPath.<Object>read(tabela, "$[1].nome")).isNull();

		String manifesto = new String(arquivos.get("manifesto.json"), StandardCharsets.UTF_8);
		assertThat(JsonPath.<String>read(manifesto, "$.tipo")).isEqualTo("TESTE");
		assertThat(JsonPath.<List<String>>read(manifesto, "$.arquivos[*].caminho"))
				.containsExactly("clientes/cliente.json", "documentos/arquivos/a/b/a/b..c_d.pdf");
		assertThat(JsonPath.<Integer>read(manifesto, "$.arquivos[0].linhas")).isEqualTo(2);
		assertThat(JsonPath.<String>read(manifesto, "$.arquivos[1].tipo")).isEqualTo("ARQUIVO");
		assertThat(JsonPath.<Integer>read(manifesto, "$.arquivos[1].tamanho")).isEqualTo(3);
		assertThat(JsonPath.<String>read(manifesto, "$.arquivos[1].sha256"))
				.isEqualTo("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad");
	}

	@Test
	void tabelaEmCsvParaPlanilhaEmPortugues() throws IOException {
		Map<String, byte[]> arquivos = gerar(FormatoDosDados.CSV);

		String tabela = new String(arquivos.get("clientes/cliente.csv"), StandardCharsets.UTF_8);
		assertThat(tabela).isEqualTo("﻿id;nome;valor;ativo;vencimento;criado_em;telefones;dados\r\n"
				+ ID + ";'=SOMA(A1);1234,50;sim;20/08/2026;03/12/2026 12:20:00;71999990000, 7133330000;\"{\"\"a\"\": 1}\"\r\n"
				+ ";;;;;;;\r\n");
	}

	@Test
	void csvPoeEntreAspasOQueTemSeparadorAspasOuQuebra() {
		assertThat(TabelaEmCsv.texto("-1+1")).isEqualTo("'-1+1");
		assertThat(TabelaEmCsv.texto("@nome")).isEqualTo("'@nome");
		assertThat(TabelaEmCsv.texto("normal")).isEqualTo("normal");
		assertThat(TabelaEmCsv.texto(false)).isEqualTo("não");
		assertThat(TabelaEmCsv.texto(null)).isEmpty();
	}

	@Test
	void caminhoNaoSobeDePastaNemLevaCaracteresProibidos() {
		assertThat(PacoteZip.caminhoLimpo("../../etc/passwd")).isEqualTo("etc/passwd");
		assertThat(PacoteZip.caminhoLimpo("arquivos\\..\\x:y?.pdf")).isEqualTo("arquivos/x_y_.pdf");
		assertThatThrownBy(() -> PacoteZip.caminhoLimpo("../..")).isInstanceOf(IllegalArgumentException.class);
	}

	@Test
	void naoAbreOutraEntradaComTabelaAbertaNemRepeteCaminho() {
		PacoteZip pacote = new PacoteZip(new ByteArrayOutputStream(), FormatoDosDados.JSON, json);
		SaidaDaExportacao.Tabela tabela = pacote.tabela(ConjuntoDeDados.CLIENTES, "cliente", List.of("id"));
		assertThatThrownBy(() -> pacote.tabela(ConjuntoDeDados.CLIENTES, "outra", List.of("id")))
				.isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> tabela.linha(List.of(1, 2))).isInstanceOf(IllegalArgumentException.class);
		tabela.close();
		assertThatThrownBy(() -> pacote.tabela(ConjuntoDeDados.CLIENTES, "cliente", List.of("id")))
				.isInstanceOf(IllegalStateException.class);
		pacote.close();
	}

	private Map<String, byte[]> gerar(FormatoDosDados formato) throws IOException {
		ByteArrayOutputStream destino = new ByteArrayOutputStream();
		try (PacoteZip pacote = new PacoteZip(destino, formato, json)) {
			try (SaidaDaExportacao.Tabela tabela = pacote.tabela(ConjuntoDeDados.CLIENTES, "cliente", COLUNAS)) {
				tabela.linha(LINHA);
				tabela.linha(Arrays.asList(new Object[COLUNAS.size()]));
			}
			pacote.arquivo(ConjuntoDeDados.DOCUMENTOS, "arquivos/a/b/../../a\\b..c:d.pdf",
					() -> new ByteArrayInputStream("abc".getBytes(StandardCharsets.US_ASCII)));
			pacote.concluir(Map.of("tipo", "TESTE"));
		}
		Map<String, byte[]> arquivos = new LinkedHashMap<>();
		try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(destino.toByteArray()))) {
			for (ZipEntry entrada = zip.getNextEntry(); entrada != null; entrada = zip.getNextEntry()) {
				arquivos.put(entrada.getName(), zip.readAllBytes());
			}
		}
		return arquivos;
	}

}
