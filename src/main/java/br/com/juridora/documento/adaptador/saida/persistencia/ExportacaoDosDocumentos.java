package br.com.juridora.documento.adaptador.saida.persistencia;

import java.util.UUID;

import br.com.juridora.compartilhado.armazenamento.ArmazenamentoDeArquivos;
import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.FonteDeExportacao;
import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.compartilhado.infraestrutura.exportacao.LeitorDeTabelas;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * Os documentos no backup e na exportação (HU35): os metadados (sem a chave interna do
 * armazenamento) e o conteúdo de cada um, em {@code arquivos/<id>-<nome>}, copiado do armazenamento
 * (disco ou S3) para o pacote.
 */
@Component
class ExportacaoDosDocumentos implements FonteDeExportacao {

	private final LeitorDeTabelas leitor;

	private final JdbcClient jdbc;

	private final ArmazenamentoDeArquivos armazenamento;

	ExportacaoDosDocumentos(LeitorDeTabelas leitor, JdbcClient jdbc, ArmazenamentoDeArquivos armazenamento) {
		this.leitor = leitor;
		this.jdbc = jdbc;
		this.armazenamento = armazenamento;
	}

	@Override
	public ConjuntoDeDados conjunto() {
		return ConjuntoDeDados.DOCUMENTOS;
	}

	@Override
	public void exportar(SaidaDaExportacao saida) {
		leitor.exportar(saida, conjunto(), "documento", "created_at, id", "chave_armazenamento");
		// Só três colunas por documento: cabe na memória mesmo com milhares de documentos.
		jdbc.sql("select id, nome_arquivo, chave_armazenamento from documento order by created_at, id")
				.query((linha, numero) -> new Arquivo(linha.getObject("id", UUID.class), linha.getString("nome_arquivo"),
						linha.getString("chave_armazenamento")))
				.list()
				.forEach(arquivo -> saida.arquivo(conjunto(), "arquivos/" + arquivo.id() + "-" + arquivo.nome(),
						() -> armazenamento.abrir(arquivo.chave())));
	}

	private record Arquivo(UUID id, String nome, String chave) {
	}

}
