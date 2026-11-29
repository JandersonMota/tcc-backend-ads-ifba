package br.com.juridora.processo.aplicacao.casodeuso;

import java.time.Clock;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.identidade.IdentidadeApi;
import br.com.juridora.identidade.UsuarioResumo;
import br.com.juridora.processo.ProcessoAdvogadosAlteradosEvent;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.ProcessoNaoEncontradoException;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Substitui os advogados responsáveis por um processo (HU15, RF12, RN12), em qualquer status do
 * processo. Lista vazia retira todos.
 * <p>
 * Qualquer usuário ativo do escritório pode ser responsável, qualquer que seja o grupo; quem já
 * era responsável continua, mesmo desativado.
 */
@Service
public class DefinirAdvogadosDoProcessoCasoDeUso {

	private final ProcessoRepositorio processos;

	private final IdentidadeApi identidadeApi;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	DefinirAdvogadosDoProcessoCasoDeUso(ProcessoRepositorio processos, IdentidadeApi identidadeApi,
			TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio) {
		this.processos = processos;
		this.identidadeApi = identidadeApi;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
	}

	/**
	 * @return os advogados responsáveis depois da mudança, em ordem de nome
	 * @throws ProcessoNaoEncontradoException se o processo não existir ou for de outro escritório
	 * @throws AdvogadoNaoVinculavelException se um usuário novo não existir no escritório ou estiver desativado
	 * @throws br.com.juridora.compartilhado.excecao.ValidacaoException se a lista for nula ou passar do máximo
	 */
	@Transactional
	public List<UsuarioResumo> definir(UUID processoId, Set<UUID> usuarioIds) {
		Processo processo = processos.buscarParaAlterar(processoId).orElseThrow(ProcessoNaoEncontradoException::new);
		Set<UUID> anteriores = processo.getAdvogadoIds();
		if (usuarioIds != null) {
			Set<UUID> novos = new HashSet<>(usuarioIds);
			novos.removeAll(anteriores);
			novos.remove(null);
			garantirVinculaveis(novos);
		}
		if (processo.definirAdvogados(usuarioIds)) {
			processos.atualizar(processo);
			eventos.publishEvent(new ProcessoAdvogadosAlteradosEvent(tenantContext.tenantAtual(), processoId,
					anteriores, processo.getAdvogadoIds(), tenantContext.usuarioAtual(), relogio.instant()));
		}
		return identidadeApi.usuarios(processo.getAdvogadoIds());
	}

	private void garantirVinculaveis(Set<UUID> novos) {
		if (novos.isEmpty()) {
			return;
		}
		Map<UUID, UsuarioResumo> encontrados = identidadeApi.usuarios(novos).stream()
				.collect(Collectors.toMap(UsuarioResumo::id, Function.identity()));
		novos.stream().sorted().forEach(id -> {
			UsuarioResumo usuario = encontrados.get(id);
			if (usuario == null) {
				throw AdvogadoNaoVinculavelException.inexistente(id);
			}
			if (!usuario.ativo()) {
				throw AdvogadoNaoVinculavelException.desativado(id);
			}
		});
	}

}
