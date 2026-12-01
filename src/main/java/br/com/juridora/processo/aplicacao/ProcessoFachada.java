package br.com.juridora.processo.aplicacao;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.processo.ContagemDeProcessos;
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
	public ContagemDeProcessos contarPorStatus() {
		Map<StatusProcesso, Long> contagem = processos.contarPorStatus();
		return new ContagemDeProcessos(contagem.getOrDefault(StatusProcesso.ATIVO, 0L),
				contagem.getOrDefault(StatusProcesso.SUSPENSO, 0L),
				contagem.getOrDefault(StatusProcesso.DESATIVADO, 0L));
	}

	private static ProcessoResumo resumo(Processo processo) {
		return new ProcessoResumo(processo.getId(), processo.getNumeroCnj().formatado(), processo.getStatus().name(),
				processo.getClienteIds());
	}

}
