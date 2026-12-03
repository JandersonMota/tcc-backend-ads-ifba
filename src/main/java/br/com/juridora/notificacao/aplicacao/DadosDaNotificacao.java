package br.com.juridora.notificacao.aplicacao;

import java.time.Instant;
import java.util.UUID;

import br.com.juridora.notificacao.dominio.EntidadeNotificada;
import br.com.juridora.notificacao.dominio.Notificacao;
import br.com.juridora.notificacao.dominio.TipoNotificacao;

/** Uma notificação como sai da aplicação (HU34). */
public record DadosDaNotificacao(UUID id, TipoNotificacao tipo, String mensagem, EntidadeNotificada entidade,
		UUID entidadeId, UUID itemId, UUID autorId, Instant ocorridaEm, Instant lidaEm) {

	static DadosDaNotificacao de(Notificacao notificacao) {
		return new DadosDaNotificacao(notificacao.getId(), notificacao.getTipo(), notificacao.getMensagem(),
				notificacao.getEntidade(), notificacao.getEntidadeId(), notificacao.getItemId(),
				notificacao.getCreatedBy(), notificacao.getOcorridaEm(), notificacao.getLidaEm());
	}

}
