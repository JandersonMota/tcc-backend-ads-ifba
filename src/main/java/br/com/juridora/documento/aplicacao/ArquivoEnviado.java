package br.com.juridora.documento.aplicacao;

import java.io.IOException;
import java.io.InputStream;

/** Arquivo como chegou na requisição, antes de qualquer conferência (HU33). */
public interface ArquivoEnviado {

	/** O nome informado pelo navegador; pode trazer caminho ou vir nulo. */
	String nome();

	/** Tamanho em bytes. */
	long tamanho();

	/** Abre o conteúdo do começo; cada chamada devolve um fluxo novo. */
	InputStream abrir() throws IOException;

}
