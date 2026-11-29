package br.com.juridora.cliente.dominio;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Porta de saída de persistência de clientes (sempre no tenant da execução). */
public interface ClienteRepositorio {

	/**
	 * Grava um cliente novo imediatamente e o devolve com o ID preenchido.
	 *
	 * @throws DocumentoJaCadastradoException se o documento já existir no escritório
	 */
	Cliente adicionar(Cliente cliente);

	/**
	 * Grava imediatamente as alterações de um cliente já existente.
	 *
	 * @throws DocumentoJaCadastradoException se o documento novo já existir no escritório
	 */
	Cliente atualizar(Cliente cliente);

	/** Cliente do escritório da execução; vazio se não existir ou for de outro escritório. */
	Optional<Cliente> buscar(UUID id);

	/** Clientes do escritório da execução que atendem ao filtro. */
	Page<Cliente> listar(FiltroClientes filtro, Pageable pagina);

	/** Apaga o cliente imediatamente. */
	void excluir(Cliente cliente);

	/**
	 * Quantidade de clientes do escritório da execução, ativos e desativados, travando até o fim da transação
	 * quem fizer a mesma contagem no mesmo escritório. Assim dois cadastros simultâneos não
	 * passam juntos do limite do plano (RN09).
	 */
	long contarComTrava();

}
