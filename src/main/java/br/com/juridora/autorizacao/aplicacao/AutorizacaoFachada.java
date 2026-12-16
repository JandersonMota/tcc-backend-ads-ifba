package br.com.juridora.autorizacao.aplicacao;

import java.util.Collection;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.autorizacao.AutorizacaoApi;
import br.com.juridora.autorizacao.PermissoesDoUsuario;
import br.com.juridora.autorizacao.aplicacao.casodeuso.CriarGruposPadraoCasoDeUso;
import br.com.juridora.autorizacao.aplicacao.casodeuso.DefinirPermissoesIndividuaisCasoDeUso;
import br.com.juridora.autorizacao.aplicacao.consulta.ConsultarGruposCasoDeUso;
import br.com.juridora.autorizacao.aplicacao.consulta.ConsultarPermissoesDoGrupoCasoDeUso;
import br.com.juridora.autorizacao.aplicacao.consulta.ConsultarPermissoesDoUsuarioCasoDeUso;
import org.springframework.stereotype.Service;

/**
 * Implementa a {@link AutorizacaoApi} delegando a um caso de uso por operação, para que
 * cada caso de uso continue com uma responsabilidade só.
 */
@Service
class AutorizacaoFachada implements AutorizacaoApi {

	private final CriarGruposPadraoCasoDeUso criarGruposPadrao;

	private final ConsultarPermissoesDoGrupoCasoDeUso consultarPermissoes;

	private final ConsultarGruposCasoDeUso consultarGrupos;

	private final ConsultarPermissoesDoUsuarioCasoDeUso consultarDoUsuario;

	private final DefinirPermissoesIndividuaisCasoDeUso definirIndividuais;

	AutorizacaoFachada(CriarGruposPadraoCasoDeUso criarGruposPadrao,
			ConsultarPermissoesDoGrupoCasoDeUso consultarPermissoes, ConsultarGruposCasoDeUso consultarGrupos,
			ConsultarPermissoesDoUsuarioCasoDeUso consultarDoUsuario,
			DefinirPermissoesIndividuaisCasoDeUso definirIndividuais) {
		this.criarGruposPadrao = criarGruposPadrao;
		this.consultarPermissoes = consultarPermissoes;
		this.consultarGrupos = consultarGrupos;
		this.consultarDoUsuario = consultarDoUsuario;
		this.definirIndividuais = definirIndividuais;
	}

	@Override
	public UUID criarGruposPadrao() {
		return criarGruposPadrao.criarGruposPadrao();
	}

	@Override
	public Set<String> permissoesDoGrupo(UUID grupoId) {
		return consultarPermissoes.permissoesDoGrupo(grupoId);
	}

	@Override
	public boolean grupoExiste(UUID grupoId) {
		return consultarGrupos.existe(grupoId);
	}

	@Override
	public boolean ehGrupoProprietario(UUID grupoId) {
		return consultarGrupos.ehProprietario(grupoId);
	}

	@Override
	public Set<String> permissoesEfetivas(UUID grupoId, UUID usuarioId) {
		return consultarDoUsuario.efetivas(grupoId, usuarioId);
	}

	@Override
	public PermissoesDoUsuario permissoesDoUsuario(UUID grupoId, UUID usuarioId) {
		return consultarDoUsuario.detalhar(grupoId, usuarioId);
	}

	@Override
	public PermissoesDoUsuario definirPermissoesIndividuais(UUID grupoId, UUID usuarioId,
			Collection<String> concedidas, Collection<String> revogadas, Collection<String> doExecutor) {
		return definirIndividuais.definir(grupoId, usuarioId, concedidas, revogadas, doExecutor);
	}

}
