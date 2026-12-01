package br.com.juridora.processo.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** HU27: regras dos prazos (RF16) e das audiências (RF17) conferidas pelo {@link Processo}. */
class PrazosEAudienciasDoProcessoTest {

	private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

	private static final Instant AGORA = Instant.parse("2026-12-01T15:00:00Z");

	private static final UUID RESPONSAVEL = UUID.randomUUID();

	private Processo processo;

	@BeforeEach
	void preparar() {
		processo = new Processo(NumeroCnj.de("0001234-28.2025.8.05.0001"), null, null, null, null, null, null, HOJE);
		ReflectionTestUtils.setField(processo, "id", UUID.randomUUID());
	}

	// ------------------------------------------------------------------ prazos

	@Test
	void prazoNascePendenteComPrioridadeMediaPorPadrao() {
		Prazo prazo = prazo("  Contestação  ", null, HOJE.plusDays(15), null);

		assertThat(prazo.getProcessoId()).isEqualTo(processo.getId());
		assertThat(prazo.getDescricao()).isEqualTo("Contestação");
		assertThat(prazo.getStatus()).isEqualTo(StatusPrazo.PENDENTE);
		assertThat(prazo.getPrioridade()).isEqualTo(PrioridadePrazo.MEDIA);
		assertThat(prazo.getResponsavelId()).isEqualTo(RESPONSAVEL);
	}

	@Test
	void prazoSemDescricaoOuDataFinalOuComInicioDepoisDoFimERecusado() {
		assertThatThrownBy(() -> prazo(" ", null, HOJE, null)).isInstanceOf(ValidacaoException.class)
				.hasMessage("A descrição do prazo é obrigatória.");
		assertThatThrownBy(() -> prazo("Recurso", null, null, null)).isInstanceOf(ValidacaoException.class)
				.hasMessage("A data final do prazo é obrigatória.");
		assertThatThrownBy(() -> prazo("Recurso", HOJE.plusDays(1), HOJE, null)).isInstanceOf(ValidacaoException.class)
				.hasMessageContaining("data inicial");
		assertThatThrownBy(() -> prazo("x".repeat(Prazo.TAMANHO_DESCRICAO + 1), null, HOJE, null))
				.isInstanceOf(ValidacaoException.class);
		assertThat(prazo("Mesmo dia", HOJE, HOJE, PrioridadePrazo.ALTA).getDataInicio()).isEqualTo(HOJE);
	}

	@Test
	void vencidoEPendenteComDataFinalAntesDeHoje() {
		Prazo ontem = prazo("Ontem", null, HOJE.minusDays(1), null);
		Prazo hoje = prazo("Hoje", null, HOJE, null);

		assertThat(ontem.vencido(HOJE)).isTrue();
		assertThat(hoje.vencido(HOJE)).isFalse();
		ReflectionTestUtils.setField(ontem, "id", UUID.randomUUID());
		processo.mudarStatusDoPrazo(ontem.getId(), AcaoDoPrazo.CUMPRIR);
		assertThat(ontem.vencido(HOJE)).isFalse();
	}

	@Test
	void fluxoDeStatusDoPrazo() {
		UUID id = comId(prazo("Recurso", null, HOJE, null));

		assertThat(processo.mudarStatusDoPrazo(id, AcaoDoPrazo.CUMPRIR)).isTrue();
		assertThat(processo.mudarStatusDoPrazo(id, AcaoDoPrazo.CUMPRIR)).isFalse();
		assertThatThrownBy(() -> processo.mudarStatusDoPrazo(id, AcaoDoPrazo.CANCELAR))
				.isInstanceOf(TransicaoDeCompromissoInvalidaException.class)
				.hasMessage("Não é possível cancelar o prazo cumprido.");
		assertThat(processo.mudarStatusDoPrazo(id, AcaoDoPrazo.REABRIR)).isTrue();
		assertThat(processo.prazo(id).getStatus()).isEqualTo(StatusPrazo.PENDENTE);
		assertThat(processo.mudarStatusDoPrazo(id, AcaoDoPrazo.REABRIR)).isFalse();
		assertThat(processo.mudarStatusDoPrazo(id, AcaoDoPrazo.CANCELAR)).isTrue();
		assertThatThrownBy(() -> processo.mudarStatusDoPrazo(id, AcaoDoPrazo.CUMPRIR))
				.isInstanceOf(TransicaoDeCompromissoInvalidaException.class);
	}

