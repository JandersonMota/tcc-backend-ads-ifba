package br.com.juridora.cliente.aplicacao;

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
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.cliente.ClienteAlteradoEvent;
import br.com.juridora.cliente.ClienteDesativadoEvent;
import br.com.juridora.cliente.ClienteCadastradoEvent;
import br.com.juridora.cliente.ClienteExcluidoEvent;
import br.com.juridora.cliente.ClienteReativadoEvent;
import br.com.juridora.cliente.VinculosDoCliente;
import br.com.juridora.cliente.VinculosFinanceirosDoCliente;
import br.com.juridora.cliente.dominio.Cliente;
import br.com.juridora.cliente.dominio.ClienteNaoEncontradoException;
import br.com.juridora.cliente.dominio.ClienteRepositorio;
import br.com.juridora.cliente.dominio.TipoCliente;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.escritorio.EscritorioApi;
import br.com.juridora.escritorio.LimitesDoPlano;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.util.unit.DataSize;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

/** HU13: regras da gestão de clientes, sem banco, e os eventos para a auditoria (a integração fica no {@code ClientesIT}). */
class GestaoClientesServicoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID USUARIO = UUID.randomUUID();
	private static final int LIMITE = 2;
	private static final Instant AGORA = Instant.parse("2026-11-28T10:00:00Z");
	private static final String CPF = "529.982.247-25";

	private final ClienteRepositorio clientes = mock(ClienteRepositorio.class);
	private final VinculosDoCliente vinculos = mock(VinculosDoCliente.class);
	private final VinculosFinanceirosDoCliente financeiro = mock(VinculosFinanceirosDoCliente.class);
	private final EscritorioApi escritorio = mock(EscritorioApi.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();

	private GestaoClientesServico gestao;

	private Cliente ana;

	@BeforeEach
	void preparar() {
		gestao = new GestaoClientesServico(clientes, vinculos, financeiro, escritorio, tenantContext, eventos,
				Clock.fixed(AGORA, ZoneOffset.UTC));
		ana = comId(new Cliente(TipoCliente.PF, "Ana", CPF, null, "ana@exemplo.com", TELEFONES, null));
		when(clientes.buscar(ana.getId())).thenReturn(Optional.of(ana));
		when(clientes.buscarComTravaDeEscrita(ana.getId())).thenReturn(Optional.of(ana));
		when(clientes.adicionar(any())).thenAnswer(chamada -> comId(chamada.getArgument(0)));
		when(clientes.atualizar(any())).thenAnswer(chamada -> chamada.getArgument(0));
		when(escritorio.limitesDoPlano()).thenReturn(new LimitesDoPlano(2, LIMITE, 50, DataSize.ofGigabytes(1)));
	}

	@Test
	void cadastraClienteAtivoEPublicaOEvento() {
		when(clientes.contarComTrava()).thenReturn(1L);

		DadosCliente novo = executar(() -> gestao.cadastrar(comando("Bruno", "111.444.777-35", null)));

		assertThat(novo.ativo()).isTrue();
		assertThat(novo.documento()).isEqualTo("11144477735");
		ClienteCadastradoEvent evento = unicoEvento(ClienteCadastradoEvent.class);
		assertThat(evento.clienteId()).isEqualTo(novo.id());
		assertThat(evento.dados().nome()).isEqualTo("Bruno");
		assertThat(evento.executadoPor()).isEqualTo(USUARIO);
		assertThat(evento.ocorridoEm()).isEqualTo(AGORA);
	}

	@Test
	void naoCadastraAlemDoLimiteDoPlano() {
		when(clientes.contarComTrava()).thenReturn((long) LIMITE);

		assertThatThrownBy(() -> executar(() -> gestao.cadastrar(comando("Bruno", "111.444.777-35", null))))
				.isInstanceOf(LimiteDeClientesAtingidoException.class)
				.hasMessage("O plano do escritório permite até 2 clientes. Para cadastrar outro cliente, exclua um cliente"
						+ " para liberar espaço.");
		verify(clientes, never()).adicionar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void dadoInvalidoERecusadoAntesDeTravarOLimite() {
		assertThatThrownBy(() -> executar(() -> gestao.cadastrar(comando("Bruno", "111.444.777-00", null))))
				.isInstanceOf(ValidacaoException.class);
		verify(clientes, never()).contarComTrava();
	}

	@Test
	void alterarPublicaAntesEDepois() {
		executar(() -> gestao.alterar(ana.getId(), comando("Ana Souza", CPF, "ana@exemplo.com")));

		ClienteAlteradoEvent evento = unicoEvento(ClienteAlteradoEvent.class);
		assertThat(evento.anteriores().nome()).isEqualTo("Ana");
		assertThat(evento.atuais().nome()).isEqualTo("Ana Souza");
		assertThat(evento.atuais().documento()).isEqualTo("52998224725");
	}

	@Test
	void salvarOsMesmosDadosNaoPublicaEvento() {
		// Mesmo CPF com outra pontuação e e-mail em outra caixa: depois de normalizar, nada mudou.
		executar(() -> gestao.alterar(ana.getId(), comando("Ana", "52998224725", "ANA@exemplo.com")));

		verifyNoInteractions(eventos);
	}

	@Test
	void desativarSoPublicaQuandoEstavaAtivo() {
		executar(() -> {
			gestao.desativar(ana.getId());
			gestao.desativar(ana.getId());
			return null;
		});

		assertThat(ana.isAtivo()).isFalse();
		assertThat(unicoEvento(ClienteDesativadoEvent.class))
				.isEqualTo(new ClienteDesativadoEvent(ESCRITORIO, ana.getId(), USUARIO, AGORA));
	}

	@Test
	void reativarNaoConfereOLimiteESoPublicaQuandoEstavaDesativado() {
		// Desativado já conta no limite (RN09): reativar não ocupa vaga nova.
		ana.desativar();
		executar(() -> {
			gestao.reativar(ana.getId());
			gestao.reativar(ana.getId());
			return null;
		});

		assertThat(ana.isAtivo()).isTrue();
		assertThat(unicoEvento(ClienteReativadoEvent.class))
				.isEqualTo(new ClienteReativadoEvent(ESCRITORIO, ana.getId(), USUARIO, AGORA));
		verify(clientes, never()).contarComTrava();
	}

	@Test
	void excluirApagaEPublicaSoOsDadosMinimos() {
		executar(() -> {
			gestao.excluir(ana.getId());
			return null;
		});

		verify(clientes).excluir(ana);
		assertThat(unicoEvento(ClienteExcluidoEvent.class)).isEqualTo(new ClienteExcluidoEvent(ESCRITORIO,
				ana.getId(), "PF", "Ana", "52998224725", USUARIO, AGORA));
	}

	@Test
	void clienteVinculadoAProcessoNaoEExcluido() {
		when(vinculos.possuiProcessos(ana.getId())).thenReturn(true);

		assertThatThrownBy(() -> executar(() -> {
			gestao.excluir(ana.getId());
			return null;
		})).isInstanceOf(ClienteVinculadoAProcessoException.class)
				.hasMessage("O cliente está vinculado a processo e não pode ser excluído."
						+ " Desvincule-o dos processos ou desative-o.");
		verify(clientes, never()).excluir(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void clienteComContaAReceberNaoEExcluido() {
		when(financeiro.possuiContasAReceber(ana.getId())).thenReturn(true);

		assertThatThrownBy(() -> executar(() -> {
			gestao.excluir(ana.getId());
			return null;
		})).isInstanceOf(ClienteComContasException.class);
		verify(clientes, never()).excluir(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void clienteComHonorarioNaoEExcluido() {
		when(financeiro.possuiHonorarios(ana.getId())).thenReturn(true);

		assertThatThrownBy(() -> executar(() -> {
			gestao.excluir(ana.getId());
			return null;
		})).isInstanceOf(ClienteComHonorariosException.class)
				.hasMessage("O cliente tem honorários registrados e não pode ser excluído."
						+ " Exclua os honorários ou desative o cliente.");
		verify(clientes, never()).excluir(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void clienteDeOutroEscritorioOuInexistenteNaoEEncontrado() {
		UUID outro = UUID.randomUUID();
		when(clientes.buscar(outro)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> executar(() -> gestao.buscar(outro)))
				.isInstanceOf(ClienteNaoEncontradoException.class);
		assertThatThrownBy(() -> executar(() -> {
			gestao.excluir(outro);
			return null;
		})).isInstanceOf(ClienteNaoEncontradoException.class);
		verify(clientes, never()).excluir(any());
	}

	// ------------------------------------------------------------------ apoio

	private static final List<String> TELEFONES = List.of("71999990000");

	private static SalvarClienteComando comando(String nome, String documento, String email) {
		return new SalvarClienteComando(TipoCliente.PF, nome, documento, null, null, null, email, TELEFONES, null);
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

	private static Cliente comId(Cliente cliente) {
		ReflectionTestUtils.setField(cliente, "id", UUID.randomUUID());
		return cliente;
	}

}
