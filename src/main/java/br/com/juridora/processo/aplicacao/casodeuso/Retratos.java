package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import br.com.juridora.processo.DadosAudiencia;
import br.com.juridora.processo.DadosCadastraisProcesso;
import br.com.juridora.processo.DadosPrazo;
import br.com.juridora.processo.dominio.modelo.Audiencia;
import br.com.juridora.processo.dominio.modelo.Prazo;
import br.com.juridora.processo.DadosMovimentacao;
import br.com.juridora.processo.DadosParte;
import br.com.juridora.processo.dominio.modelo.Movimentacao;
import br.com.juridora.processo.dominio.modelo.Parte;
import br.com.juridora.processo.dominio.modelo.Processo;

/**
 * Apoio dos casos de uso: o retrato do processo, das partes e das movimentações para os eventos e
 * a data de hoje.
 */
final class Retratos {

	/** Fuso dos escritórios atendidos no MVP; define o "hoje" das datas do processo. */
	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	private Retratos() {
	}

	static DadosCadastraisProcesso dadosCadastrais(Processo processo) {
		return new DadosCadastraisProcesso(processo.getNumeroCnj().formatado(), processo.getTribunal(),
				processo.getComarca(), processo.getVara(), processo.getClasse(), processo.getAssunto(),
				processo.getValorCausa() == null ? null : processo.getValorCausa().toPlainString(),
				processo.getDataDistribuicao() == null ? null : processo.getDataDistribuicao().toString());
	}

	static DadosParte dadosParte(Parte parte) {
		return new DadosParte(parte.getNome(), parte.getTipoPessoa().name(), parte.getDocumento(),
				parte.getPolo().name());
	}

	static DadosMovimentacao dadosMovimentacao(Movimentacao movimentacao) {
		return new DadosMovimentacao(movimentacao.getData().toString(), movimentacao.getDescricao(),
				movimentacao.getOrigem().name());
	}

	static DadosPrazo dadosPrazo(Prazo prazo) {
		return new DadosPrazo(prazo.getDescricao(), prazo.getResponsavelId().toString(),
				prazo.getDataInicio() == null ? null : prazo.getDataInicio().toString(), prazo.getDataFim().toString(),
				prazo.getPrioridade().name(), prazo.getStatus().name());
	}

	static DadosAudiencia dadosAudiencia(Audiencia audiencia) {
		return new DadosAudiencia(audiencia.getTipo().name(), audiencia.getDataHora().toString(),
				audiencia.getLocal(), audiencia.getResponsavelId().toString(), audiencia.getObservacoes(),
				audiencia.getStatus().name());
	}

	static LocalDate hoje(Clock relogio) {
		return LocalDate.now(relogio.withZone(FUSO));
	}

}
