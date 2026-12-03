package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.Objects;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.processo.ProcessoApi;
import br.com.juridora.processo.ProcessoResumo;
import org.springframework.stereotype.Component;

/**
 * Confere o cliente e o processo de um honorário (HU22) ou de um contrato (HU31, processo opcional)
 * pelas APIs do cliente e do processo:
 * <ul>
 *   <li>cliente novo: existe no escritório e está ativo;</li>
 *   <li>processo novo: existe no escritório e não está desativado (suspenso entra);</li>
 *   <li>o cliente está entre os clientes do processo, sempre que um dos dois muda.</li>
 * </ul>
 * Quem já estava vinculado continua, mesmo desativado depois, como nas atividades (HU18).
 * <p>
 * Cliente e processo conferidos ficam travados para leitura ({@code FOR SHARE}) até o fim da
 * transação: não são excluídos enquanto o honorário ou o contrato é gravado e, depois, a exclusão
 * o enxerga e é recusada.
 */
@Component
class ConferenciaDeClienteEProcesso {

	private final ClienteApi clienteApi;

	private final ProcessoApi processoApi;

	ConferenciaDeClienteEProcesso(ClienteApi clienteApi, ProcessoApi processoApi) {
		this.clienteApi = clienteApi;
		this.processoApi = processoApi;
	}

	/**
	 * @param clienteAtual  cliente que o honorário já tem ({@code null} se é novo)
	 * @param processoAtual processo que o honorário já tem ({@code null} se é novo)
	 * @param cliente       cliente informado ({@code null} é recusado pelo domínio)
	 * @param processo      processo informado; {@code null} só confere o cliente (contrato sem processo)
	 * @throws ClienteNaoVinculavelException se o cliente novo não existir ou estiver desativado
	 * @throws ProcessoNaoVinculavelException se o processo novo não existir ou estiver desativado
	 * @throws ClienteForaDoProcessoException se o cliente não estiver vinculado ao processo
	 */
	void conferir(UUID clienteAtual, UUID processoAtual, UUID cliente, UUID processo) {
		if (cliente == null) {
			return;
		}
		boolean clienteNovo = !Objects.equals(clienteAtual, cliente);
		boolean processoNovo = !Objects.equals(processoAtual, processo);
		if (clienteNovo) {
			ClienteResumo resumo = clienteApi.travarParaVinculo(cliente)
					.orElseThrow(() -> ClienteNaoVinculavelException.inexistente(cliente));
			if (!resumo.ativo()) {
				throw ClienteNaoVinculavelException.desativado(cliente);
			}
		}
		if (processo != null && (clienteNovo || processoNovo)) {
			ProcessoResumo resumo = processoApi.travarParaVinculo(processo)
					.orElseThrow(() -> ProcessoNaoVinculavelException.inexistente(processo));
			if (processoNovo && resumo.desativado()) {
				throw ProcessoNaoVinculavelException.desativado(processo);
			}
			if (!resumo.temCliente(cliente)) {
				throw new ClienteForaDoProcessoException(cliente, processo);
			}
		}
	}

}
