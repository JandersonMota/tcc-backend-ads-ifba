package br.com.juridora.atividade.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;

/** HU28: regras do agregado {@link Equipe} (RF21). */
class EquipeTest {

	@Test
	void nasceComNomeEDescricaoSemEspacosEOsMembros() {
		UUID helena = UUID.randomUUID();

		Equipe equipe = new Equipe("  Equipe Trabalhista ", "  ", Set.of(helena));

		assertThat(equipe.getNome()).isEqualTo("Equipe Trabalhista");
		assertThat(equipe.getDescricao()).isNull();
		assertThat(equipe.getMembroIds()).containsExactly(helena);
		assertThat(equipe.ehMembro(helena)).isTrue();
		assertThat(equipe.ehMembro(UUID.randomUUID())).isFalse();
		assertThat(equipe.ehMembro(null)).isFalse();
	}

	@Test
	void nomeVazioOuLongoEDescricaoLongaSaoRecusados() {
		assertThatThrownBy(() -> new Equipe(" ", null, Set.of())).isInstanceOf(ValidacaoException.class)
				.hasMessage("O nome da equipe é obrigatório.");
		assertThatThrownBy(() -> new Equipe(null, null, Set.of())).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Equipe("x".repeat(Equipe.TAMANHO_NOME + 1), null, Set.of()))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Equipe("Cível", "x".repeat(Equipe.TAMANHO_DESCRICAO + 1), Set.of()))
				.isInstanceOf(ValidacaoException.class);
	}

	@Test
	void alterarDizSeMudou() {
		Equipe equipe = new Equipe("Cível", "Varas cíveis", Set.of());

		assertThat(equipe.alterar(" Cível ", "Varas cíveis")).isFalse();
		assertThat(equipe.alterar("Cível", null)).isTrue();
		assertThat(equipe.getDescricao()).isNull();
	}

	@Test
	void membrosSaoSubstituidosPeloConjuntoInteiro() {
		UUID helena = UUID.randomUUID();
		UUID joao = UUID.randomUUID();
		Equipe equipe = new Equipe("Cível", null, Set.of(helena));

		assertThat(equipe.definirMembros(Set.of(helena))).isFalse();
		assertThat(equipe.definirMembros(Set.of(joao))).isTrue();
		assertThat(equipe.getMembroIds()).containsExactly(joao);
		assertThat(equipe.definirMembros(Set.of())).isTrue();
		assertThat(equipe.getMembroIds()).isEmpty();
	}

	@Test
	void listaNulaComItemVazioOuAcimaDoMaximoERecusada() {
		Equipe equipe = new Equipe("Cível", null, Set.of());
		Set<UUID> comVazio = new HashSet<>();
		comVazio.add(null);
		Set<UUID> demais = Stream.generate(UUID::randomUUID).limit(Equipe.MAXIMO_MEMBROS + 1)
				.collect(Collectors.toSet());

		assertThatThrownBy(() -> equipe.definirMembros(null)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> equipe.definirMembros(comVazio)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> equipe.definirMembros(demais)).isInstanceOf(ValidacaoException.class)
				.hasMessageContaining(String.valueOf(Equipe.MAXIMO_MEMBROS));
	}

}
