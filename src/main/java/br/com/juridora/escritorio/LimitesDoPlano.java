package br.com.juridora.escritorio;

/**
 * Limites do plano do escritório (RN09). Os valores vêm de configuração
 * ({@code juridora.planos.<plano>}); ao atingir um limite, só a criação é bloqueada.
 *
 * @param usuariosAtivos máximo de usuários ativos, contando o proprietário
 * @param clientes máximo de clientes cadastrados, ativos ou desativados (só a exclusão libera vaga)
 * @param processos máximo de processos cadastrados, em qualquer status (só a exclusão libera vaga)
 */
public record LimitesDoPlano(int usuariosAtivos, int clientes, int processos) {

	public LimitesDoPlano {
		if (usuariosAtivos < 1 || clientes < 0 || processos < 0) {
			throw new IllegalArgumentException("Limites do plano inválidos");
		}
	}

}
