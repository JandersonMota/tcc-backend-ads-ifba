package br.com.juridora.notificacao.adaptador.entrada.agendamento;

import java.time.Duration;

import br.com.juridora.notificacao.aplicacao.CentralDeNotificacoesServico;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Apaga periodicamente as notificações lidas há mais tempo que a retenção (HU34;
 * {@code juridora.notificacoes.retencao-das-lidas}, 90 dias por padrão, no mínimo 30), de todos os
 * escritórios.
 */
@Component
class LimpezaNotificacoesAgendamento {

	private final CentralDeNotificacoesServico central;

	private final int dias;

	LimpezaNotificacoesAgendamento(CentralDeNotificacoesServico central,
			@Value("${juridora.notificacoes.retencao-das-lidas}") Duration retencao) {
		this.central = central;
		this.dias = (int) retencao.toDays();
	}

	@Scheduled(initialDelayString = "${juridora.notificacoes.intervalo-limpeza}",
			fixedDelayString = "${juridora.notificacoes.intervalo-limpeza}")
	void limpar() {
		central.removerLidasAntigas(dias);
	}

}
