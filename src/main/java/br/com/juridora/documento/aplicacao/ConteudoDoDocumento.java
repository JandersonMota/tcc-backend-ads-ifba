package br.com.juridora.documento.aplicacao;

import java.io.InputStream;

/** Metadados e o conteúdo aberto para o download (HU33); quem recebe fecha o fluxo. */
public record ConteudoDoDocumento(DadosDoDocumento dados, InputStream conteudo) {
}
