package br.com.juridora.compartilhado.infraestrutura.exportacao;

import java.sql.Array;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

import javax.sql.DataSource;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.exportacao.ValorJson;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Lê uma tabela do escritório da transação, linha a linha (cursor do PostgreSQL, sem carregar tudo
 * na memória), e a escreve na {@link SaidaDaExportacao} (HU35). Filtra pelo {@code tenant_id} da
 * transação, e o RLS confere de novo; a coluna {@code tenant_id} não sai (o pacote é de um
 * escritório só). Deve rodar dentro de uma transação, para o cursor e o tenant valerem.
 * <p>
 * Tabela, ordem e colunas vêm do código de cada módulo, nunca da requisição; mesmo assim são
 * conferidas como identificadores antes de entrar no SQL.
 */
@Component
public class LeitorDeTabelas {

	private static final Pattern IDENTIFICADOR = Pattern.compile("[a-z_][a-z0-9_]*");

	private static final Pattern ORDEM = Pattern.compile("[a-z_][a-z0-9_]*( desc)?(, [a-z_][a-z0-9_]*( desc)?)*");

	private static final String TENANT_DA_TRANSACAO = "nullif(current_setting('app.tenant_id', true), '')::uuid";

	/** Linhas trazidas do banco por vez. */
	private static final int LOTE = 500;

	private final JdbcTemplate jdbc;

	public LeitorDeTabelas(DataSource dataSource) {
		this.jdbc = new JdbcTemplate(dataSource);
		this.jdbc.setFetchSize(LOTE);
	}

	/**
	 * Escreve as linhas da tabela que são do escritório da transação.
	 *
	 * @param ordem     colunas da ordem (ex.: {@code created_at, id})
	 * @param excluidas colunas que não saem (ex.: {@code senha_hash})
	 */
	public void exportar(SaidaDaExportacao saida, ConjuntoDeDados conjunto, String tabela, String ordem,
			String... excluidas) {
		ler(saida, conjunto, tabela, "tenant_id = " + TENANT_DA_TRANSACAO, ordem, excluidas);
	}

	/** A linha do próprio escritório (a tabela {@code escritorio} é o tenant e não tem {@code tenant_id}). */
	public void exportarEscritorio(SaidaDaExportacao saida, ConjuntoDeDados conjunto) {
		ler(saida, conjunto, "escritorio", "id = " + TENANT_DA_TRANSACAO, "id");
	}

	private void ler(SaidaDaExportacao saida, ConjuntoDeDados conjunto, String tabela, String filtro,
			String ordem, String... excluidas) {
		exigir(IDENTIFICADOR, tabela);
		exigir(ORDEM, ordem);
		Arrays.stream(excluidas).forEach(coluna -> exigir(IDENTIFICADOR, coluna));
		Set<String> fora = new HashSet<>(Arrays.asList(excluidas));
		fora.add("tenant_id");
		jdbc.query("select * from " + tabela + " where " + filtro + " order by " + ordem, (ResultSet linhas) -> {
			ResultSetMetaData meta = linhas.getMetaData();
			List<Integer> indices = new ArrayList<>();
			List<String> colunas = new ArrayList<>();
			for (int i = 1; i <= meta.getColumnCount(); i++) {
				if (!fora.contains(meta.getColumnName(i))) {
					indices.add(i);
					colunas.add(meta.getColumnName(i));
				}
			}
			try (SaidaDaExportacao.Tabela destino = saida.tabela(conjunto, tabela, colunas)) {
				while (linhas.next()) {
					List<Object> valores = new ArrayList<>(indices.size());
					for (int indice : indices) {
						valores.add(valor(linhas, indice, meta.getColumnTypeName(indice)));
					}
					destino.linha(valores);
				}
			}
			return null;
		});
	}

	/** O valor da coluna num dos tipos que a {@link SaidaDaExportacao} aceita. */
	private static Object valor(ResultSet linhas, int indice, String tipo) throws SQLException {
		if (tipo.startsWith("_")) {
			Array array = linhas.getArray(indice);
			if (array == null) {
				return null;
			}
			try {
				return Arrays.stream((Object[]) array.getArray()).map(LeitorDeTabelas::simples).toList();
			}
			finally {
				array.free();
			}
		}
		return switch (tipo) {
			case "timestamptz", "timestamp" -> {
				OffsetDateTime momento = linhas.getObject(indice, OffsetDateTime.class);
				yield momento == null ? null : momento.toInstant();
			}
			case "date" -> linhas.getObject(indice, LocalDate.class);
			case "uuid" -> linhas.getObject(indice, UUID.class);
			case "numeric" -> linhas.getBigDecimal(indice);
			case "json", "jsonb" -> {
				String json = linhas.getString(indice);
				yield json == null ? null : new ValorJson(json);
			}
			case "bool", "int2", "int4", "int8", "float4", "float8" -> linhas.getObject(indice);
			default -> linhas.getString(indice);
		};
	}

	private static Object simples(Object valor) {
		return valor == null || valor instanceof String || valor instanceof UUID || valor instanceof Number
				|| valor instanceof Boolean ? valor : valor.toString();
	}

	private static void exigir(Pattern formato, String texto) {
		if (texto == null || !formato.matcher(texto).matches()) {
			throw new IllegalArgumentException("identificador inválido: " + texto);
		}
	}

}
