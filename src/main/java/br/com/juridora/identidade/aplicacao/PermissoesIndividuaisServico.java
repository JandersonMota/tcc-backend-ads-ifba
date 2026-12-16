package br.com.juridora.identidade.aplicacao;

import java.util.Collection;
import java.util.UUID;

import br.com.juridora.autorizacao.AutorizacaoApi;
import br.com.juridora.autorizacao.PermissoesDoUsuario;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.dominio.PermissoesDoProprietarioException;
import br.com.juridora.identidade.dominio.Usuario;
import br.com.juridora.identidade.dominio.UsuarioNaoEncontradoException;
import br.com.juridora.identidade.dominio.UsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Permissões individuais de um usuário (HU30, RF07, RN06), por quem tem
 * {@code USUARIO_PERMISSOES_CONFIGURAR} (exigido na rota). A identidade confere o usuário (existe no escritório, não é o proprietário) e a
 * autorização, dona das permissões, grava as exceções: a {@code autorizacao} nunca depende da
 * {@code identidade}. Vale no próximo login do usuário (decisão do autor em 02/12/2026).
 */
@Service
public class PermissoesIndividuaisServico {

	private final UsuarioRepositorio usuarios;

	private final AutorizacaoApi autorizacaoApi;

	private final TenantContext tenantContext;

	PermissoesIndividuaisServico(UsuarioRepositorio usuarios, AutorizacaoApi autorizacaoApi,
			TenantContext tenantContext) {
		this.usuarios = usuarios;
		this.autorizacaoApi = autorizacaoApi;
		this.tenantContext = tenantContext;
	}

	/** @throws UsuarioNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public PermissoesDoUsuario consultar(UUID usuarioId) {
		Usuario usuario = usuarios.buscar(usuarioId).orElseThrow(UsuarioNaoEncontradoException::new);
		return autorizacaoApi.permissoesDoUsuario(usuario.getGrupoId(), usuarioId);
	}

	/**
	 * Substitui as concedidas e as revogadas. O usuário fica travado ({@code FOR UPDATE}): duas
	 * substituições para ele não se cruzam.
	 *
	 * @throws UsuarioNaoEncontradoException se não existir ou for de outro escritório
	 * @param doExecutor as autoridades de quem altera: só concede ou revoga o que ele tem
	 * @throws PermissoesDoProprietarioException se for o proprietário (RN04)
	 * @throws AutoAlteracaoDePermissoesException se for o próprio usuário de quem executa
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se as listas forem inválidas
	 * @throws br.com.juridora.compartilhado.excecao.AcessoNegadoException se uma permissão alterada faltar a quem altera
	 */
	@Transactional
	public PermissoesDoUsuario definir(UUID usuarioId, Collection<String> concedidas, Collection<String> revogadas,
			Collection<String> doExecutor) {
		Usuario usuario = usuarios.buscarParaAlterar(usuarioId).orElseThrow(UsuarioNaoEncontradoException::new);
		if (usuario.isProprietario()) {
			throw new PermissoesDoProprietarioException();
		}
		if (usuarioId.equals(tenantContext.usuarioAtual())) {
			throw new AutoAlteracaoDePermissoesException();
		}
		return autorizacaoApi.definirPermissoesIndividuais(usuario.getGrupoId(), usuarioId, concedidas, revogadas,
				doExecutor);
	}

}
