package br.com.juridora.autorizacao;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

/**
 * API pública do módulo autorizacao.
 * <p>
 * Regra de dependência: {@code autorizacao} nunca depende de {@code identidade}
 * (a identidade lê permissões daqui no login, HU06; o inverso criaria um ciclo).
 */
public interface AutorizacaoApi {

	/**
	 * Cria os grupos padrão (Proprietário, Gerente, Advogado, Estagiário e Usuário, RF05)
	 * no escritório da execução atual e devolve o ID do grupo Proprietário.
	 * O tenant vem do {@code TenantContext}, nunca de parâmetro. Participa da transação de quem chama.
	 */
	UUID criarGruposPadrao();

	/**
	 * Permissões ({@code RECURSO_ACAO}) do grupo, no escritório da execução atual.
	 * Grupo inexistente ou de outro escritório devolve conjunto vazio (o RLS não o encontra).
	 */
	Set<String> permissoesDoGrupo(UUID grupoId);

	/**
	 * {@code true} se o grupo existe no escritório da execução atual (HU08). Grupo de
	 * outro escritório devolve {@code false}.
	 * <p>
	 * Trava o grupo para leitura até o fim da transação de quem chama (HU09): enquanto um
	 * usuário é colocado nele, o grupo não pode ser excluído. Chame dentro da transação que
	 * grava o usuário.
	 */
	boolean grupoExiste(UUID grupoId);

	/**
	 * {@code true} se o grupo é o Proprietário do escritório da execução atual (HU10). Esse
	 * grupo é reservado ao dono: ninguém mais é colocado nele. Grupo inexistente ou de outro
	 * escritório devolve {@code false}.
	 */
	boolean ehGrupoProprietario(UUID grupoId);

	/**
	 * Permissões efetivas ({@code RECURSO_ACAO}) do usuário no escritório da execução (RN06,
	 * HU30): as do grupo, mais as concedidas, menos as revogadas individualmente. No grupo
	 * Proprietário, o catálogo inteiro (RN04). Viram a claim {@code permissoes} do token.
	 */
	Set<String> permissoesEfetivas(UUID grupoId, UUID usuarioId);

	/** As permissões do grupo do usuário, as exceções individuais e as efetivas (HU30). */
	PermissoesDoUsuario permissoesDoUsuario(UUID grupoId, UUID usuarioId);

	/**
	 * Substitui as permissões individuais do usuário (HU30, RF07): concedidas e revogadas, cada
	 * uma o conjunto inteiro. Quem chama confere que o usuário existe no escritório, não é o
	 * proprietário e está travado até o fim da transação. Publica
	 * {@link PermissoesIndividuaisAlteradasEvent} se algo mudar.
	 *
	 * @param doExecutor as autoridades de quem altera: só concede ou revoga o que ele tem
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se uma lista faltar, uma permissão não existir ou aparecer nas duas
	 * @throws br.com.juridora.compartilhado.excecao.AcessoNegadoException se uma permissão alterada faltar a quem altera
	 */
	PermissoesDoUsuario definirPermissoesIndividuais(UUID grupoId, UUID usuarioId, Collection<String> concedidas,
			Collection<String> revogadas, Collection<String> doExecutor);

}
