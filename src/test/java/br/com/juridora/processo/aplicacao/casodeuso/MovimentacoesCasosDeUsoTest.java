package br.com.juridora.processo.aplicacao.casodeuso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.processo.DadosMovimentacao;
import br.com.juridora.processo.ProcessoMovimentacaoAlteradaEvent;
import br.com.juridora.processo.ProcessoMovimentacaoRegistradaEvent;
import br.com.juridora.processo.ProcessoMovimentacaoRemovidaEvent;
import br.com.juridora.processo.aplicacao.comando.SalvarMovimentacaoComando;
import br.com.juridora.processo.aplicacao.consulta.DadosDaMovimentacao;
import br.com.juridora.processo.dominio.modelo.Movimentacao;
import br.com.juridora.processo.dominio.modelo.MovimentacaoNaoEncontradaException;
import br.com.juridora.processo.dominio.modelo.NumeroCnj;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoAtivoException;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import br.com.juridora.processo.dominio.repositorio.MovimentacaoRepositorio;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * HU16: casos de uso das movimentações, sem banco, e os eventos para a auditoria (a integração fica
 * no {@code MovimentacoesIT}).
 */
class MovimentacoesCasosDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	/** 29/11/2026 em UTC, mas 23h30 de 28/11 em São Paulo (fuso dos escritórios). */
	private static final Instant AGORA = Instant.parse("2026-11-29T02:30:00Z");

	private final ProcessoRepositorio processos = mock(ProcessoRepositorio.class);
	private final MovimentacaoRepositorio movimentacoes = mock(MovimentacaoRepositorio.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);

	private Processo processo;

	@BeforeEach
	void preparar() {
		processo = new Processo(NumeroCnj.de("0001234-91.2026.8.05.0001"), null, null, null, null, null, null,
				LocalDate.of(2026, 11, 28));
		ReflectionTestUtils.setField(processo, "id", UUID.randomUUID());
		when(processos.buscarParaAlterar(processo.getId())).thenReturn(Optional.of(processo));
		// Como o saveAndFlush: a movimentação nova ganha ID.
		when(movimentacoes.gravar(any())).thenAnswer(chamada -> {
			Movimentacao gravada = chamada.getArgument(0);
			if (gravada.getId() == null) {
				ReflectionTestUtils.setField(gravada, "id", UUID.randomUUID());
			}
			return gravada;
		});
	}

	@Test
	void registraEPublicaOQueEntrou() {
		DadosDaMovimentacao nova = executar(() -> registrar().registrar(processo.getId(),
				new SalvarMovimentacaoComando(LocalDate.of(2026, 11, 28), "Sentença publicada")));

		assertThat(nova.id()).isNotNull();
		ProcessoMovimentacaoRegistradaEvent evento = unicoEvento(ProcessoMovimentacaoRegistradaEvent.class);
		assertThat(evento.processoId()).isEqualTo(processo.getId());
		assertThat(evento.movimentacaoId()).isEqualTo(nova.id());
		assertThat(evento.dados()).isEqualTo(new DadosMovimentacao("2026-11-28", "Sentença publicada", "MANUAL"));
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
		assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
	}

	@Test
	void hojeEhODoFusoDosEscritorios() {
		// Em UTC já é 29/11, mas no escritório ainda é 28/11.
		assertThatThrownBy(() -> executar(() -> registrar().registrar(processo.getId(),
				new SalvarMovimentacaoComando(LocalDate.of(2026, 11, 29), "Amanhã"))))
				.isInstanceOf(ValidacaoException.class);
		verify(movimentacoes, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void processoInexistenteOuNaoAtivoNaoRecebe() {
		UUID outro = UUID.randomUUID();
		when(processos.buscarParaAlterar(outro)).thenReturn(Optional.empty());
		SalvarMovimentacaoComando comando = new SalvarMovimentacaoComando(LocalDate.of(2026, 11, 1), "Andamento");

		assertThatThrownBy(() -> executar(() -> registrar().registrar(outro, comando)))
				.isInstanceOf(ProcessoNaoEncontradoException.class);
		processo.mudarStatus(StatusProcesso.SUSPENSO);
		assertThatThrownBy(() -> executar(() -> registrar().registrar(processo.getId(), comando)))
				.isInstanceOf(ProcessoNaoAtivoException.class);
		verify(movimentacoes, never()).gravar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void alteraPublicandoAntesEDepoisESemEventoQuandoNadaMuda() {
		Movimentacao movimentacao = existente("Conclusos");

		executar(() -> alterar().alterar(processo.getId(), movimentacao.getId(),
				new SalvarMovimentacaoComando(movimentacao.getData(), "Conclusos")));
		verifyNoInteractions(eventos);

		DadosDaMovimentacao alterada = executar(() -> alterar().alterar(processo.getId(), movimentacao.getId(),
				new SalvarMovimentacaoComando(LocalDate.of(2026, 11, 2), "Conclusos para sentença")));

		assertThat(alterada.descricao()).isEqualTo("Conclusos para sentença");
		ProcessoMovimentacaoAlteradaEvent evento = unicoEvento(ProcessoMovimentacaoAlteradaEvent.class);
		assertThat(evento.anteriores()).isEqualTo(new DadosMovimentacao("2026-11-01", "Conclusos", "MANUAL"));
		assertThat(evento.atuais())
				.isEqualTo(new DadosMovimentacao("2026-11-02", "Conclusos para sentença", "MANUAL"));
	}

	@Test
	void removePublicandoOQueSaiu() {
		Movimentacao movimentacao = existente("Petição protocolada");

		executar(() -> {
			remover().remover(processo.getId(), movimentacao.getId());
			return null;
		});

		verify(movimentacoes).excluir(movimentacao);
		ProcessoMovimentacaoRemovidaEvent evento = unicoEvento(ProcessoMovimentacaoRemovidaEvent.class);
		assertThat(evento.movimentacaoId()).isEqualTo(movimentacao.getId());
		assertThat(evento.dados().descricao()).isEqualTo("Petição protocolada");
	}

	@Test
	void movimentacaoInexistenteOuEmProcessoNaoAtivoNaoMuda() {
		Movimentacao movimentacao = existente("Andamento");
		UUID inexistente = UUID.randomUUID();
		when(movimentacoes.buscar(processo.getId(), inexistente)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> alterar().alterar(processo.getId(), inexistente,
				new SalvarMovimentacaoComando(LocalDate.of(2026, 11, 1), "X"))))
				.isInstanceOf(MovimentacaoNaoEncontradaException.class);
		processo.mudarStatus(StatusProcesso.DESATIVADO);
		assertThatThrownBy(() -> executar(() -> {
			remover().remover(processo.getId(), movimentacao.getId());
			return null;
		})).isInstanceOf(ProcessoNaoAtivoException.class);
		verify(movimentacoes, never()).excluir(any());
		verifyNoInteractions(eventos);
	}

	// ----------------------------------------------------------------- apoio

	/** Movimentação de 01/11/2026 já gravada no processo. */
	private Movimentacao existente(String descricao) {
		Movimentacao movimentacao = processo.registrarMovimentacao(LocalDate.of(2026, 11, 1), descricao,
				LocalDate.of(2026, 11, 28));
		ReflectionTestUtils.setField(movimentacao, "id", UUID.randomUUID());
		when(movimentacoes.buscar(processo.getId(), movimentacao.getId())).thenReturn(Optional.of(movimentacao));
		return movimentacao;
	}

	private RegistrarMovimentacaoCasoDeUso registrar() {
		return new RegistrarMovimentacaoCasoDeUso(processos, movimentacoes, tenantContext, eventos, relogio);
	}

	private AlterarMovimentacaoCasoDeUso alterar() {
		return new AlterarMovimentacaoCasoDeUso(processos, movimentacoes, tenantContext, eventos, relogio);
	}

	private RemoverMovimentacaoCasoDeUso remover() {
		return new RemoverMovimentacaoCasoDeUso(processos, movimentacoes, tenantContext, eventos, relogio);
	}

	private <T> T executar(Supplier<T> acao) {
		return tenantContext.executarComo(ESCRITORIO, USUARIO, acao);
	}

	private <E> E unicoEvento(Class<E> tipo) {
		ArgumentCaptor<Object> publicados = ArgumentCaptor.forClass(Object.class);
		verify(eventos, org.mockito.Mockito.atLeastOnce()).publishEvent(publicados.capture());
		assertThat(publicados.getAllValues()).hasSize(1).first().isInstanceOf(tipo);
		return tipo.cast(publicados.getValue());
	}

}
