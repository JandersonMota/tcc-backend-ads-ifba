package br.com.juridora.atividade.aplicacao.casodeuso;

import java.util.Objects;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.processo.ProcessoApi;
import br.com.juridora.processo.ProcessoResumo;
import org.springframework.stereotype.Component;

/**
 * Confere os vínculos novos de uma atividade (HU18) pelas APIs do cliente e do processo: cliente
 * ativo e processo não desativado, ambos do escritório. Quem já estava vinculado continua, mesmo
 * desativado depois, como nos envolvidos do processo (HU15).
 * <p>
 * Cada vínculo novo fica travado para leitura ({@code FOR SHARE}) até o fim da transação: o
 * cliente ou o processo não é excluído enquanto o vínculo é gravado. Se for excluído depois, a
 * atividade perde o vínculo pelo evento de exclusão.
 */
@Component
class ConferenciaDeVinculos {

	private final ClienteApi clienteApi;

	private final ProcessoApi processoApi;

	ConferenciaDeVinculos(ClienteApi clienteApi, ProcessoApi processoApi) {
		this.clienteApi = clienteApi;
		this.processoApi = processoApi;
	}

	/**
	 * @param atual   cliente que a atividade já tem ({@code null} se nenhum)
	 * @param pedido  cliente informado ({@code null} para nenhum)
	 * @throws ClienteNaoVinculavelException se o cliente novo não existir ou estiver desativado
	 */
	void conferirCliente(UUID atual, UUID pedido) {
		if (pedido == null || Objects.equals(atual, pedido)) {
			return;
		}
		ClienteResumo cliente = clienteApi.travarParaVinculo(pedido)
				.orElseThrow(() -> ClienteNaoVinculavelException.inexistente(pedido));
		if (!cliente.ativo()) {
			throw ClienteNaoVinculavelException.desativado(pedido);
		}
	}

	/**
	 * @param atual  processo que a atividade já tem ({@code null} se nenhum)
	 * @param pedido processo informado ({@code null} para nenhum)
	 * @throws ProcessoNaoVinculavelException se o processo novo não existir ou estiver desativado
	 */
	void conferirProcesso(UUID atual, UUID pedido) {
		if (pedido == null || Objects.equals(atual, pedido)) {
			return;
		}
		ProcessoResumo processo = processoApi.travarParaVinculo(pedido)
				.orElseThrow(() -> ProcessoNaoVinculavelException.inexistente(pedido));
		if (processo.desativado()) {
			throw ProcessoNaoVinculavelException.desativado(pedido);
		}
	}

}
