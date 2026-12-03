package br.com.juridora.portabilidade.dominio;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import org.junit.jupiter.api.Test;

class SolicitacaoDePortabilidadeTest {

	private static final Instant AGORA = Instant.parse("2026-12-03T12:00:00Z");

	@Test
	void backupLevaTodosOsConjuntosEmJson() {
		SolicitacaoDePortabilidade backup = SolicitacaoDePortabilidade.backup();

		assertThat(backup.getTipo()).isEqualTo(TipoSolicitacao.BACKUP);
		assertThat(backup.getFormato()).isEqualTo(FormatoDosDados.JSON);
		assertThat(backup.getConjuntos()).containsExactly(ConjuntoDeDados.values());
		assertThat(backup.getStatus()).isEqualTo(StatusSolicitacao.PENDENTE);
	}

	@Test
	void exportacaoGuardaOsConjuntosSemRepetirNaOrdemDoCatalogo() {
		SolicitacaoDePortabilidade exportacao = SolicitacaoDePortabilidade.exportacao(
				List.of(ConjuntoDeDados.FINANCEIRO, ConjuntoDeDados.CLIENTES, ConjuntoDeDados.FINANCEIRO),
				FormatoDosDados.CSV);

		assertThat(exportacao.getTipo()).isEqualTo(TipoSolicitacao.EXPORTACAO);
		assertThat(exportacao.getConjuntos()).containsExactly(ConjuntoDeDados.CLIENTES, ConjuntoDeDados.FINANCEIRO);

		assertThatThrownBy(() -> SolicitacaoDePortabilidade.exportacao(List.of(), FormatoDosDados.CSV))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> SolicitacaoDePortabilidade.exportacao(Arrays.asList(ConjuntoDeDados.CLIENTES, null),
				FormatoDosDados.CSV)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> SolicitacaoDePortabilidade.exportacao(List.of(ConjuntoDeDados.CLIENTES), null))
				.isInstanceOf(ValidacaoException.class);
	}

	@Test
	void concluidaFicaDisponivelSeteDiasEDepoisExpira() {
		SolicitacaoDePortabilidade solicitacao = SolicitacaoDePortabilidade.backup();
		assertThat(solicitacao.iniciar(AGORA)).isTrue();
		assertThat(solicitacao.iniciar(AGORA)).isFalse();
		assertThat(solicitacao.getStatus().emAndamento()).isTrue();

		solicitacao.concluir("tenant/arquivo", 123, "a".repeat(64), AGORA);

		assertThat(solicitacao.getStatus()).isEqualTo(StatusSolicitacao.CONCLUIDA);
		assertThat(solicitacao.getExpiraEm()).isEqualTo(AGORA.plus(SolicitacaoDePortabilidade.VALIDADE_DO_ARQUIVO));
		assertThat(solicitacao.disponivel(AGORA.plusSeconds(6 * 86400))).isTrue();
		assertThat(solicitacao.expirada(AGORA.plusSeconds(6 * 86400))).isFalse();
		assertThat(solicitacao.disponivel(solicitacao.getExpiraEm())).isFalse();
		assertThat(solicitacao.expirada(solicitacao.getExpiraEm())).isTrue();
	}

	@Test
	void falhaGuardaMensagemGenericaESoVaiDoAndamento() {
		SolicitacaoDePortabilidade solicitacao = SolicitacaoDePortabilidade.backup();
		assertThatThrownBy(() -> solicitacao.falhar(AGORA)).isInstanceOf(IllegalStateException.class);
		assertThatThrownBy(() -> solicitacao.concluir("c", 1, "a".repeat(64), AGORA))
				.isInstanceOf(IllegalStateException.class);

		solicitacao.iniciar(AGORA);
		solicitacao.falhar(AGORA);

		assertThat(solicitacao.getStatus()).isEqualTo(StatusSolicitacao.FALHOU);
		assertThat(solicitacao.getErro()).isEqualTo(SolicitacaoDePortabilidade.ERRO_NA_GERACAO);
		assertThat(solicitacao.disponivel(AGORA)).isFalse();
		assertThat(solicitacao.expirada(AGORA)).isFalse();
	}

}
