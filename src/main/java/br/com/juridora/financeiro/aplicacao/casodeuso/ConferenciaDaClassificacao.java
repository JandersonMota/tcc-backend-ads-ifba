package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.Objects;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Categoria;
import br.com.juridora.financeiro.dominio.modelo.Classificacao;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ClassificacaoRepositorio;
import org.springframework.stereotype.Component;

/**
 * Confere a categoria e o centro de custo de uma conta ou de um lançamento avulso (HU31): os novos
 * existem no escritório e a categoria é do tipo certo. Os que o registro já tinha não são
 * conferidos de novo. Os novos ficam travados para leitura ({@code FOR SHARE}) até o fim da
 * transação: não são excluídos enquanto passam a ser usados.
 */
@Component
class ConferenciaDaClassificacao {

	private final ClassificacaoRepositorio classificacoes;

	ConferenciaDaClassificacao(ClassificacaoRepositorio classificacoes) {
		this.classificacoes = classificacoes;
	}

	/**
	 * @param atual a classificação que o registro já tem ({@link Classificacao#NENHUMA} se é novo)
	 * @param nova  a informada ({@code null} = nenhuma)
	 * @param tipo  o tipo de categoria aceito (receita ou despesa)
	 * @throws CategoriaNaoVinculavelException se a categoria nova não existir ou for do outro tipo
	 * @throws CentroCustoNaoVinculavelException se o centro de custo novo não existir
	 */
	void conferir(Classificacao atual, Classificacao nova, TipoCategoria tipo) {
		if (nova == null) {
			return;
		}
		UUID categoriaId = nova.categoriaId();
		if (categoriaId != null && !Objects.equals(categoriaId, atual.categoriaId())) {
			Categoria categoria = classificacoes.buscarCategoriaParaVincular(categoriaId)
					.orElseThrow(() -> CategoriaNaoVinculavelException.inexistente(categoriaId));
			if (!categoria.ehDo(tipo)) {
				throw CategoriaNaoVinculavelException.doOutroTipo(categoriaId, tipo);
			}
		}
		UUID centroCustoId = nova.centroCustoId();
		if (centroCustoId != null && !Objects.equals(centroCustoId, atual.centroCustoId())
				&& classificacoes.buscarCentroCustoParaVincular(centroCustoId).isEmpty()) {
			throw new CentroCustoNaoVinculavelException(centroCustoId);
		}
	}

}
