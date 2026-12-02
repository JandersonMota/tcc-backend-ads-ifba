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

	// ------------------------------------------------------------- equipes (HU28)

	@Test
	void delegadaSoAEquipeFicaNaFilaEUmMembroAAssume() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);
		UUID equipe = UUID.randomUUID();
		UUID helena = UUID.randomUUID();

		assertThat(atividade.delegar(null, equipe)).isTrue();
		assertThat(atividade.naFilaDaEquipe()).isTrue();
		assertThat(atividade.getResponsavelId()).isNull();
		assertThat(atividade.delegar(null, equipe)).isFalse();

		assertThat(atividade.assumir(helena)).isTrue();
		assertThat(atividade.assumir(helena)).isFalse();
		assertThat(atividade.getResponsavelId()).isEqualTo(helena);
		assertThat(atividade.getEquipeId()).isEqualTo(equipe);
		assertThat(atividade.naFilaDaEquipe()).isFalse();
		assertThat(atividade.getStatus()).isEqualTo(StatusAtividade.A_FAZER);
	}

	@Test
	void naoAssumeForaDeEquipeNemAJaAssumidaPorOutro() {
		Atividade semEquipe = nova("Petição", Prioridade.MEDIA);
		assertThatThrownBy(() -> semEquipe.assumir(UUID.randomUUID()))
				.isInstanceOf(AtividadeNaoAssumivelException.class).hasMessageContaining("equipe");

		Atividade assumida = nova("Petição", Prioridade.MEDIA);
		UUID helena = UUID.randomUUID();
		assumida.delegar(helena, UUID.randomUUID());
		assertThatThrownBy(() -> assumida.assumir(UUID.randomUUID()))
				.isInstanceOf(AtividadeNaoAssumivelException.class).hasMessageContaining("responsável");
		assertThat(assumida.getResponsavelId()).isEqualTo(helena);
	}

	@Test
	void finalizadaNaFilaNaoEAssumida() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);
		atividade.delegar(null, UUID.randomUUID());
		atividade.aplicar(AcaoDeStatus.CANCELAR);

		assertThatThrownBy(() -> atividade.assumir(UUID.randomUUID()))
				.isInstanceOf(AtividadeFinalizadaException.class).hasMessageContaining("assumida");
	}

	@Test
	void delegarSoAoUsuarioTiraDaEquipe() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);
		atividade.delegar(CRIADOR, UUID.randomUUID());

		assertThat(atividade.delegar(CRIADOR)).isTrue();
		assertThat(atividade.getEquipeId()).isNull();
		assertThatThrownBy(() -> atividade.delegar(null, null)).isInstanceOf(ValidacaoException.class);
	}

	// ---------------------------------------------------------- comentários (HU29)

	@Test
	void comentaEmQualquerStatusComTextoSemEspacos() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);
		UUID id = UUID.randomUUID();
		org.springframework.test.util.ReflectionTestUtils.setField(atividade, "id", id);
		atividade.aplicar(AcaoDeStatus.CANCELAR);

		ComentarioAtividade comentario = atividade.comentar("  Cliente enviou os documentos.  ");

		assertThat(comentario.getAtividadeId()).isEqualTo(id);
		assertThat(comentario.getTexto()).isEqualTo("Cliente enviou os documentos.");
	}

	@Test
	void comentarioVazioOuLongoERecusado() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);
		org.springframework.test.util.ReflectionTestUtils.setField(atividade, "id", UUID.randomUUID());

		assertThatThrownBy(() -> atividade.comentar("  ")).isInstanceOf(ValidacaoException.class)
				.hasMessage("O texto do comentário é obrigatório.");
		assertThatThrownBy(() -> atividade.comentar(null)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> atividade.comentar("x".repeat(ComentarioAtividade.TAMANHO_TEXTO + 1)))
				.isInstanceOf(ValidacaoException.class);
	}

	// --------------------------------------------------------------- status (HU20, RN15)

	@Test
	void fluxoPrincipalComReaberturaERetomada() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);

		assertThat(atividade.aplicar(AcaoDeStatus.INICIAR)).isTrue();
		assertThat(atividade.aplicar(AcaoDeStatus.CONCLUIR)).isTrue();
		assertThat(atividade.getStatus()).isEqualTo(StatusAtividade.CONCLUIDA);
		assertThat(atividade.aplicar(AcaoDeStatus.REABRIR)).isTrue();
		assertThat(atividade.getStatus()).isEqualTo(StatusAtividade.REFAZER);
		assertThat(atividade.aplicar(AcaoDeStatus.RETOMAR)).isTrue();
		assertThat(atividade.getStatus()).isEqualTo(StatusAtividade.EM_ANDAMENTO);
	}

	@Test
	void desbloquearVoltaExatamenteAoStatusAnterior() {
		for (AcaoDeStatus ate : new AcaoDeStatus[] { null, AcaoDeStatus.INICIAR, AcaoDeStatus.REABRIR }) {
			Atividade atividade = nova("Petição", Prioridade.MEDIA);
			if (ate == AcaoDeStatus.REABRIR) {
				atividade.aplicar(AcaoDeStatus.INICIAR);
				atividade.aplicar(AcaoDeStatus.CONCLUIR);
			}
			if (ate != null) {
				atividade.aplicar(ate);
			}
			StatusAtividade antes = atividade.getStatus();

			assertThat(atividade.aplicar(AcaoDeStatus.BLOQUEAR)).isTrue();
			assertThat(atividade.getStatusAnterior()).isEqualTo(antes);
			assertThat(atividade.aplicar(AcaoDeStatus.BLOQUEAR)).isFalse();
			assertThat(atividade.getStatusAnterior()).isEqualTo(antes);
			assertThat(atividade.aplicar(AcaoDeStatus.DESBLOQUEAR)).isTrue();

			assertThat(atividade.getStatus()).isEqualTo(antes);
			assertThat(atividade.getStatusAnterior()).isNull();
		}
	}

	@Test
	void canceladaEFinalEAcaoRepetidaNaoMudaNada() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);
		atividade.aplicar(AcaoDeStatus.BLOQUEAR);

		assertThat(atividade.aplicar(AcaoDeStatus.CANCELAR)).isTrue();
		assertThat(atividade.getStatusAnterior()).isNull();
		assertThat(atividade.aplicar(AcaoDeStatus.CANCELAR)).isFalse();
		for (AcaoDeStatus acao : new AcaoDeStatus[] { AcaoDeStatus.INICIAR, AcaoDeStatus.RETOMAR,
				AcaoDeStatus.REABRIR, AcaoDeStatus.BLOQUEAR, AcaoDeStatus.DESBLOQUEAR, AcaoDeStatus.CONCLUIR }) {
			assertThatThrownBy(() -> atividade.aplicar(acao)).as(acao.verbo())
					.isInstanceOf(TransicaoDeStatusInvalidaException.class)
					.hasMessageContaining("CANCELADA");
		}
		assertThat(atividade.getStatus()).isEqualTo(StatusAtividade.CANCELADA);
	}

	@Test
	void transicoesForaDoFluxoSaoRecusadas() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);

		assertThatThrownBy(() -> atividade.aplicar(AcaoDeStatus.CONCLUIR))
				.isInstanceOf(TransicaoDeStatusInvalidaException.class)
				.hasMessage("Não é possível concluir uma atividade com status A_FAZER.");
		assertThatThrownBy(() -> atividade.aplicar(AcaoDeStatus.REABRIR))
				.isInstanceOf(TransicaoDeStatusInvalidaException.class);
		assertThatThrownBy(() -> atividade.aplicar(AcaoDeStatus.RETOMAR))
				.isInstanceOf(TransicaoDeStatusInvalidaException.class);
		assertThatThrownBy(() -> atividade.aplicar(AcaoDeStatus.DESBLOQUEAR))
				.isInstanceOf(TransicaoDeStatusInvalidaException.class);
		atividade.aplicar(AcaoDeStatus.INICIAR);
		atividade.aplicar(AcaoDeStatus.CONCLUIR);
		assertThat(atividade.aplicar(AcaoDeStatus.CONCLUIR)).isFalse();
		assertThatThrownBy(() -> atividade.aplicar(AcaoDeStatus.BLOQUEAR))
				.isInstanceOf(TransicaoDeStatusInvalidaException.class);
		assertThatThrownBy(() -> atividade.aplicar(AcaoDeStatus.CANCELAR))
				.isInstanceOf(TransicaoDeStatusInvalidaException.class);
	}

	@Test
	void concluidaOuCanceladaNaoEEditadaEReabertaVolta() {
		Atividade atividade = nova("Petição", Prioridade.MEDIA);
		atividade.aplicar(AcaoDeStatus.INICIAR);
		atividade.aplicar(AcaoDeStatus.CONCLUIR);

		assertThatThrownBy(() -> atividade.alterar("Petição", null, null, Prioridade.MEDIA, null, null, null))
				.isInstanceOf(AtividadeFinalizadaException.class).hasMessageContaining("Reabra");
		atividade.aplicar(AcaoDeStatus.REABRIR);
		assertThat(atividade.alterar("Petição revisada", null, null, Prioridade.MEDIA, null, null, null)).isTrue();
	}

	private static Atividade nova(String titulo, Prioridade prioridade) {
		return new Atividade(titulo, null, null, prioridade, null, null, null, CRIADOR);
	}

}
