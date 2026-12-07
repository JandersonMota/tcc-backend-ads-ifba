package br.com.juridora.identidade.aplicacao;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import br.com.juridora.autorizacao.AutorizacaoApi;
import br.com.juridora.compartilhado.infraestrutura.seguranca.PropriedadesJwt;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.dominio.EmissorToken;
import br.com.juridora.identidade.dominio.EmissorToken.TokenAcesso;
import br.com.juridora.identidade.dominio.TokenRevogadoRepositorio;
import br.com.juridora.identidade.dominio.Usuario;
import br.com.juridora.identidade.dominio.UsuarioRepositorio;
import org.springframework.stereotype.Service;

/**
 * Renovação deslizante da sessão (ADR-018): troca o token ainda válido da requisição por
 * um novo, sem pedir a senha. O token usado é revogado (uso único: a mesma renovação não
 * vale duas vezes), as permissões são lidas de novo e a sessão não passa da duração máxima
 * contada do login ({@code auth_time}).
 * <p>
 * Usuário e tenant vêm do {@link TenantContext}, definido a partir do JWT validado; o
 * filtro já recusou token revogado e usuário desativado.
 */
@Service
public class RenovarSessaoServico {

	private final UsuarioRepositorio usuarios;

	private final TokenRevogadoRepositorio tokensRevogados;

	private final EmissorToken emissorToken;

	private final AutorizacaoApi autorizacaoApi;

	private final TenantContext tenantContext;

	private final PropriedadesJwt propriedades;

	private final Clock relogio;

	RenovarSessaoServico(UsuarioRepositorio usuarios, TokenRevogadoRepositorio tokensRevogados,
			EmissorToken emissorToken, AutorizacaoApi autorizacaoApi, TenantContext tenantContext,
			PropriedadesJwt propriedades, Clock relogio) {
		this.usuarios = usuarios;
		this.tokensRevogados = tokensRevogados;
		this.emissorToken = emissorToken;
		this.autorizacaoApi = autorizacaoApi;
		this.tenantContext = tenantContext;
		this.propriedades = propriedades;
		this.relogio = relogio;
	}

	/**
	 * @param jti          token da requisição, que deixa de valer
	 * @param expiraEm     quando ele expira (até lá fica revogado)
	 * @param inicioSessao quando a sessão começou (login)
	 * @throws SessaoExpiradaException se a sessão já chegou à duração máxima
	 * @throws UsuarioDoTokenInvalidoException se o usuário não vale mais ou o token já foi renovado
	 */
	public TokenAcesso renovar(UUID jti, Instant expiraEm, Instant inicioSessao) {
		Objects.requireNonNull(jti, "jti é obrigatório");
		Objects.requireNonNull(expiraEm, "expiraEm é obrigatório");
		Objects.requireNonNull(inicioSessao, "inicioSessao é obrigatório");
		if (!relogio.instant().isBefore(inicioSessao.plus(propriedades.duracaoMaximaSessao()))) {
			throw new SessaoExpiradaException();
		}
		Usuario usuario = usuarios.buscar(tenantContext.usuarioAtual())
				.filter(Usuario::isAtivo)
				.orElseThrow(UsuarioDoTokenInvalidoException::new);
		// Duas renovações simultâneas do mesmo token: só a primeira revoga e recebe o novo.
		if (!tokensRevogados.revogar(jti, usuario.getId(), expiraEm)) {
			throw new UsuarioDoTokenInvalidoException();
		}
		return emissorToken.renovar(usuario.getId(), usuario.getTenantId(), usuario.isProprietario(),
				autorizacaoApi.permissoesEfetivas(usuario.getGrupoId(), usuario.getId()), inicioSessao);
	}

}
