package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.time.Clock;
import java.util.UUID;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.financeiro.CategoriaCriadaEvent;
import br.com.juridora.financeiro.CategoriaExcluidaEvent;
import br.com.juridora.financeiro.CategoriaRenomeadaEvent;
import br.com.juridora.financeiro.aplicacao.consulta.DadosDaCategoria;
import br.com.juridora.financeiro.dominio.modelo.Categoria;
import br.com.juridora.financeiro.dominio.modelo.CategoriaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.ClassificacaoEmUsoException;
import br.com.juridora.financeiro.dominio.modelo.NomeDeCategoriaJaUsadoException;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ClassificacaoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cria, renomeia e exclui categorias de receitas e de despesas (HU31, RF32). O tipo não muda; a
 * exclusão só vale para a categoria sem uso, travada ({@code FOR UPDATE}) para nenhuma conta ou
 * lançamento passar a usá-la no meio. Renomear sem mudança não grava nem gera evento.
 */
@Service
public class CategoriasCasoDeUso {

	private final ClassificacaoRepositorio classificacoes;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	CategoriasCasoDeUso(ClassificacaoRepositorio classificacoes, TenantContext tenantContext,
			ApplicationEventPublisher eventos, Clock relogio) {
		this.classificacoes = classificacoes;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se o nome ou o tipo forem inválidos
	 * @throws NomeDeCategoriaJaUsadoException se já houver categoria do tipo com o nome
	 */
	@Transactional
	public DadosDaCategoria criar(String nome, TipoCategoria tipo) {
		Categoria categoria = classificacoes.gravar(new Categoria(nome, tipo));
		eventos.publishEvent(new CategoriaCriadaEvent(tenantContext.tenantAtual(), categoria.getId(),
				categoria.getNome(), categoria.getTipo().name(), tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDaCategoria.de(categoria);
	}

	/**
	 * @throws CategoriaNaoEncontradaException se não existir ou for de outro escritório
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se o nome for inválido
	 * @throws NomeDeCategoriaJaUsadoException se já houver outra categoria do tipo com o nome
	 */
	@Transactional
	public DadosDaCategoria renomear(UUID id, String nome) {
		Categoria categoria = classificacoes.buscarCategoria(id).orElseThrow(CategoriaNaoEncontradaException::new);
		String anterior = categoria.getNome();
		if (categoria.renomear(nome)) {
			categoria = classificacoes.gravar(categoria);
			eventos.publishEvent(new CategoriaRenomeadaEvent(tenantContext.tenantAtual(), id, anterior,
					categoria.getNome(), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return DadosDaCategoria.de(categoria);
	}

	/**
	 * @throws CategoriaNaoEncontradaException se não existir ou for de outro escritório
	 * @throws ClassificacaoEmUsoException se alguma conta, receita ou despesa usar a categoria
	 */
	@Transactional
	public void excluir(UUID id) {
		Categoria categoria = classificacoes.buscarCategoriaParaAlterar(id)
				.orElseThrow(CategoriaNaoEncontradaException::new);
		if (classificacoes.categoriaEmUso(id)) {
			throw ClassificacaoEmUsoException.categoria();
		}
		classificacoes.excluir(categoria);
		eventos.publishEvent(new CategoriaExcluidaEvent(tenantContext.tenantAtual(), id, categoria.getNome(),
				categoria.getTipo().name(), tenantContext.usuarioAtual(), relogio.instant()));
	}

}
