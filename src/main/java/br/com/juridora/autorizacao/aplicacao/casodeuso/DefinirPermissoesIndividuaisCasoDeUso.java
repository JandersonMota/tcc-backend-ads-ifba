package br.com.juridora.autorizacao.aplicacao.casodeuso;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.autorizacao.PermissoesDoUsuario;
import br.com.juridora.autorizacao.PermissoesIndividuaisAlteradasEvent;
import br.com.juridora.autorizacao.aplicacao.consulta.ConsultarPermissoesDoUsuarioCasoDeUso;
import br.com.juridora.autorizacao.dominio.modelo.Grupo;
import br.com.juridora.autorizacao.dominio.modelo.Permissao;
import br.com.juridora.autorizacao.dominio.modelo.PermissaoIndividual;
import br.com.juridora.autorizacao.dominio.modelo.TipoPermissaoIndividual;
import br.com.juridora.autorizacao.dominio.repositorio.GrupoRepositorio;
import br.com.juridora.autorizacao.dominio.repositorio.PermissaoIndividualRepositorio;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Substitui as permissões individuais de um usuário (HU30, RF07, RN06): as concedidas e as
 * revogadas, cada uma o conjunto inteiro ({@code []} limpa). Redundantes com o grupo são aceitas e
 * guardadas (decisão do autor em 02/12/2026); a mesma permissão nas duas listas é inválida. Vale
 * no próximo login do usuário, como as permissões do grupo (decisão do autor em 02/12/2026).
 * <p>
 * Quem chama (a identidade) confere que o usuário existe no escritório, não é o proprietário e o
 * trava até o fim da transação; esta classe não conhece os usuários.
 */
@Service
public class DefinirPermissoesIndividuaisCasoDeUso {

	private final GrupoRepositorio grupos;

	private final PermissaoIndividualRepositorio individuais;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	DefinirPermissoesIndividuaisCasoDeUso(GrupoRepositorio grupos, PermissaoIndividualRepositorio individuais,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.grupos = grupos;
		this.individuais = individuais;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @param doExecutor as autoridades de quem altera: só concede ou revoga o que ele tem
	 * @throws ValidacaoException se uma lista faltar, uma permissão não existir ou aparecer nas duas listas
	 * @throws br.com.juridora.compartilhado.excecao.AcessoNegadoException se uma permissão alterada faltar a quem altera
	 */
	@Transactional
	public PermissoesDoUsuario definir(UUID grupoId, UUID usuarioId, Collection<String> concedidas,
			Collection<String> revogadas, Collection<String> doExecutor) {
		if (concedidas == null || revogadas == null) {
			throw new ValidacaoException("Informe as permissões concedidas e as revogadas (use [] para nenhuma).");
		}
		Set<Permissao> novasConcedidas = Permissao.dosCodigos(concedidas);
		Set<Permissao> novasRevogadas = Permissao.dosCodigos(revogadas);
		Set<Permissao> nasDuas = EnumSet.noneOf(Permissao.class);
		nasDuas.addAll(novasConcedidas);
		nasDuas.retainAll(novasRevogadas);
		if (!nasDuas.isEmpty()) {
			throw new ValidacaoException("Uma permissão não pode ser concedida e revogada ao mesmo tempo: "
					+ String.join(", ", Permissao.codigos(nasDuas)) + ".");
		}

		List<PermissaoIndividual> atuais = individuais.doUsuario(usuarioId);
		Set<Permissao> concedidasAnteriores = doTipo(atuais, TipoPermissaoIndividual.CONCEDIDA);
		Set<Permissao> revogadasAnteriores = doTipo(atuais, TipoPermissaoIndividual.REVOGADA);
		Grupo grupo = grupos.buscar(grupoId).orElse(null);
		if (concedidasAnteriores.equals(novasConcedidas) && revogadasAnteriores.equals(novasRevogadas)) {
			return ConsultarPermissoesDoUsuarioCasoDeUso.montar(grupo, usuarioId, atuais);
		}
		Set<Permissao> alteradas = Permissao.diferenca(concedidasAnteriores, novasConcedidas);
		alteradas.addAll(Permissao.diferenca(revogadasAnteriores, novasRevogadas));
		Permissao.conferirAlcance(alteradas, doExecutor);

		List<PermissaoIndividual> novas = new ArrayList<>();
		novasConcedidas.forEach(p -> novas.add(new PermissaoIndividual(usuarioId, p, TipoPermissaoIndividual.CONCEDIDA)));
		novasRevogadas.forEach(p -> novas.add(new PermissaoIndividual(usuarioId, p, TipoPermissaoIndividual.REVOGADA)));
		individuais.substituir(usuarioId, novas);
		eventos.publishEvent(new PermissoesIndividuaisAlteradasEvent(tenantContext.tenantAtual(), usuarioId,
				Set.copyOf(Permissao.codigos(concedidasAnteriores)), Set.copyOf(Permissao.codigos(revogadasAnteriores)),
				Set.copyOf(Permissao.codigos(novasConcedidas)), Set.copyOf(Permissao.codigos(novasRevogadas)),
				tenantContext.usuarioAtual(), relogio.instant()));
		return ConsultarPermissoesDoUsuarioCasoDeUso.montar(grupo, usuarioId, novas);
	}

	private static Set<Permissao> doTipo(List<PermissaoIndividual> excecoes, TipoPermissaoIndividual tipo) {
		Set<Permissao> permissoes = EnumSet.noneOf(Permissao.class);
		excecoes.stream().filter(excecao -> excecao.getTipo() == tipo).forEach(e -> permissoes.add(e.getPermissao()));
		return permissoes;
	}

}
