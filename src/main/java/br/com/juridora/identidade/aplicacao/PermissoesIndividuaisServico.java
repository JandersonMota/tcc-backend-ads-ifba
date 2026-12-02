package br.com.juridora.identidade.aplicacao;

import java.util.Collection;
import java.util.UUID;

import br.com.juridora.autorizacao.AutorizacaoApi;
import br.com.juridora.autorizacao.PermissoesDoUsuario;
import br.com.juridora.identidade.dominio.PermissoesDoProprietarioException;
import br.com.juridora.identidade.dominio.Usuario;
import br.com.juridora.identidade.dominio.UsuarioNaoEncontradoException;
import br.com.juridora.identidade.dominio.UsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Permissões individuais de um usuário (HU30, RF07, RN06), só pelo proprietário (exigido na
 * rota). A identidade confere o usuário (existe no escritório, não é o proprietário) e a
 * autorização, dona das permissões, grava as exceções: a {@code autorizacao} nunca depende da
 * {@code identidade}. Vale no próximo login do usuário (decisão do autor em 02/12/2026).
 */
@Service
public class PermissoesIndividuaisServico {

	private final UsuarioRepositorio usuarios;

	private final AutorizacaoApi autorizacaoApi;

	PermissoesIndividuaisServico(UsuarioRepositorio usuarios, AutorizacaoApi autorizacaoApi) {
		this.usuarios = usuarios;
		this.autorizacaoApi = autorizacaoApi;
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
	 * @throws PermissoesDoProprietarioException se for o proprietário (RN04)
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se as listas forem inválidas
	 */
	@Transactional
	public PermissoesDoUsuario definir(UUID usuarioId, Collection<String> concedidas, Collection<String> revogadas) {
		Usuario usuario = usuarios.buscarParaAlterar(usuarioId).orElseThrow(UsuarioNaoEncontradoException::new);
		if (usuario.isProprietario()) {
			throw new PermissoesDoProprietarioException();
		}
		return autorizacaoApi.definirPermissoesIndividuais(usuario.getGrupoId(), usuarioId, concedidas, revogadas);
	}

}