	@Test
	void prazoEncerradoNaoEEditado() {
		UUID id = comId(prazo("Recurso", null, HOJE, null));
		processo.mudarStatusDoPrazo(id, AcaoDoPrazo.CUMPRIR);

		assertThatThrownBy(() -> processo.alterarPrazo(id, "Outro", RESPONSAVEL, null, HOJE, null))
				.isInstanceOf(CompromissoFinalizadoException.class).hasMessageContaining("cumprido");
	}

	@Test
	void editarComOsMesmosDadosNaoMudaNada() {
		UUID id = comId(prazo("Recurso", null, HOJE, PrioridadePrazo.ALTA));

		assertThat(processo.alterarPrazo(id, "Recurso", RESPONSAVEL, null, HOJE, PrioridadePrazo.ALTA)).isFalse();
		assertThat(processo.alterarPrazo(id, "Recurso", RESPONSAVEL, null, HOJE.plusDays(2), PrioridadePrazo.ALTA))
				.isTrue();
	}

	@Test
	void processoInativoNaoAgendaNemReabreMasEncerraERemove() {
		UUID pendente = comId(prazo("Pendente", null, HOJE, null));
		UUID cumprido = comId(prazo("Cumprido", null, HOJE, null));
		processo.mudarStatusDoPrazo(cumprido, AcaoDoPrazo.CUMPRIR);
		processo.mudarStatus(StatusProcesso.SUSPENSO);

		assertThatThrownBy(() -> prazo("Novo", null, HOJE, null)).isInstanceOf(ProcessoNaoAtivoException.class)
				.hasMessageContaining("Reative o processo");
		assertThatThrownBy(() -> processo.alterarPrazo(pendente, "Outro", RESPONSAVEL, null, HOJE, null))
				.isInstanceOf(ProcessoNaoAtivoException.class);
		assertThatThrownBy(() -> processo.mudarStatusDoPrazo(cumprido, AcaoDoPrazo.REABRIR))
				.isInstanceOf(ProcessoNaoAtivoException.class);
		assertThat(processo.mudarStatusDoPrazo(pendente, AcaoDoPrazo.CANCELAR)).isTrue();
		assertThat(processo.removerPrazo(cumprido).getDescricao()).isEqualTo("Cumprido");
		assertThat(processo.getPrazos()).hasSize(1);
	}

	@Test
	void prazoDeOutroProcessoNaoEEncontrado() {
		assertThatThrownBy(() -> processo.prazo(UUID.randomUUID())).isInstanceOf(PrazoNaoEncontradoException.class);
		assertThatThrownBy(() -> processo.removerPrazo(UUID.randomUUID()))
				.isInstanceOf(PrazoNaoEncontradoException.class);
	}

	@Test
	void prazosEmOrdemDeDataFinal() {
		comId(prazo("Depois", null, HOJE.plusDays(10), null));
		comId(prazo("Antes", null, HOJE.minusDays(2), null));
		comId(prazo("Meio", null, HOJE, null));

		assertThat(processo.getPrazos()).extracting(Prazo::getDescricao).containsExactly("Antes", "Meio", "Depois");
	}

	// -------------------------------------------------------------- audiências

