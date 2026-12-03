package br.com.juridora.portabilidade.aplicacao;

import java.io.InputStream;

/**
 * O pacote de uma solicitação concluída, para baixar (HU35); quem recebe fecha o conteúdo.
 *
 * @param nome o nome sugerido para o arquivo ({@code juridora-backup-2026-12-03.zip})
 */
public record ArquivoDaSolicitacao(DadosDaSolicitacao dados, String nome, InputStream conteudo) {
}
