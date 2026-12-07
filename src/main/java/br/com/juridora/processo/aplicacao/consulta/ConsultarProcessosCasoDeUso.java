package br.com.juridora.processo.aplicacao.consulta;

import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.processo.dominio.modelo.FiltroProcessos;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista e detalha os processos do escritório (HU14), com os clientes vinculados; processo de
 * outro escritório responde 404 (RN02). A busca também acha o processo pelo nome de um cliente
 * vinculado: o módulo cliente resolve o nome em IDs ({@link ClienteApi#idsPorNome}).
 */
@Service
public class ConsultarProcessosCasoDeUso {

	private final ProcessoRepositorio processos;

	private final ClienteApi clienteApi;

	private final MontagemDosProcessos montagem;

	ConsultarProcessosCasoDeUso(ProcessoRepositorio processos, ClienteApi clienteApi, MontagemDosProcessos montagem) {
		this.processos = processos;
		this.clienteApi = clienteApi;
		this.montagem = montagem;
	}

	@Transactional(readOnly = true)
	public Page<DadosProcesso> listar(FiltroProcessos filtro, Pageable pagina) {
		if (filtro.busca() != null) {
			filtro = filtro.comClientesDaBusca(clienteApi.idsPorNome(filtro.busca()));
		}
		return montagem.dados(processos.listar(filtro, pagina));
	}

	/** @throws ProcessoNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosProcesso buscar(UUID id) {
		return processos.buscar(id).map(montagem::dados).orElseThrow(ProcessoNaoEncontradoException::new);
	}

}