	@Test
	void audienciaNasceAgendadaComTextosLimpos() {
		Audiencia audiencia = audiencia(AGORA.plusSeconds(3600));

		assertThat(audiencia.getStatus()).isEqualTo(StatusAudiencia.AGENDADA);
		assertThat(audiencia.getLocal()).isEqualTo("Sala 3");
		assertThat(audiencia.getObservacoes()).isNull();
		assertThatThrownBy(() -> processo.agendarAudiencia(null, AGORA, null, RESPONSAVEL, null))
				.isInstanceOf(ValidacaoException.class).hasMessage("O tipo da audiência é obrigatório.");
		assertThatThrownBy(() -> processo.agendarAudiencia(TipoAudiencia.UNA, null, null, RESPONSAVEL, null))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.agendarAudiencia(TipoAudiencia.UNA, AGORA,
				"x".repeat(Audiencia.TAMANHO_LOCAL + 1), RESPONSAVEL, null)).isInstanceOf(ValidacaoException.class);
	}

	@Test
	void soRealizaAudienciaQueJaComecou() {
		UUID futura = comId(audiencia(AGORA.plusSeconds(60)));
		UUID passada = comId(audiencia(AGORA.minusSeconds(60)));

		assertThatThrownBy(() -> processo.mudarStatusDaAudiencia(futura, AcaoDaAudiencia.REALIZAR, AGORA))
				.isInstanceOf(TransicaoDeCompromissoInvalidaException.class).hasMessageContaining("ainda não aconteceu");
		assertThat(processo.mudarStatusDaAudiencia(passada, AcaoDaAudiencia.REALIZAR, AGORA)).isTrue();
		assertThatThrownBy(() -> processo.mudarStatusDaAudiencia(passada, AcaoDaAudiencia.CANCELAR, AGORA))
				.isInstanceOf(TransicaoDeCompromissoInvalidaException.class)
				.hasMessage("Não é possível cancelar a audiência realizada.");
		assertThatThrownBy(() -> processo.alterarAudiencia(passada, TipoAudiencia.UNA, AGORA, null, RESPONSAVEL, null))
				.isInstanceOf(CompromissoFinalizadoException.class);
		assertThat(processo.mudarStatusDaAudiencia(passada, AcaoDaAudiencia.REABRIR, AGORA)).isTrue();
		assertThat(processo.mudarStatusDaAudiencia(futura, AcaoDaAudiencia.CANCELAR, AGORA)).isTrue();
		assertThat(processo.mudarStatusDaAudiencia(futura, AcaoDaAudiencia.CANCELAR, AGORA)).isFalse();
	}

	@Test
	void redesignarEMudarADataDaAgendada() {
		UUID id = comId(audiencia(AGORA));

		assertThat(processo.alterarAudiencia(id, TipoAudiencia.CONCILIACAO, AGORA, "Sala 3", RESPONSAVEL, null))
				.isFalse();
		assertThat(processo.alterarAudiencia(id, TipoAudiencia.CONCILIACAO, AGORA.plusSeconds(86400), "Sala 3",
				RESPONSAVEL, null)).isTrue();
		assertThat(processo.audiencia(id).getDataHora()).isEqualTo(AGORA.plusSeconds(86400));
	}

	@Test
	void processoDesativadoNaoAgendaAudiencia() {
		processo.mudarStatus(StatusProcesso.DESATIVADO);

		assertThatThrownBy(() -> audiencia(AGORA)).isInstanceOf(ProcessoNaoAtivoException.class)
				.hasMessageContaining("desativado");
	}

	private Prazo prazo(String descricao, LocalDate inicio, LocalDate fim, PrioridadePrazo prioridade) {
		return processo.registrarPrazo(descricao, RESPONSAVEL, inicio, fim, prioridade);
	}

	private Audiencia audiencia(Instant dataHora) {
		return processo.agendarAudiencia(TipoAudiencia.CONCILIACAO, dataHora, " Sala 3 ", RESPONSAVEL, "  ");
	}

	private static UUID comId(Object item) {
		UUID id = UUID.randomUUID();
		ReflectionTestUtils.setField(item, "id", id);
		return id;
	}

}
