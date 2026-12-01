package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.UUID;

import br.com.juridora.cliente.VinculosFinanceirosDoCliente;
import org.springframework.stereotype.Repository;

/**
 * Porta {@link VinculosFinanceirosDoCliente} do {@code cliente}, consultada antes de excluir um
 * cliente (HU22, HU23). Roda no tenant da execução e participa da transação de quem chama.
 */
@Repository
class JpaVinculosFinanceirosDoCliente implements VinculosFinanceirosDoCliente {

	private final SpringHonorarioRepositorio honorarios;

	private final SpringContaReceberRepositorio contas;

	JpaVinculosFinanceirosDoCliente(SpringHonorarioRepositorio honorarios, SpringContaReceberRepositorio contas) {
		this.honorarios = honorarios;
		this.contas = contas;
	}

	@Override
	public boolean possuiHonorarios(UUID clienteId) {
		return honorarios.existsByClienteId(clienteId);
	}

	@Override
	public boolean possuiContasAReceber(UUID clienteId) {
		return contas.existsByClienteId(clienteId);
	}

}
