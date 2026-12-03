package br.com.juridora.documento.aplicacao;

import java.util.List;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeApi;
import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.documento.dominio.DonoNaoEncontradoException;
import br.com.juridora.documento.dominio.TipoVinculo;
import br.com.juridora.financeiro.FinanceiroApi;
import br.com.juridora.processo.ProcessoApi;
import org.springframework.stereotype.Component;

/**
 * Confere o dono dos documentos (cliente, processo, atividade ou contrato) pela API pública do
 * módulo dele, no escritório da execução. Qualquer status serve: documento se anexa também a
 * cliente desativado, processo arquivado, atividade concluída e contrato encerrado.
 */
@Component
class ConferenciaDoDono {

	private final ClienteApi clienteApi;

	private final ProcessoApi processoApi;

	private final AtividadeApi atividadeApi;

	private final FinanceiroApi financeiroApi;

	ConferenciaDoDono(ClienteApi clienteApi, ProcessoApi processoApi, AtividadeApi atividadeApi,
			FinanceiroApi financeiroApi) {
		this.clienteApi = clienteApi;
		this.processoApi = processoApi;
		this.atividadeApi = atividadeApi;
		this.financeiroApi = financeiroApi;
	}

	/** @throws DonoNaoEncontradoException se não existir ou for de outro escritório */
	void exigir(TipoVinculo vinculo, UUID id) {
		boolean existe = switch (vinculo) {
			case CLIENTE -> !clienteApi.resumos(List.of(id)).isEmpty();
			case PROCESSO -> processoApi.existe(id);
			case ATIVIDADE -> atividadeApi.existe(id);
			case CONTRATO -> financeiroApi.contratoExiste(id);
		};
		if (!existe) {
			throw new DonoNaoEncontradoException(vinculo);
		}
	}

	/**
	 * Confere e trava o dono para leitura ({@code FOR SHARE}) até o fim da transação: enquanto o
	 * documento é gravado, o dono não sai, e a exclusão dele, depois, leva o documento junto.
	 *
	 * @throws DonoNaoEncontradoException se não existir ou for de outro escritório
	 */
	void travar(TipoVinculo vinculo, UUID id) {
		boolean existe = switch (vinculo) {
			case CLIENTE -> clienteApi.travarParaVinculo(id).isPresent();
			case PROCESSO -> processoApi.travarParaVinculo(id).isPresent();
			case ATIVIDADE -> atividadeApi.travarParaVinculo(id);
			case CONTRATO -> financeiroApi.travarContratoParaVinculo(id);
		};
		if (!existe) {
			throw new DonoNaoEncontradoException(vinculo);
		}
	}

}
