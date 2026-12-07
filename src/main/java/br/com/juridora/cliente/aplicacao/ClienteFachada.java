package br.com.juridora.cliente.aplicacao;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.cliente.dominio.Cliente;
import br.com.juridora.cliente.dominio.ClienteRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementa a {@link ClienteApi} (HU15) sobre a porta de persistência dos clientes. */
@Service
class ClienteFachada implements ClienteApi {

	private final ClienteRepositorio clientes;

	ClienteFachada(ClienteRepositorio clientes) {
		this.clientes = clientes;
	}

	@Override
	@Transactional
	public Optional<ClienteResumo> travarParaVinculo(UUID clienteId) {
		return clientes.buscarComTravaDeLeitura(clienteId).map(ClienteFachada::resumo);
	}

	@Override
	@Transactional(readOnly = true)
	public List<ClienteResumo> resumos(Collection<UUID> clienteIds) {
		if (clienteIds.isEmpty()) {
			return List.of();
		}
		return clientes.buscarTodos(clienteIds).stream()
				.map(ClienteFachada::resumo)
				.sorted(Comparator.comparing(ClienteResumo::nome, String.CASE_INSENSITIVE_ORDER)
						.thenComparing(ClienteResumo::id))
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public List<UUID> idsPorNome(String trecho) {
		return clientes.idsPorNome(trecho, LIMITE_IDS_POR_NOME);
	}

	@Override
	@Transactional(readOnly = true)
	public long contarAtivos() {
		return clientes.contarAtivos();
	}

	private static ClienteResumo resumo(Cliente cliente) {
		return new ClienteResumo(cliente.getId(), cliente.getTipo().name(), cliente.getNome(),
				cliente.getDocumento(), cliente.isAtivo());
	}

}
