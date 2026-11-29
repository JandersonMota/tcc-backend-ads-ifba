package br.com.juridora.processo.aplicacao.consulta;

import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.MovimentacaoNaoEncontradaException;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.MovimentacaoRepositorio;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Linha do tempo do processo (HU16, RF15), em qualquer status: da movimentação mais recente para a
 * mais antiga. Processo de outro escritório responde 404 (RN02).
 */
@Service
public class ConsultarMovimentacoesCasoDeUso {

	private final ProcessoRepositorio processos;

	private final MovimentacaoRepositorio movimentacoes;

	ConsultarMovimentacoesCasoDeUso(ProcessoRepositorio processos, MovimentacaoRepositorio movimentacoes) {
		this.processos = processos;
		this.movimentacoes = movimentacoes;
	}

	/** @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public Page<DadosDaMovimentacao> listar(UUID processoId, Pageable pagina) {
		exigirProcesso(processoId);
		return movimentacoes.listar(processoId, pagina).map(DadosDaMovimentacao::de);
	}

	/**
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws MovimentacaoNaoEncontradaException se a movimentação não for do processo
	 */
	@Transactional(readOnly = true)
	public DadosDaMovimentacao buscar(UUID processoId, UUID movimentacaoId) {
		exigirProcesso(processoId);
		return movimentacoes.buscar(processoId, movimentacaoId).map(DadosDaMovimentacao::de)
				.orElseThrow(MovimentacaoNaoEncontradaException::new);
	}

	private void exigirProcesso(UUID processoId) {
		if (processos.buscar(processoId).isEmpty()) {
			throw new ProcessoNaoEncontradoException();
		}
	}

}
