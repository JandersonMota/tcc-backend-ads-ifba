package br.com.juridora.processo.aplicacao.consulta;

import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.FiltroProcessos;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lista e detalha os processos do escritório (HU14); processo de outro escritório responde 404 (RN02). */
@Service
public class ConsultarProcessosCasoDeUso {

	private final ProcessoRepositorio processos;

	ConsultarProcessosCasoDeUso(ProcessoRepositorio processos) {
		this.processos = processos;
	}

	@Transactional(readOnly = true)
	public Page<DadosProcesso> listar(FiltroProcessos filtro, Pageable pagina) {
		return processos.listar(filtro, pagina).map(DadosProcesso::de);
	}

	/** @throws ProcessoNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosProcesso buscar(UUID id) {
		return processos.buscar(id).map(DadosProcesso::de).orElseThrow(ProcessoNaoEncontradoException::new);
	}

}
