package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.ProcessoClientesAlteradosEvent;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Substitui os clientes vinculados a um processo (HU15, RF13, RN12), em qualquer status do
 * processo. Lista vazia desvincula todos: o cliente não é obrigatório.
 * <p>
 * Só cliente ativo do escritório entra; quem já estava vinculado continua, mesmo desativado. Cada
 * cliente novo fica travado para leitura até o commit ({@code ClienteApi.travarParaVinculo}), para
 * não ser excluído enquanto o vínculo é gravado (RN13).
 */
@Service
public class DefinirClientesDoProcessoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final ClienteApi clienteApi;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	DefinirClientesDoProcessoCasoDeUso(ProcessoRepositorio processos, ClienteApi clienteApi,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.clienteApi = clienteApi;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @return os clientes vinculados depois da mudança, em ordem de nome
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws ClienteNaoVinculavelException se um cliente novo não existir no escritório ou estiver desativado
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se a lista for nula ou passar do máximo
	 */
	@Transactional
	public List<ClienteResumo> definir(UUID processoId, Set<UUID> clienteIds) {
		Processo processo = processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
		Set<UUID> anteriores = processo.getClienteIds();
		if (clienteIds != null) {
			Set<UUID> novos = new HashSet<>(clienteIds);
			novos.removeAll(anteriores);
			novos.remove(null);
			novos.stream().sorted().forEach(this::garantirVinculavel);
		}
		if (processo.definirClientes(clienteIds)) {
			processos.atualizar(processo);
			eventos.publishEvent(new ProcessoClientesAlteradosEvent(tenantContext.tenantAtual(), processoId,
					anteriores, processo.getClienteIds(), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return clienteApi.resumos(processo.getClienteIds());
	}

	private void garantirVinculavel(UUID clienteId) {
		ClienteResumo cliente = clienteApi.travarParaVinculo(clienteId)
				.orElseThrow(() -> ClienteNaoVinculavelException.inexistente(clienteId));
		if (!cliente.ativo()) {
			throw ClienteNaoVinculavelException.desativado(clienteId);
		}
	}

}
