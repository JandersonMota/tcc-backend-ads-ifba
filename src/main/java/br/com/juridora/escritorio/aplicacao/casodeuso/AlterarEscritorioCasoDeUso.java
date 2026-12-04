package br.com.juridora.escritorio.aplicacao.casodeuso;

import java.time.Clock;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.escritorio.EscritorioAlteradoEvent;
import br.com.juridora.escritorio.aplicacao.consulta.ConsultarLimitesDoPlanoCasoDeUso;
import br.com.juridora.escritorio.aplicacao.consulta.DadosDoEscritorio;
import br.com.juridora.escritorio.dominio.modelo.Escritorio;
import br.com.juridora.escritorio.dominio.modelo.NomeEscritorio;
import br.com.juridora.escritorio.dominio.repositorio.EscritorioRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Altera os dados do escritório do usuário autenticado (só o proprietário, RN04): hoje, o nome.
 * O escritório vem do token e fica travado até o fim da transação, para o "antes" da auditoria
 * ser o que estava gravado. Plano e situação não mudam por aqui.
 */
@Service
public class AlterarEscritorioCasoDeUso {

	private final EscritorioRepositorio escritorios;

	private final ConsultarLimitesDoPlanoCasoDeUso.LimitesPorPlano limitesPorPlano;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio = Clock.systemUTC();

	AlterarEscritorioCasoDeUso(EscritorioRepositorio escritorios,
			ConsultarLimitesDoPlanoCasoDeUso.LimitesPorPlano limitesPorPlano, TenantContext tenantContext,
			ApplicationEventPublisher eventos) {
		this.escritorios = escritorios;
		this.limitesPorPlano = limitesPorPlano;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
	}

	@Transactional
	public DadosDoEscritorio alterar(String nome) {
		NomeEscritorio novo = new NomeEscritorio(nome);
		Escritorio escritorio = escritorios.buscarParaAlterar(tenantContext.tenantAtual())
				.orElseThrow(() -> new IllegalStateException("Escritório da execução não encontrado"));
		String anterior = escritorio.getNome();
		if (escritorio.renomear(novo)) {
			eventos.publishEvent(new EscritorioAlteradoEvent(escritorio.getId(), anterior, escritorio.getNome(),
					tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDoEscritorio.de(escritorio, limitesPorPlano.limites(escritorio.getPlano()));
	}

}
