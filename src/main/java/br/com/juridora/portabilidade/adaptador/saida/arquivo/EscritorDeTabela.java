package br.com.juridora.portabilidade.adaptador.saida.arquivo;

import java.util.List;

/** Escreve uma tabela num formato (JSON ou CSV), linha a linha. */
interface EscritorDeTabela {

	void linha(List<?> valores);

	/** Termina a tabela (fecha o array do JSON, descarrega o CSV). */
	void terminar();

}
