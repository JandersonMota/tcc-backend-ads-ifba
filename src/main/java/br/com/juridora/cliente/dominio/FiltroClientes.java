package br.com.juridora.cliente.dominio;

/**
 * Filtro da lista de clientes.
 *
 * @param busca trecho do nome (sem diferenciar maiúsculas) ou do documento (com ou sem
 *        pontuação); {@code null} ou vazio não filtra
 * @param situacao ativos, desativados ou todos
 */
public record FiltroClientes(String busca, SituacaoCliente situacao) {

	public FiltroClientes {
		busca = busca == null || busca.isBlank() ? null : busca.strip();
		situacao = situacao == null ? SituacaoCliente.ATIVO : situacao;
	}

}
