package br.com.juridora.processo.aplicacao;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.processo.AgendaJuridica;
import br.com.juridora.processo.AudienciaResumo;
import br.com.juridora.processo.ContagemDeProcessos;
import br.com.juridora.processo.dominio.modelo.ContagemDePrazos;
import br.com.juridora.processo.ProcessoApi;
import br.com.juridora.processo.ProcessoResumo;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementa a {@link ProcessoApi} (HU18) sobre a porta de persistência dos processos. */
@Service
class ProcessoFachada implements ProcessoApi {

	/** Fuso dos escritórios atendidos no MVP; define o dia das audiências. */
	private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	private final ProcessoRepositorio processos;

	ProcessoFachada(ProcessoRepositorio processos) {
		this.processos = processos;
	}

	@Override
	@Transactional
	public Optional<ProcessoResumo> travarParaVinculo(UUID processoId) {
		return processos.buscarParaVincular(processoId).map(ProcessoFachada::resumo);
	}

	@Override
	@Transactional(readOnly = true)
	public boolean existe(UUID processoId) {
		return processoId != null && processos.buscar(processoId).isPresent();
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<ProcessoResumo> resumo(UUID processoId) {
		return processoId == null ? Optional.empty() : processos.buscar(processoId).map(ProcessoFachada::resumo);
	}

	@Override
	@Transactional(readOnly = true)
	public ContagemDeProcessos contarPorStatus() {
		Map<StatusProcesso, Long> contagem = processos.contarPorStatus();
		return new ContagemDeProcessos(contagem.getOrDefault(StatusProcesso.ATIVO, 0L),
				contagem.getOrDefault(StatusProcesso.SUSPENSO, 0L),
				contagem.getOrDefault(StatusProcesso.DESATIVADO, 0L));
	}

	@Override
	@Transactional(readOnly = true)
	public AgendaJuridica agenda(LocalDate hoje, LocalDate ate, int limite) {
		ContagemDePrazos prazos = processos.contarPrazosPendentes(hoje, ate);
		Instant de = hoje.atStartOfDay(FUSO).toInstant();
		Instant fim = ate.plusDays(1).atStartOfDay(FUSO).toInstant();
		List<AudienciaResumo> proximas = processos.audienciasAgendadas(de, fim, limite).stream()
				.map(audiencia -> new AudienciaResumo(audiencia.getId(), audiencia.getProcessoId(),
						audiencia.getProcesso().getNumeroCnj().formatado(), audiencia.getTipo().name(),
						audiencia.getDataHora(), audiencia.getLocal()))
				.toList();
		return new AgendaJuridica(prazos.vencidos(), prazos.proximos(), processos.contarAudienciasAgendadas(de, fim),
				proximas);
	}

	private static ProcessoResumo resumo(Processo processo) {
		return new ProcessoResumo(processo.getId(), processo.getNumeroCnj().formatado(), processo.getStatus().name(),
				processo.getClienteIds());
	}

}
