package br.com.juridora.identidade.aplicacao;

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
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.autorizacao.AutorizacaoApi;
import br.com.juridora.compartilhado.excecao.AcessoNegadoException;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.escritorio.EscritorioApi;
import br.com.juridora.escritorio.LimitesDoPlano;
import br.com.juridora.identidade.dominio.CodificadorSenha;
import br.com.juridora.identidade.UsuarioAlteradoEvent;
import br.com.juridora.identidade.UsuarioCadastradoEvent;
import br.com.juridora.identidade.UsuarioDesativadoEvent;
import br.com.juridora.identidade.UsuarioGrupoAlteradoEvent;
import br.com.juridora.identidade.UsuarioReativadoEvent;
import br.com.juridora.identidade.dominio.Email;
import br.com.juridora.identidade.dominio.GrupoReservadoAoProprietarioException;
import br.com.juridora.identidade.dominio.Usuario;
import br.com.juridora.identidade.dominio.UsuarioNaoEncontradoException;
import br.com.juridora.identidade.dominio.UsuarioRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.util.unit.DataSize;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionOperations;

/** HU08, HU10 e HU12: regras da gestão de usuários, sem banco, e os eventos para a auditoria (a integração fica no {@code GestaoUsuariosIT} e no {@code TrocaDeGrupoIT}). */
class GestaoUsuariosServicoTest {

	private static final UUID ESCRITORIO = UUID.randomUUID();
	private static final UUID GRUPO = UUID.randomUUID();
	private static final int LIMITE = 2;
	private static final Instant AGORA = Instant.parse("2026-11-22T10:00:00Z");

	private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
	private final AutorizacaoApi autorizacao = mock(AutorizacaoApi.class);
	private final EscritorioApi escritorio = mock(EscritorioApi.class);
	private final CodificadorSenha codificador = mock(CodificadorSenha.class);
	private final ApplicationEventPublisher eventos = mock(ApplicationEventPublisher.class);
	private final TenantContext tenantContext = new TenantContext();

	private GestaoUsuariosServico gestao;

	private Usuario proprietario;
	private Usuario membro;

	@BeforeEach
	void preparar() {
		gestao = new GestaoUsuariosServico(usuarios, autorizacao, escritorio, codificador, tenantContext,
				TransactionOperations.withoutTransaction(), eventos,
				Clock.fixed(AGORA, ZoneOffset.UTC));
		proprietario = comId(Usuario.proprietario("Ana", new Email("ana@exemplo.com"), "hash", GRUPO));
		membro = comId(Usuario.membro("Bruno", new Email("bruno@exemplo.com"), "hash", GRUPO));
		when(usuarios.buscar(proprietario.getId())).thenReturn(Optional.of(proprietario));
		when(usuarios.buscar(membro.getId())).thenReturn(Optional.of(membro));
		when(usuarios.adicionar(any())).thenAnswer(chamada -> chamada.getArgument(0));
		when(usuarios.atualizar(any())).thenAnswer(chamada -> chamada.getArgument(0));
		when(escritorio.limitesDoPlano()).thenReturn(new LimitesDoPlano(LIMITE, 50, 50, DataSize.ofGigabytes(1)));
		when(autorizacao.grupoExiste(GRUPO)).thenReturn(true);
		when(codificador.codificar(any())).thenReturn("hash-novo");
	}

	@Test
	void cadastraMembroAtivoComOGrupoEscolhido() {
		when(usuarios.contarAtivosComTrava()).thenReturn(1L);

		comoProprietario(() -> gestao.cadastrar(comando("carla@exemplo.com", GRUPO)));

		ArgumentCaptor<Usuario> gravado = ArgumentCaptor.forClass(Usuario.class);
		verify(usuarios).adicionar(gravado.capture());
		assertThat(gravado.getValue().isProprietario()).isFalse();
		assertThat(gravado.getValue().isAtivo()).isTrue();
		assertThat(gravado.getValue().getGrupoId()).isEqualTo(GRUPO);
		assertThat(gravado.getValue().getSenhaHash()).isEqualTo("hash-novo");
	}

	@Test
	void noLimiteDoPlanoNaoCadastra() {
		when(usuarios.contarAtivosComTrava()).thenReturn((long) LIMITE);

		assertThatThrownBy(() -> comoProprietario(() -> gestao.cadastrar(comando("carla@exemplo.com", GRUPO))))
				.isInstanceOf(LimiteDeUsuariosAtingidoException.class);
		verify(usuarios, never()).adicionar(any());
	}

	@Test
	void grupoQueNaoEhDoEscritorioNaoCadastra() {
		UUID grupoDeOutroEscritorio = UUID.randomUUID();

		assertThatThrownBy(() -> comoProprietario(
				() -> gestao.cadastrar(comando("carla@exemplo.com", grupoDeOutroEscritorio))))
				.isInstanceOf(ValidacaoException.class)
				.hasMessageContaining("grupo");
		verify(usuarios, never()).adicionar(any());
	}

