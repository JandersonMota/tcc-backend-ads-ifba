package br.com.juridora.autorizacao.dominio.modelo;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import br.com.juridora.compartilhado.excecao.AcessoNegadoException;
import br.com.juridora.compartilhado.excecao.ValidacaoException;

/**
 * Catálogo de permissões do MVP, no formato {@code RECURSO_ACAO}
 * (Matriz de Permissões, §2). Gravadas pelo nome em {@code grupo_permissao.permissao}.
 */
public enum Permissao {

	CLIENTE_VISUALIZAR,
	CLIENTE_CRIAR,
	CLIENTE_EDITAR,
	CLIENTE_EXCLUIR,

	PROCESSO_VISUALIZAR,
	PROCESSO_CRIAR,
	PROCESSO_EDITAR,
	PROCESSO_EXCLUIR,

	ATIVIDADE_VISUALIZAR,
	ATIVIDADE_CRIAR,
	ATIVIDADE_EDITAR,
	ATIVIDADE_EXCLUIR,
	ATIVIDADE_DELEGAR,

	/** Ver as equipes vem de ATIVIDADE_VISUALIZAR (HU28). */
	EQUIPE_CRIAR,
	EQUIPE_EDITAR,
	EQUIPE_EXCLUIR,
	EQUIPE_MEMBROS_DEFINIR,

	FINANCEIRO_VISUALIZAR,
	FINANCEIRO_CRIAR,
	FINANCEIRO_EDITAR,
	FINANCEIRO_EXCLUIR,
	FINANCEIRO_PAGAMENTO_REGISTRAR,

	USUARIO_VISUALIZAR,
	USUARIO_CRIAR,
	USUARIO_EDITAR,
	/** Trocar o grupo do usuário (HU10); também lista os grupos para escolher. */
	USUARIO_GRUPO_TROCAR,
	/** Desativar e reativar: usuário não é excluído (HU08). */
	USUARIO_DESATIVAR,
	/**
	 * Configurar os grupos e as permissões individuais (HU09, HU30). Quem não é o proprietário só
	 * dá ou tira o que tem e não mexe nas próprias permissões individuais.
	 */
	USUARIO_PERMISSOES_CONFIGURAR,

	DASHBOARD_VISUALIZAR,

	AUDITORIA_VISUALIZAR;

	/**
	 * Permissão pelo código {@code RECURSO_ACAO}, como chega na API (HU09).
	 *
	 * @throws ValidacaoException se o código não estiver no catálogo
	 */
	public static Permissao doCodigo(String codigo) {
		for (Permissao permissao : values()) {
			if (permissao.name().equals(codigo)) {
				return permissao;
			}
		}
		throw new ValidacaoException("Permissão desconhecida: " + codigo + ".");
	}

	/** Conjunto de permissões a partir dos códigos; repetidos contam uma vez. */
	public static Set<Permissao> dosCodigos(Collection<String> codigos) {
		Set<Permissao> permissoes = EnumSet.noneOf(Permissao.class);
		for (String codigo : codigos) {
			permissoes.add(doCodigo(codigo));
		}
		return permissoes;
	}

	/** Códigos das permissões, na ordem do catálogo. */
	public static List<String> codigos(Collection<Permissao> permissoes) {
		return permissoes.stream().sorted().map(Permissao::name).toList();
	}

	/**
	 * Ninguém dá ou tira o que não tem: senão, quem configura as permissões poderia ampliar as
	 * próprias por meio de outro grupo ou usuário. O proprietário tem o catálogo inteiro.
	 *
	 * @param alteradas as permissões que entram ou saem
	 * @param doExecutor as autoridades de quem altera, como vêm do token
	 * @throws AcessoNegadoException se alguma das alteradas faltar a quem altera
	 */
	public static void conferirAlcance(Set<Permissao> alteradas, Collection<String> doExecutor) {
		List<String> fora = codigos(alteradas).stream().filter(codigo -> !doExecutor.contains(codigo)).toList();
		if (!fora.isEmpty()) {
			throw new AcessoNegadoException("Você só pode dar ou tirar permissões que você tem. Fora do seu alcance: "
					+ String.join(", ", fora) + ".");
		}
	}

	/** As que estão em um conjunto e não no outro: as que entram e as que saem. */
	public static Set<Permissao> diferenca(Set<Permissao> antes, Set<Permissao> depois) {
		Set<Permissao> diferenca = EnumSet.noneOf(Permissao.class);
		diferenca.addAll(antes);
		diferenca.addAll(depois);
		Set<Permissao> nasDuas = EnumSet.noneOf(Permissao.class);
		nasDuas.addAll(antes);
		nasDuas.retainAll(depois);
		diferenca.removeAll(nasDuas);
		return diferenca;
	}

}
