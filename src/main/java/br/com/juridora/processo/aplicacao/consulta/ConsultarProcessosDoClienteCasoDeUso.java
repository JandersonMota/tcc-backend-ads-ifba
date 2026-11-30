package br.com.juridora.processo.aplicacao.consulta;

import java.util.List;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.processo.dominio.modelo.FiltroProcessos;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Processos de um cliente (HU17, RF13): os processos em que ele está vinculado, com a mesma
 * resposta, os mesmos filtros e a mesma paginação da lista de processos (HU14). Cliente
 * desativado continua listando; inexistente ou de outro escritório responde 404 (RN02).
 * <p>
 * Fica no módulo processo, dono do vínculo: o cliente não depende do processo.
 */
@Service
public class ConsultarProcessosDoClienteCasoDeUso {

	private final ProcessoRepositorio processos;

	private final ClienteApi clienteApi;

	ConsultarProcessosDoClienteCasoDeUso(ProcessoRepositorio processos, ClienteApi clienteApi) {
		this.processos = processos;
		this.clienteApi = clienteApi;
	}

	/** @throws ClienteNaoEncontradoException se o cliente não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public Page<DadosProcesso> listar(UUID clienteId, FiltroProcessos filtro, Pageable pagina) {
		if (clienteApi.resumos(List.of(clienteId)).isEmpty()) {
			throw new ClienteNaoEncontradoException();
		}
		return processos.listar(filtro.doCliente(clienteId), pagina).map(DadosProcesso::de);
	}

}
