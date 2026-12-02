package br.com.juridora.autorizacao;

import java.util.List;
import java.util.UUID;

/**
 * Permissões de um usuário (HU30, RN06), todas pelo código {@code RECURSO_ACAO} e na ordem do
 * catálogo: as do grupo, as exceções individuais e as efetivas (grupo + concedidas − revogadas).
 */
public record PermissoesDoUsuario(UUID usuarioId, UUID grupoId, List<String> doGrupo, List<String> concedidas,
		List<String> revogadas, List<String> efetivas) {

	public PermissoesDoUsuario {
		doGrupo = List.copyOf(doGrupo);
		concedidas = List.copyOf(concedidas);
		revogadas = List.copyOf(revogadas);
		efetivas = List.copyOf(efetivas);
	}

}
