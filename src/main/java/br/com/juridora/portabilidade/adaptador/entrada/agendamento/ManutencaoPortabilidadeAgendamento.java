package br.com.juridora.portabilidade.adaptador.entrada.agendamento;

import br.com.juridora.portabilidade.aplicacao.PortabilidadeServico;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Expira os arquivos de backup e exportação vencidos (7 dias), apagando-os do armazenamento, e dá
 * como falhas as solicitações paradas há mais de 2 horas (HU35), de todos os escritórios, a cada
 * {@code juridora.portabilidade.intervalo-manutencao}.
 */
@Component
class ManutencaoPortabilidadeAgendamento {

	private final PortabilidadeServico portabilidade;

	ManutencaoPortabilidadeAgendamento(PortabilidadeServico portabilidade) {
		this.portabilidade = portabilidade;
	}

	@Scheduled(initialDelayString = "${juridora.portabilidade.intervalo-manutencao}",
			fixedDelayString = "${juridora.portabilidade.intervalo-manutencao}")
	void manter() {
		portabilidade.encerrarVencidasEParadas();
	}

}
