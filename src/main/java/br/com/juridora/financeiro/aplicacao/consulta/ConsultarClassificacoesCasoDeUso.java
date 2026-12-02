package br.com.juridora.financeiro.aplicacao.consulta;

import java.util.List;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.CategoriaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.CentroCustoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ClassificacaoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista e busca as categorias e os centros de custo do escritório (HU31), em ordem de nome. São
 * poucos por escritório: as listas vêm inteiras.
 */
@Service
@Transactional(readOnly = true)
public class ConsultarClassificacoesCasoDeUso {

	private final ClassificacaoRepositorio classificacoes;

	ConsultarClassificacoesCasoDeUso(ClassificacaoRepositorio classificacoes) {
		this.classificacoes = classificacoes;
	}

	/** @param tipo só as de receita ou só as de despesa; {@code null} traz todas */
	public List<DadosDaCategoria> listarCategorias(TipoCategoria tipo) {
		return classificacoes.listarCategorias(tipo).stream().map(DadosDaCategoria::de).toList();
	}

	/** @throws CategoriaNaoEncontradaException se não existir ou for de outro escritório */
	public DadosDaCategoria buscarCategoria(UUID id) {
		return classificacoes.buscarCategoria(id).map(DadosDaCategoria::de)
				.orElseThrow(CategoriaNaoEncontradaException::new);
	}

	public List<DadosDoCentroCusto> listarCentrosCusto() {
		return classificacoes.listarCentrosCusto().stream().map(DadosDoCentroCusto::de).toList();
	}

	/** @throws CentroCustoNaoEncontradoException se não existir ou for de outro escritório */
	public DadosDoCentroCusto buscarCentroCusto(UUID id) {
		return classificacoes.buscarCentroCusto(id).map(DadosDoCentroCusto::de)
				.orElseThrow(CentroCustoNaoEncontradoException::new);
	}

}