	@Test
	void senhaCurtaFalhaAntesDeCalcularOHash() {
		CadastrarUsuarioComando comando = new CadastrarUsuarioComando("Carla", "carla@exemplo.com", "curta", GRUPO);

		assertThatThrownBy(() -> comoProprietario(() -> gestao.cadastrar(comando)))
				.isInstanceOf(ValidacaoException.class);
		verifyNoInteractions(codificador);
	}

	@Test
	void usuarioDeOutroEscritorioNaoEhEncontrado() {
		UUID deOutroEscritorio = UUID.randomUUID();
		when(usuarios.buscar(deOutroEscritorio)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> comoProprietario(() -> gestao.buscar(deOutroEscritorio)))
				.isInstanceOf(UsuarioNaoEncontradoException.class);
	}

	@Test
	void soOProprietarioAlteraOProprioCadastro() {
		AlterarUsuarioComando comando = new AlterarUsuarioComando("Outro Nome", "ana@exemplo.com");

		assertThatThrownBy(() -> como(membro, () -> gestao.alterar(proprietario.getId(), comando)))
				.isInstanceOf(AcessoNegadoException.class);

		DadosUsuario alterado = comoProprietario(() -> gestao.alterar(proprietario.getId(), comando));
		assertThat(alterado.nome()).isEqualTo("Outro Nome");
	}

	@Test
	void ninguemDesativaASiMesmo() {
		assertThatThrownBy(() -> como(membro, () -> {
			gestao.desativar(membro.getId());
			return null;
		})).isInstanceOf(AutoDesativacaoException.class);
		assertThat(membro.isAtivo()).isTrue();
	}

	@Test
	void reativarUsuarioAtivoNaoConsultaOLimite() {
		comoProprietario(() -> {
			gestao.reativar(membro.getId());
			return null;
		});

		verify(usuarios, never()).contarAtivosComTrava();
	}

	@Test
	void noLimiteDoPlanoNaoReativa() {
		membro.desativar(Instant.parse("2026-11-22T09:00:00Z"));
		when(usuarios.contarAtivosComTrava()).thenReturn((long) LIMITE);

		assertThatThrownBy(() -> comoProprietario(() -> {
			gestao.reativar(membro.getId());
			return null;
		})).isInstanceOf(LimiteDeUsuariosAtingidoException.class);
		assertThat(membro.isAtivo()).isFalse();
	}

	// ------------------------------------------------------------------ HU10

	@Test
	void naoCadastraMembroNoGrupoProprietario() {
		UUID grupoProprietario = UUID.randomUUID();
		when(autorizacao.grupoExiste(grupoProprietario)).thenReturn(true);
		when(autorizacao.ehGrupoProprietario(grupoProprietario)).thenReturn(true);

		assertThatThrownBy(() -> comoProprietario(() -> gestao.cadastrar(comando("carla@exemplo.com", grupoProprietario))))
				.isInstanceOf(GrupoReservadoAoProprietarioException.class);
		verify(usuarios, never()).adicionar(any());
	}

	@Test
	void trocaOGrupoEPublicaOEvento() {
		UUID novo = UUID.randomUUID();
		when(autorizacao.grupoExiste(novo)).thenReturn(true);

		DadosUsuario trocado = comoProprietario(() -> gestao.trocarGrupo(membro.getId(), novo));

		assertThat(trocado.grupoId()).isEqualTo(novo);
		verify(usuarios).atualizar(membro);
		ArgumentCaptor<UsuarioGrupoAlteradoEvent> evento = ArgumentCaptor.forClass(UsuarioGrupoAlteradoEvent.class);
		verify(eventos).publishEvent(evento.capture());
		assertThat(evento.getValue()).isEqualTo(new UsuarioGrupoAlteradoEvent(ESCRITORIO, membro.getId(), GRUPO, novo,
				proprietario.getId(), Instant.parse("2026-11-22T10:00:00Z")));
	}

	@Test
	void trocarParaOGrupoAtualNaoGravaNemPublica() {
		comoProprietario(() -> gestao.trocarGrupo(membro.getId(), GRUPO));

		verify(usuarios, never()).atualizar(any());
		verifyNoInteractions(eventos);
	}

	@Test
	void grupoQueNaoEhDoEscritorioNaoServeNaTroca() {
		UUID deOutroEscritorio = UUID.randomUUID();

		assertThatThrownBy(() -> comoProprietario(() -> gestao.trocarGrupo(membro.getId(), deOutroEscritorio)))
				.isInstanceOf(ValidacaoException.class);
		assertThat(membro.getGrupoId()).isEqualTo(GRUPO);
		verifyNoInteractions(eventos);
	}

