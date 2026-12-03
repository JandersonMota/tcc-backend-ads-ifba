package br.com.juridora.escritorio.aplicacao.consulta;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.escritorio.dominio.modelo.Escritorio;
import br.com.juridora.escritorio.dominio.repositorio.EscritorioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * O escritório do usuário autenticado (HU05): nome, plano, situação, data do cadastro e limites do
 * plano (RN09). O escritório vem sempre do token, nunca da requisição.
 */
@Service
public class ConsultarEscritorioCasoDeUso {

	private final EscritorioRepositorio escritorios;

	private final ConsultarLimitesDoPlanoCasoDeUso.LimitesPorPlano limitesPorPlano;

	private final TenantContext tenantContext;

	ConsultarEscritorioCasoDeUso(EscritorioRepositorio escritorios,
			ConsultarLimitesDoPlanoCasoDeUso.LimitesPorPlano limitesPorPlano, TenantContext tenantContext) {
		this.escritorios = escritorios;
		this.limitesPorPlano = limitesPorPlano;
		this.tenantContext = tenantContext;
	}

	@Transactional(readOnly = true)
	public DadosDoEscritorio consultar() {
		Escritorio escritorio = escritorios.buscar(tenantContext.tenantAtual())
				.orElseThrow(() -> new IllegalStateException("Escritório da execução não encontrado"));
		return DadosDoEscritorio.de(escritorio, limitesPorPlano.limites(escritorio.getPlano()));
	}

}
