package br.com.juridora.processo.aplicacao.consulta;

import java.util.List;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.processo.dominio.modelo.Processo;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

/**
 * Monta {@link DadosProcesso} com o nome dos clientes vinculados, numa só consulta ao módulo
 * cliente por página ({@link ClienteApi#resumos}): o processo guarda só o ID do cliente.
 * Roda na transação de quem chama.
 */
@Component
public class MontagemDosProcessos {

	private final ClienteApi clienteApi;

	MontagemDosProcessos(ClienteApi clienteApi) {
		this.clienteApi = clienteApi;
	}

	public DadosProcesso dados(Processo processo) {
		return DadosProcesso.de(processo, clienteApi.resumos(processo.getClienteIds()));
	}

	public Page<DadosProcesso> dados(Page<Processo> processos) {
		List<UUID> ids = processos.stream().flatMap(processo -> processo.getClienteIds().stream()).distinct().toList();
		var resumos = clienteApi.resumos(ids);
		return processos.map(processo -> DadosProcesso.de(processo, resumos));
	}

}
