package br.com.juridora.portabilidade.adaptador.saida.arquivo;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.portabilidade.aplicacao.EmpacotadorDeDados;
import br.com.juridora.portabilidade.dominio.FormatoDosDados;
import tools.jackson.databind.json.JsonMapper;

/**
 * Um pacote ZIP sendo escrito (HU35). Estrutura:
 * <pre>
 * manifesto.json                  cabeçalho e, para cada arquivo, caminho, tamanho, SHA-256 e linhas
 * clientes/cliente.json           uma tabela por arquivo, na pasta do conjunto (.json ou .csv)
 * documentos/arquivos/&lt;id&gt;-&lt;nome&gt;  o conteúdo de cada documento
 * </pre>
 * Uma tabela ou arquivo por vez, na ordem em que as fontes escrevem. Os nomes das entradas são
 * limpos (sem {@code ..}, barras invertidas nem caracteres que o Windows recusa), para o pacote
 * abrir em qualquer sistema.
 */
final class PacoteZip implements EmpacotadorDeDados.Pacote {

	static final String MANIFESTO = "manifesto.json";

	private final ZipOutputStream zip;

	private final FormatoDosDados formato;

	private final JsonMapper json;

	private final List<Map<String, Object>> arquivos = new ArrayList<>();

	private final Set<String> caminhos = new HashSet<>();

	private boolean tabelaAberta;

	private boolean fechado;

	PacoteZip(OutputStream destino, FormatoDosDados formato, JsonMapper json) {
		this.zip = new ZipOutputStream(destino);
		this.formato = formato;
		this.json = json;
	}

	@Override
	public Tabela tabela(ConjuntoDeDados conjunto, String nome, List<String> colunas) {
		exigirLivre();
		String caminho = entrada(conjunto.pasta() + "/" + limpo(nome) + "." + formato.name().toLowerCase());
		SaidaMedida saida = new SaidaMedida(zip);
		EscritorDeTabela escritor = formato == FormatoDosDados.CSV ? new TabelaEmCsv(saida, colunas)
				: new TabelaEmJson(json, saida, colunas);
		tabelaAberta = true;
		return new Tabela() {

			private long linhas;

			private boolean fechada;

			@Override
			public void linha(List<?> valores) {
				if (valores.size() != colunas.size()) {
					throw new IllegalArgumentException("a linha tem " + valores.size() + " valores e a tabela "
							+ colunas.size() + " colunas");
				}
				escritor.linha(valores);
				linhas++;
			}

			@Override
			public void close() {
				if (fechada) {
					return;
				}
				fechada = true;
				escritor.terminar();
				fecharEntrada();
				tabelaAberta = false;
				registrar(caminho, "TABELA", saida, linhas);
			}

		};
	}

	@Override
	public void arquivo(ConjuntoDeDados conjunto, String caminhoNoConjunto, Supplier<InputStream> conteudo) {
		exigirLivre();
		String caminho = entrada(conjunto.pasta() + "/" + caminhoLimpo(caminhoNoConjunto));
		SaidaMedida saida = new SaidaMedida(zip);
		try (InputStream entrada = conteudo.get()) {
			entrada.transferTo(saida);
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
		fecharEntrada();
		registrar(caminho, "ARQUIVO", saida, null);
	}

	@Override
	public void concluir(Map<String, Object> cabecalho) {
		exigirLivre();
		Map<String, Object> manifesto = new LinkedHashMap<>(cabecalho);
		manifesto.put("arquivos", arquivos);
		entrada(MANIFESTO);
		json.writerWithDefaultPrettyPrinter().writeValue(new SaidaMedida(zip), manifesto);
		fecharEntrada();
		fechar();
	}

	@Override
	public void close() {
		if (!fechado) {
			fechar();
		}
	}

	private String entrada(String caminho) {
		if (!caminhos.add(caminho)) {
			throw new IllegalStateException("entrada repetida no pacote: " + caminho);
		}
		try {
			zip.putNextEntry(new ZipEntry(caminho));
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
		return caminho;
	}

	private void fecharEntrada() {
		try {
			zip.closeEntry();
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
	}

	private void registrar(String caminho, String tipo, SaidaMedida saida, Long linhas) {
		Map<String, Object> arquivo = new LinkedHashMap<>();
		arquivo.put("caminho", caminho);
		arquivo.put("tipo", tipo);
		if (linhas != null) {
			arquivo.put("linhas", linhas);
		}
		arquivo.put("tamanho", saida.tamanho());
		arquivo.put("sha256", saida.sha256());
		arquivos.add(arquivo);
	}

	private void fechar() {
		fechado = true;
		try {
			zip.close();
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
	}

	private void exigirLivre() {
		if (fechado || tabelaAberta) {
			throw new IllegalStateException(fechado ? "pacote já concluído" : "feche a tabela aberta antes");
		}
	}

	/** Um caminho relativo com as partes limpas; nada de subir de pasta. */
	static String caminhoLimpo(String caminho) {
		List<String> partes = new ArrayList<>();
		for (String parte : caminho.replace('\\', '/').split("/")) {
			String limpa = limpo(parte);
			if (!limpa.isEmpty() && !limpa.equals(".") && !limpa.equals("..")) {
				partes.add(limpa);
			}
		}
		if (partes.isEmpty()) {
			throw new IllegalArgumentException("caminho vazio");
		}
		return String.join("/", partes);
	}

	/** Um nome sem caracteres de controle nem {@code \ / : * ? " < > |}. */
	static String limpo(String nome) {
		StringBuilder limpo = new StringBuilder(nome.length());
		nome.codePoints().forEach(c -> limpo.appendCodePoint(
				Character.isISOControl(c) || "\\/:*?\"<>|".indexOf(c) >= 0 ? '_' : c));
		return limpo.toString().strip();
	}

}
