package br.com.juridora.atividade.aplicacao.casodeuso;

import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import org.springframework.stereotype.Component;

/**
 * Confere, pela API da identidade, que os membros novos de uma equipe existem no escritório e
 * estão ativos (HU28). Quem já era membro não é conferido de novo: continua, mesmo desativado.
 */
@Component
class ConferenciaDosMembros {

	private final IdentidadeApi identidadeApi;

	ConferenciaDosMembros(IdentidadeApi identidadeApi) {
		this.identidadeApi = identidadeApi;
	}

	/**
	 * @param pedidos   os membros pedidos ({@code null} e itens vazios ficam para a validação do agregado)
	 * @param atuais    os membros que a equipe já tem
	 * @throws MembroNaoVinculavelException se um membro novo não existir no escritório ou estiver desativado
	 */
	void conferirNovos(Collection<UUID> pedidos, Set<UUID> atuais) {
		if (pedidos == null) {
			return;
		}
		Set<UUID> novos = new HashSet<>();
		pedidos.stream().filter(Objects::nonNull).forEach(novos::add);
		novos.removeAll(atuais);
		if (novos.isEmpty()) {
			return;
		}
		Map<UUID, UsuarioResumo> encontrados = identidadeApi.usuarios(novos).stream()
				.collect(Collectors.toMap(UsuarioResumo::id, Function.identity()));
		novos.stream().sorted().forEach(id -> {
			UsuarioResumo usuario = encontrados.get(id);
			if (usuario == null) {
				throw MembroNaoVinculavelException.inexistente(id);
			}
			if (!usuario.ativo()) {
				throw MembroNaoVinculavelException.desativado(id);
			}
		});
	}

}
