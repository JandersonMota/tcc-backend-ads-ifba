package br.com.juridora.processo.aplicacao.casodeuso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.escritorio.EscritorioApi;
import br.com.juridora.escritorio.LimitesDoPlano;
import br.com.juridora.processo.ProcessoAlteradoEvent;
import br.com.juridora.processo.ProcessoCadastradoEvent;
import br.com.juridora.processo.ProcessoExcluidoEvent;
import br.com.juridora.processo.ProcessoStatusAlteradoEvent;
import br.com.juridora.processo.VinculosFinanceirosDoProcesso;
import br.com.juridora.processo.aplicacao.comando.SalvarProcessoComando;
import br.com.juridora.processo.aplicacao.consulta.DadosProcesso;
import br.com.juridora.processo.aplicacao.consulta.MontagemDosProcessos;
import br.com.juridora.processo.dominio.modelo.NumeroCnj;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.util.unit.DataSize;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/** HU14: regras dos casos de uso de processo, sem banco, e os eventos para a auditoria (a integração fica no {@code ProcessosIT}). */
class ProcessoCasosDeUsoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final int LIMITE = 2;
	/** 28/11/2026 às 10h em Brasília. */
	private static final Instant AGORA = Instant.parse("2026-11-28T13:00:00Z");
	private static final String NUMERO = "0001234-91.2026.8.05.0001";

	private final ProcessoRepositorio processos = mock(ProcessoRepositorio.class);
	private final EscritorioApi escritorio = mock(EscritorioApi.class);
	private final VinculosFinanceirosDoProcesso financeiro = mock(VinculosFinanceirosDoProcesso.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();
	private final Clock relogio = Clock.fixed(AGORA, ZoneOffset.UTC);

	private Processo existente;

	@BeforeEach
	void preparar() {
		existente = comId(new Processo(NumeroCnj.de(NUMERO), "Salvador", null, null, null, null, null,
				LocalDate.of(2026, 11, 28)));
		when(processos.buscar(existente.getId())).thenReturn(Optional.of(existente));
		when(processos.buscarParaAlterar(existente.getId())).thenReturn(Optional.of(existente));
		when(processos.adicionar(any())).thenAnswer(chamada -> comId(chamada.getArgument(0)));
		when(processos.atualizar(any())).thenAnswer(chamada -> chamada.getArgument(0));
		when(escritorio.limitesDoPlano()).thenReturn(new LimitesDoPlano(2, 50, LIMITE, DataSize.ofGigabytes(1)));
	}

	@Test
	void cadastraProcessoAtivoEPublicaOEvento() {
		when(processos.contarComTrava()).thenReturn(1L);

		DadosProcesso novo = executar(() -> cadastrar().cadastrar(comando(NUMERO, new BigDecimal("1500"))));

		assertThat(novo.status()).isEqualTo(StatusProcesso.ATIVO);
		assertThat(novo.tribunal()).isEqualTo("TJBA");
		ProcessoCadastradoEvent evento = unicoEvento(ProcessoCadastradoEvent.class);
		assertThat(evento.processoId()).isEqualTo(novo.id());
		assertThat(evento.dados().numeroCnj()).isEqualTo(NUMERO);
		assertThat(evento.dados().valorCausa()).isEqualTo("1500.00");
		assertThat(evento.dados().dataDistribuicao()).isEqualTo("2026-11-28");
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
		assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
	}

	@Test
	void naoCadastraAlemDoLimiteDoPlano() {
		when(processos.contarComTrava()).thenReturn((long) LIMITE);

		assertThatThrownBy(() -> executar(() -> cadastrar().cadastrar(comando(NUMERO, null))))
				.isInstanceOf(LimiteDeProcessosAtingidoException.class)
				.hasMessage("O plano do escritório permite até 2 processos. Para cadastrar outro processo, exclua um"
						+ " processo para liberar espaço.");
		verify(processos, never()).adicionar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void dadoInvalidoERecusadoAntesDeTravarOLimite() {
		assertThatThrownBy(() -> executar(() -> cadastrar().cadastrar(comando("0001234-56.2026.8.05.0001", null))))
				.isInstanceOf(ValidacaoException.class);
		verify(processos, never()).contarComTrava();
	}

	@Test
	void alterarPublicaAntesEDepoisESoQuandoMuda() {
		AlterarProcessoCasoDeUso alterar = new AlterarProcessoCasoDeUso(processos, tenantContext, eventos, relogio,
				mock(MontagemDosProcessos.class));
		// Mesmo número sem pontuação e mesma comarca com espaços: nada mudou.
		executar(() -> alterar.alterar(existente.getId(),
				new SalvarProcessoComando("00012349120268050001", " Salvador ", null, null, null, null, null)));
		verifyNoInteractions(eventos);

		executar(() -> alterar.alterar(existente.getId(),
				new SalvarProcessoComando(NUMERO, "Feira de Santana", null, null, null, null, null)));

		ProcessoAlteradoEvent evento = unicoEvento(ProcessoAlteradoEvent.class);
		assertThat(evento.anteriores().comarca()).isEqualTo("Salvador");
		assertThat(evento.atuais().comarca()).isEqualTo("Feira de Santana");
	}

	@Test
	void mudarStatusSoPublicaQuandoMuda() {
		MudarStatusDoProcessoCasoDeUso mudar = new MudarStatusDoProcessoCasoDeUso(processos, tenantContext, eventos,
				relogio);
		executar(() -> {
			mudar.mudarStatus(existente.getId(), StatusProcesso.DESATIVADO);
			mudar.mudarStatus(existente.getId(), StatusProcesso.DESATIVADO);
			return null;
		});

		assertThat(existente.getStatus()).isEqualTo(StatusProcesso.DESATIVADO);
		assertThat(unicoEvento(ProcessoStatusAlteradoEvent.class)).isEqualTo(new ProcessoStatusAlteradoEvent(
				ESCRITORIO, existente.getId(), "ATIVO", "DESATIVADO", USUARIO, AGORA));
		verify(processos, never()).contarComTrava();
	}

	@Test
	void excluirApagaEPublicaONumero() {
		ExcluirProcessoCasoDeUso excluir = excluir();
		executar(() -> {
			excluir.excluir(existente.getId());
			return null;
		});

		verify(processos).excluir(existente);
		assertThat(unicoEvento(ProcessoExcluidoEvent.class)).isEqualTo(
				new ProcessoExcluidoEvent(ESCRITORIO, existente.getId(), NUMERO, USUARIO, AGORA));
	}

	@Test
	void processoComHonorarioNaoEExcluido() {
		when(financeiro.possuiHonorarios(existente.getId())).thenReturn(true);

		assertThatThrownBy(() -> executar(() -> {
			excluir().excluir(existente.getId());
			return null;
		})).isInstanceOf(ProcessoComHonorariosException.class)
				.hasMessage("O processo tem honorários registrados e não pode ser excluído."
						+ " Exclua os honorários ou desative o processo.");
		verify(processos, never()).excluir(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void processoInexistenteResponde404() {
		ExcluirProcessoCasoDeUso excluir = excluir();
		assertThatThrownBy(() -> executar(() -> {
			excluir.excluir(UUID.randomUUID());
			return null;
		})).isInstanceOf(ProcessoNaoEncontradoException.class);
		verify(processos, never()).excluir(any());
	}

	// ------------------------------------------------------------------ apoio

	private ExcluirProcessoCasoDeUso excluir() {
		return new ExcluirProcessoCasoDeUso(processos, financeiro, tenantContext, eventos, relogio);
	}

	private CadastrarProcessoCasoDeUso cadastrar() {
		return new CadastrarProcessoCasoDeUso(processos, escritorio, tenantContext, eventos, relogio);
	}

	private static SalvarProcessoComando comando(String numero, BigDecimal valorCausa) {
		return new SalvarProcessoComando(numero, null, null, null, null, valorCausa, LocalDate.of(2026, 11, 28));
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

	private static Processo comId(Processo processo) {
		ReflectionTestUtils.setField(processo, "id", UUID.randomUUID());
		return processo;
	}

}
