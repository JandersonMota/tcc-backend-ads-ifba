package br.com.juridora.processo.aplicacao.consulta;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.modelo.StatusAudiencia;
import br.com.juridora.processo.dominio.modelo.StatusPrazo;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Prazos e audiências de um processo (HU27), em qualquer status do processo; processo de outro
 * escritório responde 404 (RN02).
 */
@Service
public class ConsultarCompromissosCasoDeUso {

	/** Fuso dos escritórios atendidos no MVP; define o "hoje" do prazo vencido. */
	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	private final ProcessoRepositorio processos;

	private final Clock relogio;

	ConsultarCompromissosCasoDeUso(ProcessoRepositorio processos, Clock relogio) {
		this.processos = processos;
		this.relogio = relogio;
	}

	/**
	 * Prazos da data final mais próxima para a mais distante.
	 *
	 * @param status só os desses status; vazio ou {@code null}, todos
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 */
	@Transactional(readOnly = true)
	public List<DadosDoPrazo> prazos(UUID processoId, Set<StatusPrazo> status) {
		LocalDate hoje = hoje();
		return encontrar(processoId).getPrazos().stream()
				.filter(prazo -> status == null || status.isEmpty() || status.contains(prazo.getStatus()))
				.map(prazo -> DadosDoPrazo.de(prazo, hoje)).toList();
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.PrazoNaoEncontradoException se o prazo não for do processo
	 */
	@Transactional(readOnly = true)
	public DadosDoPrazo prazo(UUID processoId, UUID prazoId) {
		return DadosDoPrazo.de(encontrar(processoId).prazo(prazoId), hoje());
	}

	/**
	 * Audiências em ordem de data e hora.
	 *
	 * @param status só as desses status; vazio ou {@code null}, todas
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 */
	@Transactional(readOnly = true)
	public List<DadosDaAudiencia> audiencias(UUID processoId, Set<StatusAudiencia> status) {
		return encontrar(processoId).getAudiencias().stream()
				.filter(audiencia -> status == null || status.isEmpty() || status.contains(audiencia.getStatus()))
				.map(DadosDaAudiencia::de).toList();
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws br.com.juridora.processo.dominio.modelo.AudienciaNaoEncontradaException se a audiência não for do processo
	 */
	@Transactional(readOnly = true)
	public DadosDaAudiencia audiencia(UUID processoId, UUID audienciaId) {
		return DadosDaAudiencia.de(encontrar(processoId).audiencia(audienciaId));
	}

	private Processo encontrar(UUID processoId) {
		return processos.buscar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
	}

	private LocalDate hoje() {
		return LocalDate.now(relogio.withZone(FUSO));
	}

}
