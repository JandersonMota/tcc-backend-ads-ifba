package br.com.juridora.autorizacao.dominio.servico;

import static br.com.juridora.autorizacao.dominio.modelo.TipoPermissaoIndividual.CONCEDIDA;
import static br.com.juridora.autorizacao.dominio.modelo.TipoPermissaoIndividual.REVOGADA;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.autorizacao.dominio.modelo.Grupo;
import br.com.juridora.autorizacao.dominio.modelo.GrupoPadrao;
import br.com.juridora.autorizacao.dominio.modelo.Permissao;
import br.com.juridora.autorizacao.dominio.modelo.PermissaoIndividual;
import org.junit.jupiter.api.Test;

/** HU30: permissões efetivas = grupo + concedidas − revogadas (RN06). */
class PermissoesEfetivasTest {

	private static final UUID USUARIO = UUID.randomUUID();

	@Test
	void somaAsConcedidasETiraAsRevogadas() {
		Grupo usuario = Grupo.padrao(GrupoPadrao.USUARIO);

		Set<Permissao> efetivas = PermissoesEfetivas.calcular(usuario, List.of(
				new PermissaoIndividual(USUARIO, Permissao.FINANCEIRO_VISUALIZAR, CONCEDIDA),
				new PermissaoIndividual(USUARIO, Permissao.ATIVIDADE_EDITAR, REVOGADA)));

		Set<Permissao> esperadas = EnumSet.copyOf(GrupoPadrao.USUARIO.permissoes());
		esperadas.add(Permissao.FINANCEIRO_VISUALIZAR);
		esperadas.remove(Permissao.ATIVIDADE_EDITAR);
		assertThat(efetivas).isEqualTo(esperadas);
	}

	@Test
	void redundantesNaoMudamNada() {
		Grupo usuario = Grupo.padrao(GrupoPadrao.USUARIO);

		Set<Permissao> efetivas = PermissoesEfetivas.calcular(usuario, List.of(
				new PermissaoIndividual(USUARIO, Permissao.CLIENTE_VISUALIZAR, CONCEDIDA),
				new PermissaoIndividual(USUARIO, Permissao.FINANCEIRO_EXCLUIR, REVOGADA)));

		assertThat(efetivas).isEqualTo(GrupoPadrao.USUARIO.permissoes());
	}

	@Test
	void grupoProprietarioTemSempreOCatalogoInteiro() {
		Grupo proprietario = Grupo.padrao(GrupoPadrao.PROPRIETARIO);

		Set<Permissao> efetivas = PermissoesEfetivas.calcular(proprietario,
				List.of(new PermissaoIndividual(USUARIO, Permissao.AUDITORIA_VISUALIZAR, REVOGADA)));

		assertThat(efetivas).containsExactlyInAnyOrder(Permissao.values());
	}

	@Test
	void semGrupoFicamSoAsConcedidas() {
		assertThat(PermissoesEfetivas.calcular(null,
				List.of(new PermissaoIndividual(USUARIO, Permissao.CLIENTE_VISUALIZAR, CONCEDIDA))))
				.containsExactly(Permissao.CLIENTE_VISUALIZAR);
	}

}
