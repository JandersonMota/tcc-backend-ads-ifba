package br.com.juridora.processo.adaptador.saida.persistencia;

import java.util.UUID;

import br.com.juridora.cliente.VinculosDoCliente;
import org.springframework.stereotype.Repository;

/**
 * Porta {@link VinculosDoCliente} do {@code cliente}, consultada antes de excluir um cliente
 * (RN13, HU15). Conta processos em qualquer status, no tenant da execução, e participa da
 * transação de quem chama.
 */
@Repository
class JpaVinculosDoCliente implements VinculosDoCliente {

	private final SpringProcessoRepositorio processos;

	JpaVinculosDoCliente(SpringProcessoRepositorio processos) {
		this.processos = processos;
	}

	@Override
	public boolean possuiProcessos(UUID clienteId) {
		return processos.existeComCliente(clienteId);
	}

}
