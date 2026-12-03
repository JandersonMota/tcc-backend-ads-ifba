package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.util.UUID;

import br.com.juridora.processo.VinculosFinanceirosDoProcesso;
import org.springframework.stereotype.Repository;

/**
 * Porta {@link VinculosFinanceirosDoProcesso} do {@code processo}, consultada antes de excluir um
 * processo (HU22, HU31). Roda no tenant da execução e participa da transação de quem chama.
 */
@Repository
class JpaVinculosFinanceirosDoProcesso implements VinculosFinanceirosDoProcesso {

	private final SpringHonorarioRepositorio honorarios;

	private final SpringContratoRepositorio contratos;

	JpaVinculosFinanceirosDoProcesso(SpringHonorarioRepositorio honorarios, SpringContratoRepositorio contratos) {
		this.contratos = contratos;
		this.honorarios = honorarios;
	}

	@Override
	public boolean possuiHonorarios(UUID processoId) {
		return honorarios.existsByProcessoId(processoId);
	}

	@Override
	public boolean possuiContratos(UUID processoId) {
		return contratos.existsByProcessoId(processoId);
	}

}
