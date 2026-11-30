package br.com.juridora.atividade.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.Test;

/** HU21: padrões do filtro da lista de atividades. */
class FiltroAtividadesTest {

	@Test
	void semStatusFicamSoAsPendentesESemPrioridadeTodas() {
		FiltroAtividades filtro = new FiltroAtividades(null, null, null, Set.of(), null);

		assertThat(filtro.status()).containsExactlyInAnyOrder(StatusAtividade.A_FAZER, StatusAtividade.EM_ANDAMENTO,
				StatusAtividade.REFAZER, StatusAtividade.BLOQUEADA);
		assertThat(filtro.prioridades()).isEmpty();
		assertThat(new FiltroAtividades(null, null).status()).isEqualTo(FiltroAtividades.PENDENTES);
	}

	@Test
	void statusInformadosSubstituemOPadrao() {
		FiltroAtividades filtro = new FiltroAtividades(null, null, null, Set.of(StatusAtividade.CONCLUIDA),
				Set.of(Prioridade.ALTA));

		assertThat(filtro.status()).containsExactly(StatusAtividade.CONCLUIDA);
		assertThat(filtro.prioridades()).containsExactly(Prioridade.ALTA);
	}

}
