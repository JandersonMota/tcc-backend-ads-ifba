package br.com.juridora.identidade.aplicacao;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.autorizacao.AutorizacaoApi;
import br.com.juridora.compartilhado.infraestrutura.seguranca.PropriedadesJwt;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.dominio.EmissorToken;
import br.com.juridora.identidade.dominio.EmissorToken.TokenAcesso;
import br.com.juridora.identidade.dominio.Email;
import br.com.juridora.identidade.dominio.TokenRevogadoRepositorio;
import br.com.juridora.identidade.dominio.Usuario;
import br.com.juridora.identidade.dominio.UsuarioRepositorio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** ADR-018: limite da duração máxima e uso único na renovação, sem banco (a integração fica no {@code RenovacaoSessaoIT}). */
class RenovarSessaoServicoTest {

	private static final Instant AGORA = Instant.parse("2026-12-07T20:00:00Z");
	private static final UUID JTI = UUID.randomUUID();
	private static final Instant EXPIRA = AGORA.plus(Duration.ofMinutes(5));

	private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
	private final TokenRevogadoRepositorio revogados = mock(TokenRevogadoRepositorio.class);
	private final EmissorToken emissor = mock(EmissorToken.class);
	private final AutorizacaoApi autorizacao = mock(AutorizacaoApi.class);
	private final TenantContext tenantContext = new TenantContext();

	private RenovarSessaoServico servico;
	private Usuario usuario;

	@BeforeEach
	void preparar() {
		servico = new RenovarSessaoServico(usuarios, revogados, emissor, autorizacao, tenantContext,
				new PropriedadesJwt("juridora", Duration.ofMinutes(15), Duration.ofHours(12), null, null),
				Clock.fixed(AGORA, ZoneOffset.UTC));
		usuario = Usuario.membro("Bruno", new Email("bruno@exemplo.com"), "hash", UUID.randomUUID());
		ReflectionTestUtils.setField(usuario, "id", UUID.randomUUID());
		when(usuarios.buscar(usuario.getId())).thenReturn(Optional.of(usuario));
		when(autorizacao.permissoesEfetivas(any(), any())).thenReturn(Set.of("CLIENTE_VISUALIZAR"));
		when(emissor.renovar(any(), any(), anyBoolean(), any(), any()))
				.thenReturn(new TokenAcesso("novo", Duration.ofMinutes(15)));
	}

	@Test
	void renovaDentroDaDuracaoMaximaMantendoOInicioDaSessao() {
		Instant inicio = AGORA.minus(Duration.ofHours(11));
		when(revogados.revogar(JTI, usuario.getId(), EXPIRA)).thenReturn(true);

		TokenAcesso token = renovar(inicio);

		assertThat(token.valor()).isEqualTo("novo");
		verify(emissor).renovar(eq(usuario.getId()), any(), eq(false),
				eq(Set.of("CLIENTE_VISUALIZAR")), eq(inicio));
	}

	@Test
	void sessaoNaDuracaoMaximaNaoRenova() {
		assertThatThrownBy(() -> renovar(AGORA.minus(Duration.ofHours(12))))
				.isInstanceOf(SessaoExpiradaException.class);
		verifyNoInteractions(revogados, emissor);
	}

	@Test
	void tokenJaRevogadoNaoRenova() {
		when(revogados.revogar(JTI, usuario.getId(), EXPIRA)).thenReturn(false);

		assertThatThrownBy(() -> renovar(AGORA)).isInstanceOf(UsuarioDoTokenInvalidoException.class);
		verifyNoInteractions(emissor);
	}

	@Test
	void usuarioDesativadoNaoRenova() {
		usuario.desativar(AGORA);

		assertThatThrownBy(() -> renovar(AGORA)).isInstanceOf(UsuarioDoTokenInvalidoException.class);
		verifyNoInteractions(revogados, emissor);
	}

	private TokenAcesso renovar(Instant inicio) {
		return tenantContext.executarComo(UUID.randomUUID(), usuario.getId(),
				() -> servico.renovar(JTI, EXPIRA, inicio));
	}

}
