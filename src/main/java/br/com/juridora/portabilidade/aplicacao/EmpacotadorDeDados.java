package br.com.juridora.portabilidade.aplicacao;

import java.io.OutputStream;
import java.util.Map;

import br.com.juridora.compartilhado.exportacao.SaidaDaExportacao;
import br.com.juridora.portabilidade.dominio.FormatoDosDados;

/** Porta de saída que monta o pacote ZIP do backup ou da exportação (HU35). */
public interface EmpacotadorDeDados {

	/**
	 * Abre um pacote que escreve no destino; as tabelas saem no formato pedido.
	 *
	 * @param destino fechado pelo pacote ao concluir
	 */
	Pacote abrir(OutputStream destino, FormatoDosDados formato);

	/** Um pacote aberto: as fontes escrevem nele, e quem abriu o conclui. */
	interface Pacote extends SaidaDaExportacao, AutoCloseable {

		/**
		 * Escreve o manifesto (o cabeçalho e, para cada arquivo, o caminho, o tamanho, o SHA-256 e,
		 * nas tabelas, as linhas) e fecha o ZIP.
		 */
		void concluir(Map<String, Object> cabecalho);

		/** Fecha sem concluir, se ainda aberto (falha no meio). */
		@Override
		void close();

	}

}
