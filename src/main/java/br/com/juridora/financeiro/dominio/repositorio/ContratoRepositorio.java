package br.com.juridora.financeiro.dominio.repositorio;

import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Contrato;
import br.com.juridora.financeiro.dominio.modelo.FiltroContratos;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/**
 * Porta de persistência dos contratos (HU31). Tudo roda no escritório da execução (tenant do token,
 * {@code @TenantId} e RLS): contrato de outro escritório não é encontrado.
 */
public interface ContratoRepositorio {

	/** Grava um contrato novo ou as alterações de um existente; as colunas de controle já voltam preenchidas. */
	Contrato gravar(Contrato contrato);

	Optional<Contrato> buscar(UUID id);

	/**
	 * Busca travando o contrato ({@code FOR UPDATE}) até o fim da transação: a edição, a exclusão e
	 * os honorários ligados a ele passam um de cada vez, e a soma deles não estoura o valor.
	 */
	Optional<Contrato> buscarParaAlterar(UUID id);

	/** Busca travando o contrato para leitura ({@code FOR SHARE}): impede a exclusão até o fim da transação. */
	Optional<Contrato> buscarParaVincular(UUID id);

	/** @param hoje para o filtro de vencidos */
	Page<Contrato> listar(FiltroContratos filtro, LocalDate hoje, Pageable pagina);

	/** Apaga o contrato imediatamente. */
	void excluir(Contrato contrato);

}