	@Test
	void membroNaoEntraNoGrupoProprietario() {
		UUID grupoProprietario = UUID.randomUUID();
		when(autorizacao.grupoExiste(grupoProprietario)).thenReturn(true);
		when(autorizacao.ehGrupoProprietario(grupoProprietario)).thenReturn(true);

		assertThatThrownBy(() -> comoProprietario(() -> gestao.trocarGrupo(membro.getId(), grupoProprietario)))
				.isInstanceOf(GrupoReservadoAoProprietarioException.class);
		assertThat(membro.getGrupoId()).isEqualTo(GRUPO);
	}

	@Test
	void proprietarioNaoSaiDoGrupoProprietario() {
		assertThatThrownBy(() -> comoProprietario(() -> gestao.trocarGrupo(proprietario.getId(), UUID.randomUUID())))
				.isInstanceOf(GrupoReservadoAoProprietarioException.class);
		verifyNoInteractions(eventos);
	}

	@Test
	void ninguemTrocaOProprioGrupo() {
		assertThatThrownBy(() -> como(membro, () -> gestao.trocarGrupo(membro.getId(), UUID.randomUUID())))
				.isInstanceOf(AutoTrocaDeGrupoException.class);
		assertThat(membro.getGrupoId()).isEqualTo(GRUPO);
	}

	// ------------------------------------------------------ eventos para a auditoria (HU12)

	@Test
	void cadastroPublicaOEventoComQuemCadastrou() {
		when(usuarios.contarAtivosComTrava()).thenReturn(1L);

		comoProprietario(() -> gestao.cadastrar(comando("carla@exemplo.com", GRUPO)));

		UsuarioCadastradoEvent evento = unicoEvento(UsuarioCadastradoEvent.class);
		assertThat(evento.tenantId()).isEqualTo(ESCRITORIO);
		assertThat(evento.email()).isEqualTo("carla@exemplo.com");
		assertThat(evento.grupoId()).isEqualTo(GRUPO);
		assertThat(evento.proprietario()).isFalse();
		assertThat(evento.executadoPor()).isEqualTo(proprietario.getId());
	}

	@Test
	void alteracaoPublicaAntesEDepois() {
		comoProprietario(() -> gestao.alterar(membro.getId(), new AlterarUsuarioComando("Bruno Costa", "bc@exemplo.com")));

		assertThat(unicoEvento(UsuarioAlteradoEvent.class)).isEqualTo(new UsuarioAlteradoEvent(ESCRITORIO,
				membro.getId(), "Bruno", "bruno@exemplo.com", "Bruno Costa", "bc@exemplo.com", proprietario.getId(),
				AGORA));
	}

	@Test
	void alteracaoComOsMesmosDadosNaoPublica() {
		comoProprietario(() -> gestao.alterar(membro.getId(), new AlterarUsuarioComando("Bruno", "bruno@exemplo.com")));

		verifyNoInteractions(eventos);
	}

	@Test
	void desativacaoPublicaSoQuandoOUsuarioEstavaAtivo() {
		comoProprietario(() -> {
			gestao.desativar(membro.getId());
			gestao.desativar(membro.getId());
			return null;
		});

		assertThat(unicoEvento(UsuarioDesativadoEvent.class))
				.isEqualTo(new UsuarioDesativadoEvent(ESCRITORIO, membro.getId(), proprietario.getId(), AGORA));
	}

	@Test
	void reativacaoPublicaSoQuandoOUsuarioEstavaDesativado() {
		when(usuarios.contarAtivosComTrava()).thenReturn(1L);
		membro.desativar(AGORA);

		comoProprietario(() -> {
			gestao.reativar(membro.getId());
			gestao.reativar(membro.getId());
			return null;
		});

		assertThat(unicoEvento(UsuarioReativadoEvent.class))
				.isEqualTo(new UsuarioReativadoEvent(ESCRITORIO, membro.getId(), proprietario.getId(), AGORA));
	}

	private <E> E unicoEvento(Class<E> tipo) {
		ArgumentCaptor<Object> evento = ArgumentCaptor.forClass(Object.class);
		verify(eventos).publishEvent(evento.capture());
		return tipo.cast(evento.getValue());
	}

	private static CadastrarUsuarioComando comando(String email, UUID grupo) {
		return new CadastrarUsuarioComando("Carla", email, "senha-forte-123", grupo);
	}

	private <T> T comoProprietario(java.util.function.Supplier<T> acao) {
		return como(proprietario, acao);
	}

	private <T> T como(Usuario usuario, java.util.function.Supplier<T> acao) {
		return tenantContext.executarComo(ESCRITORIO, usuario.getId(), acao);
	}

	private static Usuario comId(Usuario usuario) {
		ReflectionTestUtils.setField(usuario, "id", UUID.randomUUID());
		return usuario;
	}

}
