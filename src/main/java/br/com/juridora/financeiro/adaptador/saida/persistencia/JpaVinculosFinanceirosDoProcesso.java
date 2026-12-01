package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.UUID;

import br.com.juridora.processo.VinculosFinanceirosDoProcesso;
import org.springframework.stereotype.Repository;

/**
 * Porta {@link VinculosFinanceirosDoProcesso} do {@code processo}, consultada antes de excluir um
 * processo (HU22). Roda no tenant da execução e participa da transação de quem chama.
 */
@Repository
class JpaVinculosFinanceirosDoProcesso implements VinculosFinanceirosDoProcesso {

	private final SpringHonorarioRepositorio honorarios;

	JpaVinculosFinanceirosDoProcesso(SpringHonorarioRepositorio honorarios) {
		this.honorarios = honorarios;
	}

	@Override
	public boolean possuiHonorarios(UUID processoId) {
		return honorarios.existsByProcessoId(processoId);
	}

}
