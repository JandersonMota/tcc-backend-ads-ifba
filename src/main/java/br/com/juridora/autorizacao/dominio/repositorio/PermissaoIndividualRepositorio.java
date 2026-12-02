package br.com.juridora.autorizacao.dominio.repositorio;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

import br.com.juridora.autorizacao.dominio.modelo.PermissaoIndividual;

/** Porta de persistência das permissões individuais (HU30), sempre no tenant da execução. */
public interface PermissaoIndividualRepositorio {

	/** As exceções do usuário; vazio se não houver (ou se ele for de outro escritório). */
	List<PermissaoIndividual> doUsuario(UUID usuarioId);

	/** Substitui todas as exceções do usuário pelas informadas (vazio retira todas). */
	void substituir(UUID usuarioId, Collection<PermissaoIndividual> novas);

}
