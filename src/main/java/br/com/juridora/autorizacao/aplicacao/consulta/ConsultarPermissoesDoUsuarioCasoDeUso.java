package br.com.juridora.autorizacao.aplicacao.consulta;

import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.autorizacao.PermissoesDoUsuario;
import br.com.juridora.autorizacao.dominio.modelo.Grupo;
import br.com.juridora.autorizacao.dominio.modelo.Permissao;
import br.com.juridora.autorizacao.dominio.modelo.PermissaoIndividual;
import br.com.juridora.autorizacao.dominio.repositorio.GrupoRepositorio;
import br.com.juridora.autorizacao.dominio.repositorio.PermissaoIndividualRepositorio;
import br.com.juridora.autorizacao.dominio.servico.PermissoesEfetivas;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Permissões efetivas de um usuário (RN06, HU30): grupo + concedidas − revogadas. Viram a claim
 * {@code permissoes} do token no login (HU06) e aparecem no perfil. Quem chama (a identidade)
 * informa o grupo do usuário; esta classe não conhece os usuários.
 */
@Service
public class ConsultarPermissoesDoUsuarioCasoDeUso {

	private final GrupoRepositorio grupos;

	private final PermissaoIndividualRepositorio individuais;

	private final TenantContext tenantContext;

	ConsultarPermissoesDoUsuarioCasoDeUso(GrupoRepositorio grupos, PermissaoIndividualRepositorio individuais,
			TenantContext tenantContext) {
		this.grupos = grupos;
		this.individuais = individuais;
		this.tenantContext = tenantContext;
	}

	/** Os códigos das permissões efetivas do usuário. */
	@Transactional(readOnly = true)
	public Set<String> efetivas(UUID grupoId, UUID usuarioId) {
		return Set.copyOf(detalhar(grupoId, usuarioId).efetivas());
	}

	/** As permissões do grupo, as exceções e as efetivas. */
	@Transactional(readOnly = true)
	public PermissoesDoUsuario detalhar(UUID grupoId, UUID usuarioId) {
		// Falha cedo (TenantNaoDefinidoException): sem tenant o RLS devolveria vazio, escondendo o erro.
		tenantContext.tenantAtual();
		return montar(grupos.buscar(grupoId).orElse(null), usuarioId, individuais.doUsuario(usuarioId));
	}

	/** Monta a resposta a partir do grupo e das exceções já carregados. */
	public static PermissoesDoUsuario montar(Grupo grupo, UUID usuarioId, Collection<PermissaoIndividual> excecoes) {
		Set<Permissao> concedidas = EnumSet.noneOf(Permissao.class);
		Set<Permissao> revogadas = EnumSet.noneOf(Permissao.class);
		excecoes.forEach(excecao -> (excecao.ehConcedida() ? concedidas : revogadas).add(excecao.getPermissao()));
		List<String> doGrupo = grupo == null ? List.of() : Permissao.codigos(grupo.getPermissoes());
		return new PermissoesDoUsuario(usuarioId, grupo == null ? null : grupo.getId(), doGrupo,
				Permissao.codigos(concedidas), Permissao.codigos(revogadas),
				Permissao.codigos(PermissoesEfetivas.calcular(grupo, excecoes)));
	}

}
