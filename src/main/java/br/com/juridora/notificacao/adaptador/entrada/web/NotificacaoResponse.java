package br.com.juridora.notificacao.adaptador.entrada.web;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.notificacao.aplicacao.DadosDaNotificacao;
import org.jspecify.annotations.Nullable;

/**
 * Uma notificação da central (HU34). A mensagem é texto puro (pode conter o que os usuários
 * digitaram): exiba como texto, não como HTML.
 *
 * @param entidade   {@code ATIVIDADE} ou {@code PROCESSO}, para onde a notificação leva
 * @param entidadeId a atividade ou o processo
 * @param itemId     o prazo, a audiência ou o comentário, quando houver
 * @param autorId    quem fez a ação
 * @param lidaEm     {@code null} enquanto não lida
 */
record NotificacaoResponse(UUID id, String tipo, String mensagem, String entidade, UUID entidadeId,
		@Nullable UUID itemId, @Nullable UUID autorId, Instant ocorridaEm, boolean lida, @Nullable Instant lidaEm) {

	static NotificacaoResponse de(DadosDaNotificacao dados) {
		return new NotificacaoResponse(dados.id(), dados.tipo().name(), dados.mensagem(), dados.entidade().name(),
				dados.entidadeId(), dados.itemId(), dados.autorId(), dados.ocorridaEm(), dados.lidaEm() != null,
				dados.lidaEm());
	}

}
