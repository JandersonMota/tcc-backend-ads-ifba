package br.com.juridora.autorizacao.adaptador.saida.persistencia;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import br.com.juridora.autorizacao.dominio.modelo.PermissaoIndividual;
import br.com.juridora.autorizacao.dominio.repositorio.PermissaoIndividualRepositorio;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link PermissaoIndividualRepositorio} (HU30). A substituição apaga e
 * grava de novo; quem chama trava o usuário antes, para duas substituições não se cruzarem.
 */
@Repository
class JpaPermissaoIndividualRepositorio implements PermissaoIndividualRepositorio {

	private final SpringPermissaoIndividualRepositorio spring;

	JpaPermissaoIndividualRepositorio(SpringPermissaoIndividualRepositorio spring) {
		this.spring = spring;
	}

	@Override
	public List<PermissaoIndividual> doUsuario(UUID usuarioId) {
		return spring.findByUsuarioId(usuarioId);
	}

	@Override
	public void substituir(UUID usuarioId, Collection<PermissaoIndividual> novas) {
		spring.removerDoUsuario(usuarioId);
		spring.saveAllAndFlush(novas);
	}

}
