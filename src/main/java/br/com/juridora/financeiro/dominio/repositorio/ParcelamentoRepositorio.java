package br.com.juridora.financeiro.dominio.repositorio;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Parcelamento;
import br.com.juridora.financeiro.dominio.modelo.TipoParcelamento;

/**
 * Porta de persistência dos parcelamentos (HU31). Tudo roda no escritório da execução (tenant do
 * token, {@code @TenantId} e RLS): parcelamento de outro escritório não é encontrado.
 */
public interface ParcelamentoRepositorio {

	/** Grava o parcelamento novo; o ID e as colunas de controle já voltam preenchidos. */
	Parcelamento gravar(Parcelamento parcelamento);

	/** O parcelamento do tipo informado; o do outro tipo não é encontrado. */
	Optional<Parcelamento> buscar(UUID id, TipoParcelamento tipo);

	/** Como {@link #buscar}, travando o parcelamento ({@code FOR UPDATE}) até o fim da transação. */
	Optional<Parcelamento> buscarParaAlterar(UUID id, TipoParcelamento tipo);

	/** Apaga o parcelamento imediatamente; as parcelas já devem ter saído. */
	void excluir(Parcelamento parcelamento);

}
