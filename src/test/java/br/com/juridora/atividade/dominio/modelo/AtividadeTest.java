package br.com.juridora.atividade.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;

/** HU18: regras do agregado {@link Atividade} (RF18). */
class AtividadeTest {

	private static final UUID CRIADOR = UUID.randomUUID();
	private static final LocalDate PRAZO = LocalDate.of(2026, 12, 5);

	@Test
	void nasceAFazerComQuemCriouComoResponsavelETextosSemEspacos() {
		UUID cliente = UUID.randomUUID();

		Atividade atividade = new Atividade("  Protocolar contestação  ", "  ", " Petição ", Prioridade.ALTA, PRAZO,
				cliente, null, CRIADOR);

		assertThat(atividade.getStatus()).isEqualTo(StatusAtividade.A_FAZER);
		assertThat(atividade.getStatusAnterior()).isNull();
		assertThat(atividade.getResponsavelId()).isEqualTo(CRIADOR);
		assertThat(atividade.getTitulo()).isEqualTo("Protocolar contestação");
		assertThat(atividade.getDescricao()).isNull();
		assertThat(atividade.getTipo()).isEqualTo("Petição");
		assertThat(atividade.getClienteId()).isEqualTo(cliente);
		assertThat(atividade.getProcessoId()).isNull();
	}

	@Test
	void semVinculoEPermitido() {
		Atividade atividade = new Atividade("Reunião interna", null, null, Prioridade.BAIXA, null, null, null,
				CRIADOR);

		assertThat(atividade.getClienteId()).isNull();
		assertThat(atividade.getProcessoId()).isNull();
		assertThat(atividade.getPrazo()).isNull();
	}

	@Test
	void tituloVazioOuLongoEPrioridadeAusenteSaoRecusados() {
		assertThatThrownBy(() -> nova(" ", Prioridade.MEDIA)).isInstanceOf(ValidacaoException.class)
				.hasMessage("O título da atividade é obrigatório.");
		assertThatThrownBy(() -> nova(null, Prioridade.MEDIA)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> nova("x".repeat(Atividade.TAMANHO_TITULO + 1), Prioridade.MEDIA))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> nova("Título", null)).isInstanceOf(ValidacaoException.class)
				.hasMessageContaining("prioridade");
		assertThatThrownBy(() -> new Atividade("Título", "x".repeat(Atividade.TAMANHO_DESCRICAO + 1), null,
				Prioridade.MEDIA, null, null, null, CRIADOR)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Atividade("Título", null, "x".repeat(Atividade.TAMANHO_TIPO + 1),
				Prioridade.MEDIA, null, null, null, CRIADOR)).isInstanceOf(ValidacaoException.class);
	}

	@Test
	void alteraTudoMenosStatusEResponsavelEDizSeMudou() {
		UUID processo = UUID.randomUUID();
		Atividade atividade = new Atividade("Petição", null, null, Prioridade.MEDIA, PRAZO, UUID.randomUUID(),
				processo, CRIADOR);

		assertThat(atividade.alterar(" Petição ", "", null, Prioridade.MEDIA, PRAZO, atividade.getClienteId(),
				processo)).isFalse();
		assertThat(atividade.alterar("Petição inicial", "Com documentos", "Petição", Prioridade.ALTA, null, null,
				processo)).isTrue();

		assertThat(atividade.getTitulo()).isEqualTo("Petição inicial");
		assertThat(atividade.getPrioridade()).isEqualTo(Prioridade.ALTA);
		assertThat(atividade.getPrazo()).isNull();
		assertThat(atividade.getClienteId()).isNull();
		assertThat(atividade.getStatus()).isEqualTo(StatusAtividade.A_FAZER);
		assertThat(atividade.getResponsavelId()).isEqualTo(CRIADOR);
	}

	@Test
	void alteracaoInvalidaNaoMudaNada() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);

		assertThatThrownBy(() -> atividade.alterar("Nova", null, "x".repeat(Atividade.TAMANHO_TIPO + 1),
				Prioridade.ALTA, null, null, null)).isInstanceOf(ValidacaoException.class);

		assertThat(atividade.getTitulo()).isEqualTo("Petição");
		assertThat(atividade.getPrioridade()).isEqualTo(Prioridade.MEDIA);
	}

	// ------------------------------------------------------------ delegação (HU19)

	@Test
	void delegaSemMudarOStatusEDizSeMudou() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);
		UUID helena = UUID.randomUUID();

		assertThat(atividade.delegar(CRIADOR)).isFalse();
		assertThat(atividade.delegar(helena)).isTrue();
		assertThat(atividade.delegar(helena)).isFalse();

		assertThat(atividade.getResponsavelId()).isEqualTo(helena);
		assertThat(atividade.getStatus()).isEqualTo(StatusAtividade.A_FAZER);
	}

	@Test
	void atividadeConcluidaOuCanceladaNaoEDelegada() {
		for (StatusAtividade finalizada : new StatusAtividade[] { StatusAtividade.CONCLUIDA,
				StatusAtividade.CANCELADA }) {
			Atividade atividade = nova("Petição", Prioridade.MEDIA);
			org.springframework.test.util.ReflectionTestUtils.setField(atividade, "status", finalizada);

			assertThatThrownBy(() -> atividade.delegar(UUID.randomUUID()))
					.isInstanceOf(AtividadeFinalizadaException.class);
			assertThat(atividade.getResponsavelId()).isEqualTo(CRIADOR);
		}
	}

	private static Atividade nova(String titulo, Prioridade prioridade) {
		return new Atividade(titulo, null, null, prioridade, null, null, null, CRIADOR);
	}

}
