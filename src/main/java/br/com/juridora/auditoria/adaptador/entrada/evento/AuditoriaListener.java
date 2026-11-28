package br.com.juridora.auditoria.adaptador.entrada.evento;

import java.time.Instant;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.auditoria.aplicacao.RegistrarAuditoriaServico;
import br.com.juridora.auditoria.dominio.AcaoAuditoria;
import br.com.juridora.auditoria.dominio.NovoRegistroAuditoria;
import br.com.juridora.autorizacao.GrupoCriadoEvent;
import br.com.juridora.autorizacao.GrupoExcluidoEvent;
import br.com.juridora.autorizacao.GrupoRenomeadoEvent;
import br.com.juridora.autorizacao.PermissoesDoGrupoAlteradasEvent;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.escritorio.EscritorioCadastradoEvent;
import br.com.juridora.identidade.UsuarioAlteradoEvent;
import br.com.juridora.identidade.UsuarioCadastradoEvent;
import br.com.juridora.identidade.UsuarioDesativadoEvent;
import br.com.juridora.identidade.UsuarioGrupoAlteradoEvent;
import br.com.juridora.identidade.UsuarioReativadoEvent;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Adaptador de entrada da auditoria (HU12, ADR-007): converte cada evento de domínio em um
 * registro com quem, quando, o quê e os valores antes e depois (RN24).
 * <p>
 * Roda depois do commit da operação, em outra thread ({@code @Async}): falha ao auditar não
 * desfaz nem atrasa a operação. A entrega fica no Event Publication Registry do Spring
 * Modulith; se a gravação falhar, a publicação continua pendente e é reentregue ao reiniciar
 * (a gravação ignora o mesmo fato repetido). Sem JWT nesta thread, o tenant vem do evento.
 */
@Component
class AuditoriaListener {

	private final TenantContext tenantContext;
	private final RegistrarAuditoriaServico registrar;

	AuditoriaListener(TenantContext tenantContext, RegistrarAuditoriaServico registrar) {
		this.tenantContext = tenantContext;
		this.registrar = registrar;
	}

	// ------------------------------------------------------------ escritorio

	@Async
	@TransactionalEventListener
	void aoCadastrarEscritorio(EscritorioCadastradoEvent evento) {
		// Cadastro público: ainda não existe usuário. O USUARIO_CADASTRADO do proprietário,
		// gravado na mesma transação, identifica quem fez.
		registrar(evento.tenantId(), null, AcaoAuditoria.ESCRITORIO_CADASTRADO, evento.tenantId(),
				evento.ocorridoEm(), null, dados("nome", evento.nome()));
	}

	// ------------------------------------------------------------ identidade

	@Async
	@TransactionalEventListener
	void aoCadastrarUsuario(UsuarioCadastradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_CADASTRADO, evento.usuarioId(),
				evento.ocorridoEm(), null, dados("nome", evento.nome(), "email", evento.email(),
						"grupoId", evento.grupoId(), "proprietario", evento.proprietario(), "ativo", true));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarUsuario(UsuarioAlteradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_ALTERADO, evento.usuarioId(),
				evento.ocorridoEm(), dados("nome", evento.nomeAnterior(), "email", evento.emailAnterior()),
				dados("nome", evento.nomeNovo(), "email", evento.emailNovo()));
	}

	@Async
	@TransactionalEventListener
	void aoTrocarGrupo(UsuarioGrupoAlteradoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_GRUPO_ALTERADO, evento.usuarioId(),
				evento.ocorridoEm(), dados("grupoId", evento.grupoAnteriorId()), dados("grupoId", evento.grupoNovoId()));
	}

	@Async
	@TransactionalEventListener
	void aoDesativarUsuario(UsuarioDesativadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_DESATIVADO, evento.usuarioId(),
				evento.ocorridoEm(), dados("ativo", true), dados("ativo", false));
	}

	@Async
	@TransactionalEventListener
	void aoReativarUsuario(UsuarioReativadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.USUARIO_REATIVADO, evento.usuarioId(),
				evento.ocorridoEm(), dados("ativo", false), dados("ativo", true));
	}

	// ----------------------------------------------------------- autorizacao

	@Async
	@TransactionalEventListener
	void aoCriarGrupo(GrupoCriadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.GRUPO_CRIADO, evento.grupoId(),
				evento.ocorridoEm(), null, dados("nome", evento.nome(), "permissoes", ordenadas(evento.permissoes())));
	}

	@Async
	@TransactionalEventListener
	void aoRenomearGrupo(GrupoRenomeadoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.GRUPO_RENOMEADO, evento.grupoId(),
				evento.ocorridoEm(), dados("nome", evento.nomeAnterior()), dados("nome", evento.nomeNovo()));
	}

	@Async
	@TransactionalEventListener
	void aoAlterarPermissoes(PermissoesDoGrupoAlteradasEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.GRUPO_PERMISSOES_ALTERADAS,
				evento.grupoId(), evento.ocorridoEm(), dados("permissoes", ordenadas(evento.anteriores())),
				dados("permissoes", ordenadas(evento.atuais())));
	}

	@Async
	@TransactionalEventListener
	void aoExcluirGrupo(GrupoExcluidoEvent evento) {
		registrar(evento.tenantId(), evento.executadoPor(), AcaoAuditoria.GRUPO_EXCLUIDO, evento.grupoId(),
				evento.ocorridoEm(), dados("nome", evento.nome()), null);
	}

	// ----------------------------------------------------------------- apoio

	private void registrar(UUID tenantId, UUID usuarioId, AcaoAuditoria acao, UUID entidadeId, Instant ocorridoEm,
			Map<String, Object> antes, Map<String, Object> depois) {
		tenantContext.executarComo(tenantId, usuarioId, () -> registrar
				.registrar(new NovoRegistroAuditoria(usuarioId, acao, entidadeId, ocorridoEm, antes, depois)));
	}

	/** Pares campo, valor, na ordem informada; UUIDs viram texto. */
	private static Map<String, Object> dados(Object... camposEValores) {
		Map<String, Object> dados = new LinkedHashMap<>();
		for (int i = 0; i < camposEValores.length; i += 2) {
			Object valor = camposEValores[i + 1];
			dados.put((String) camposEValores[i], valor instanceof UUID uuid ? uuid.toString() : valor);
		}
		return dados;
	}

	private static List<String> ordenadas(Collection<String> permissoes) {
		return permissoes.stream().sorted().toList();
	}

}
