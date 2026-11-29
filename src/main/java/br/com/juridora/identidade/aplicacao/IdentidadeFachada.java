package br.com.juridora.identidade.aplicacao;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import br.com.juridora.identidade.dominio.UsuarioRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementa a {@link IdentidadeApi} (HU15) sobre a porta de persistência dos usuários. */
@Service
class IdentidadeFachada implements IdentidadeApi {

	private final UsuarioRepositorio usuarios;

	IdentidadeFachada(UsuarioRepositorio usuarios) {
		this.usuarios = usuarios;
	}

	@Override
	@Transactional(readOnly = true)
	public List<UsuarioResumo> usuarios(Collection<UUID> usuarioIds) {
		if (usuarioIds.isEmpty()) {
			return List.of();
		}
		return usuarios.buscarTodos(usuarioIds).stream()
				.map(usuario -> new UsuarioResumo(usuario.getId(), usuario.getNome(), usuario.getEmail().valor(),
						usuario.isAtivo()))
				.sorted(Comparator.comparing(UsuarioResumo::nome, String.CASE_INSENSITIVE_ORDER)
						.thenComparing(UsuarioResumo::id))
				.toList();
	}

}
