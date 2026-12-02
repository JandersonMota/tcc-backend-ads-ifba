package br.com.juridora.autorizacao.dominio.servico;

import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;

import br.com.juridora.autorizacao.dominio.modelo.Grupo;
import br.com.juridora.autorizacao.dominio.modelo.PermissaoIndividual;
import br.com.juridora.autorizacao.dominio.modelo.Permissao;

/**
 * Serviço de domínio das permissões efetivas de um usuário (RN06, HU30): as do grupo, mais as
 * concedidas, menos as revogadas. O grupo Proprietário tem sempre o catálogo inteiro (RN04): as
 * exceções individuais não valem para ele.
 */
public final class PermissoesEfetivas {

	private PermissoesEfetivas() {
	}

	/**
	 * @param grupo       o grupo do usuário; {@code null} se não for encontrado (nenhuma permissão de grupo)
	 * @param individuais as exceções do usuário
	 */
	public static Set<Permissao> calcular(Grupo grupo, Collection<PermissaoIndividual> individuais) {
		if (grupo != null && grupo.ehProprietario()) {
			return grupo.getPermissoes();
		}
		Set<Permissao> efetivas = EnumSet.noneOf(Permissao.class);
		if (grupo != null) {
			efetivas.addAll(grupo.getPermissoes());
		}
		for (PermissaoIndividual individual : individuais) {
			if (individual.ehConcedida()) {
				efetivas.add(individual.getPermissao());
			}
		}
		for (PermissaoIndividual individual : individuais) {
			if (!individual.ehConcedida()) {
				efetivas.remove(individual.getPermissao());
			}
		}
		return Set.copyOf(efetivas);
	}

}
