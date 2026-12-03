package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.CentroCustoCriadoEvent;
import br.com.juridora.financeiro.CentroCustoExcluidoEvent;
import br.com.juridora.financeiro.CentroCustoRenomeadoEvent;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDoCentroCusto;
import br.com.juridora.financeiro.dominio.modelo.CentroCusto;
import br.com.juridora.financeiro.dominio.modelo.CentroCustoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.modelo.ClassificacaoEmUsoException;
import br.com.juridora.financeiro.dominio.modelo.NomeDeCentroCustoJaUsadoException;
import br.com.juridora.financeiro.dominio.repositorio.ClassificacaoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria, renomeia e exclui centros de custo (HU31, RF33). A exclusão só vale para o centro de custo
 * sem uso, travado ({@code FOR UPDATE}) para nenhuma conta ou lançamento passar a usá-lo no meio.
 * Renomear sem mudança não grava nem gera evento.
 */
@Service
public class CentrosCustoCasoDeUso {

	private final ClassificacaoRepositorio classificacoes;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	CentrosCustoCasoDeUso(ClassificacaoRepositorio classificacoes, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.classificacoes = classificacoes;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se o nome for inválido
	 * @throws NomeDeCentroCustoJaUsadoException se já houver centro de custo com o nome
	 */
	@Transactional
	public DadosDoCentroCusto criar(String nome) {
		CentroCusto centroCusto = classificacoes.gravar(new CentroCusto(nome));
		eventos.publishEvent(new CentroCustoCriadoEvent(tenantContext.tenantAtual(), centroCusto.getId(),
				centroCusto.getNome(), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDoCentroCusto.de(centroCusto);
	}

	/**
	 * @throws CentroCustoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se o nome for inválido
	 * @throws NomeDeCentroCustoJaUsadoException se já houver outro centro de custo com o nome
	 */
	@Transactional
	public DadosDoCentroCusto renomear(UUID id, String nome) {
		CentroCusto centroCusto = classificacoes.buscarCentroCusto(id)
				.orElseThrow(CentroCustoNaoEncontradoException::new);
		String anterior = centroCusto.getNome();
		if (centroCusto.renomear(nome)) {
			centroCusto = classificacoes.gravar(centroCusto);
			eventos.publishEvent(new CentroCustoRenomeadoEvent(tenantContext.tenantAtual(), id, anterior,
					centroCusto.getNome(), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDoCentroCusto.de(centroCusto);
	}

	/**
	 * @throws CentroCustoNaoEncontradoException se não existir ou for de outro escritório
	 * @throws ClassificacaoEmUsoException se alguma conta, receita ou despesa usar o centro de custo
	 */
	@Transactional
	public void excluir(UUID id) {
		CentroCusto centroCusto = classificacoes.buscarCentroCustoParaAlterar(id)
				.orElseThrow(CentroCustoNaoEncontradoException::new);
		if (classificacoes.centroCustoEmUso(id)) {
			throw ClassificacaoEmUsoException.centroCusto();
		}
		classificacoes.excluir(centroCusto);
		eventos.publishEvent(new CentroCustoExcluidoEvent(tenantContext.tenantAtual(), id, centroCusto.getNome(),
				tenantContext.usuarioAtual(), relogio.instant()));
	}

}
