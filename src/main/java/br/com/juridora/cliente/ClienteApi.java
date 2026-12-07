package br.com.juridora.cliente;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * API pública do módulo cliente (HU15). Tudo roda no escritório da execução (tenant do token e
 * RLS): cliente de outro escritório não é encontrado. Participa da transação de quem chama.
 * <p>
 * Regra de dependência: {@code processo → cliente}. Para a RN13 o cliente pergunta ao processo
 * pela porta {@link VinculosDoCliente}, que o processo implementa, sem ciclo.
 */
public interface ClienteApi {

	/**
	 * Cliente a vincular a um processo, travado para leitura ({@code FOR SHARE}) até o fim da
	 * transação de quem chama: enquanto o vínculo é gravado, o cliente não pode ser excluído
	 * (RN13). Chame dentro da transação que grava o vínculo.
	 *
	 * @return vazio se não existir ou for de outro escritório
	 */
	Optional<ClienteResumo> travarParaVinculo(UUID clienteId);

	/** Resumo dos clientes informados que existem no escritório, ativos e desativados, em ordem de nome. */
	List<ClienteResumo> resumos(Collection<UUID> clienteIds);

	/**
	 * IDs dos clientes do escritório, ativos e desativados, com o trecho no nome (sem caixa),
	 * para a busca de processos pelo nome do cliente; no máximo {@link #LIMITE_IDS_POR_NOME}.
	 */
	List<UUID> idsPorNome(String trecho);

	/** shortcut: um trecho muito comum num escritório enorme corta a busca aqui; trocar por busca textual se acontecer. */
	int LIMITE_IDS_POR_NOME = 1000;

	/** Quantidade de clientes ativos do escritório (dashboard, HU26). */
	long contarAtivos();

}
