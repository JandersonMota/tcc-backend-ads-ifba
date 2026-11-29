package br.com.juridora.processo.aplicacao.consulta;

import java.util.List;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Envolvidos e partes de um processo (HU15); processo de outro escritório responde 404 (RN02). */
@Service
public class ConsultarEnvolvidosCasoDeUso {

	private final ProcessoRepositorio processos;

	private final ClienteApi clienteApi;

	private final IdentidadeApi identidadeApi;

	ConsultarEnvolvidosCasoDeUso(ProcessoRepositorio processos, ClienteApi clienteApi,
			IdentidadeApi identidadeApi) {
		this.processos = processos;
		this.clienteApi = clienteApi;
		this.identidadeApi = identidadeApi;
	}

	/** @throws ProcessoNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosEnvolvidos envolvidos(UUID processoId) {
		Processo processo = encontrar(processoId);
		return new DadosEnvolvidos(clienteApi.resumos(processo.getClienteIds()),
				identidadeApi.usuarios(processo.getAdvogadoIds()), partes(processo));
	}

	/** @throws ProcessoNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public List<DadosDaParte> partes(UUID processoId) {
		return partes(encontrar(processoId));
	}

	private Processo encontrar(UUID processoId) {
		return processos.buscar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
	}

	private static List<DadosDaParte> partes(Processo processo) {
		return processo.getPartes().stream().map(DadosDaParte::de).toList();
	}

}
