package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;

/**
 * A categoria informada não existe no escritório (também se for de outro, RN02) ou é do outro tipo:
 * receitas e contas a receber usam categorias de receita; despesas e contas a pagar, de despesa (HU31).
 */
public class CategoriaNaoVinculavelException extends RegraNegocioException {

	private CategoriaNaoVinculavelException(String mensagem) {
		super("categoria-nao-vinculavel", mensagem);
	}

	static CategoriaNaoVinculavelException inexistente(UUID categoriaId) {
		return new CategoriaNaoVinculavelException("Categoria " + categoriaId + " não encontrada no escritório.");
	}

	static CategoriaNaoVinculavelException doOutroTipo(UUID categoriaId, TipoCategoria esperado) {
		return new CategoriaNaoVinculavelException("A categoria " + categoriaId + " não é de "
				+ (esperado == TipoCategoria.RECEITA ? "receita" : "despesa") + ".");
	}

}
