package br.com.juridora.atividade.dominio.modelo;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Atividade do escritório (HU18, RF18): uma tarefa com título, prioridade e prazo, ligada ou não a
 * um cliente e a um processo. Agregado do módulo atividade.
 * <p>
 * Cliente e processo são de outros módulos e ficam só pelo ID, sem chave estrangeira; os dois são
 * opcionais e independentes (decisão do autor em 29/11/2026). Quem chama confere, pelas APIs
 * deles, que os vínculos novos existem. Se o cliente ou o processo for excluído, a atividade fica
 * e perde o vínculo.
 * <p>
 * Nasce {@link StatusAtividade#A_FAZER}, com quem a criou como responsável: delegar a outro
 * usuário é a HU19 e mudar o status, a HU20 ({@link #aplicar}). Concluída e cancelada não são
 * editadas nem delegadas. Quem criou e quando ficam nas colunas de controle
 * ({@code created_by}, {@code created_at}).
 * <p>
 * Delegada a uma {@link Equipe} (HU28), a atividade fica na fila da equipe, sem responsável, até
 * um membro {@linkplain #assumir assumi-la}; depois continua na equipe. Sempre há responsável ou
 * equipe (ou os dois).
 */
@Entity
@Table(name = "atividade")
public class Atividade extends EntidadeTenant {

	public static final int TAMANHO_TITULO = 200;
	public static final int TAMANHO_DESCRICAO = 5000;
	public static final int TAMANHO_TIPO = 60;

	@Column(nullable = false, length = TAMANHO_TITULO)
	private String titulo;

	@Column(length = TAMANHO_DESCRICAO)
	private String descricao;

	/** Texto livre (ex.: petição, reunião, diligência); um cadastro de tipos pode vir depois. */
	@Column(length = TAMANHO_TIPO)
	private String tipo;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatusAtividade status;

	/** Status antes do bloqueio (RN15); só preenchido quando a atividade está bloqueada (HU20). */
	@Enumerated(EnumType.STRING)
	@Column(name = "status_anterior", length = 20)
	private StatusAtividade statusAnterior;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private Prioridade prioridade;

	/** Vazio só enquanto a atividade está na fila de uma equipe (HU28). */
	@Column(name = "responsavel_id")
	private UUID responsavelId;

	/** Equipe a que a atividade foi delegada (HU28); do mesmo módulo, só pelo ID. */
	@Column(name = "equipe_id")
	private UUID equipeId;

	@Column(name = "cliente_id")
	private UUID clienteId;

	@Column(name = "processo_id")
	private UUID processoId;

	private LocalDate prazo;

	protected Atividade() {
	}

	/**
	 * Atividade nova, a fazer, sob a responsabilidade de quem a criou.
	 *
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public Atividade(String titulo, String descricao, String tipo, Prioridade prioridade, LocalDate prazo,
			UUID clienteId, UUID processoId, UUID criadorId) {
		preencher(titulo, descricao, tipo, prioridade, prazo, clienteId, processoId);
		this.responsavelId = Objects.requireNonNull(criadorId, "criador é obrigatório");
		this.status = StatusAtividade.A_FAZER;
	}

	/**
	 * Substitui os dados da atividade, inclusive os vínculos ({@code null} desvincula). Status e
	 * responsável não mudam aqui.
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws ValidacaoException se algum dado for inválido
	 * @throws AtividadeFinalizadaException se a atividade estiver concluída ou cancelada (HU20)
	 */
	public boolean alterar(String titulo, String descricao, String tipo, Prioridade prioridade, LocalDate prazo,
			UUID clienteId, UUID processoId) {
		exigirNaoFinalizada("editada");
		Object[] antes = { this.titulo, this.descricao, this.tipo, this.prioridade, this.prazo, this.clienteId,
				this.processoId };
		preencher(titulo, descricao, tipo, prioridade, prazo, clienteId, processoId);
		Object[] depois = { this.titulo, this.descricao, this.tipo, this.prioridade, this.prazo, this.clienteId,
				this.processoId };
		return !Arrays.equals(antes, depois);
	}

	/**
	 * Passa a atividade para outro responsável (HU19, RF19), sem equipe. Quem chama confere antes
	 * que ele é usuário ativo do escritório (RN16). O status não muda.
	 *
	 * @return {@code true} se algo mudou
	 * @throws AtividadeFinalizadaException se a atividade estiver concluída ou cancelada
	 */
	public boolean delegar(UUID novoResponsavel) {
		return delegar(Objects.requireNonNull(novoResponsavel, "responsável é obrigatório"), null);
	}

	/**
	 * Delega a atividade a um usuário, a uma equipe ou a um membro dela (HU19, HU28). Só a equipe:
	 * a atividade vai para a fila dela, sem responsável. Só o usuário: sai da equipe. Os dois: o
	 * usuário é o responsável dentro da equipe. Quem chama confere antes o usuário (RN16), a equipe
	 * e, com os dois, que o usuário é membro. O status não muda.
	 *
	 * @return {@code true} se o responsável ou a equipe mudou
	 * @throws ValidacaoException se nenhum dos dois for informado
	 * @throws AtividadeFinalizadaException se a atividade estiver concluída ou cancelada
	 */
	public boolean delegar(UUID novoResponsavel, UUID novaEquipe) {
		if (novoResponsavel == null && novaEquipe == null) {
			throw new ValidacaoException("Informe o responsável (responsavelId), a equipe (equipeId) ou os dois.");
		}
		if (Objects.equals(novoResponsavel, responsavelId) && Objects.equals(novaEquipe, equipeId)) {
			return false;
		}
		exigirNaoFinalizada("delegada");
		responsavelId = novoResponsavel;
		equipeId = novaEquipe;
		return true;
	}

	/**
	 * Um membro da equipe assume a atividade que está na fila dela (HU28) e passa a ser o
	 * responsável; a atividade continua na equipe. Quem chama confere que o usuário é membro.
	 * Assumir de novo a que já é dele não muda nada.
	 *
	 * @return {@code true} se o responsável mudou
	 * @throws AtividadeNaoAssumivelException se a atividade não for de equipe ou já tiver responsável
	 * @throws AtividadeFinalizadaException se a atividade estiver concluída ou cancelada
	 */
	public boolean assumir(UUID usuarioId) {
		Objects.requireNonNull(usuarioId, "usuário é obrigatório");
		if (equipeId == null) {
			throw AtividadeNaoAssumivelException.semEquipe();
		}
		if (usuarioId.equals(responsavelId)) {
			return false;
		}
		if (responsavelId != null) {
			throw AtividadeNaoAssumivelException.jaAssumida();
		}
		exigirNaoFinalizada("assumida");
		responsavelId = usuarioId;
		return true;
	}

	/**
	 * Novo comentário nesta atividade (HU29, RF22), em qualquer status: concluída e cancelada
	 * também recebem comentários. O autor é quem grava ({@code created_by}).
	 *
	 * @throws ValidacaoException se o texto for vazio ou longo demais
	 */
	public ComentarioAtividade comentar(String texto) {
		return new ComentarioAtividade(Objects.requireNonNull(getId(), "atividade ainda não gravada"), texto);
	}

	/** Está na fila da equipe, à espera de um membro que a assuma? */
	public boolean naFilaDaEquipe() {
		return equipeId != null && responsavelId == null;
	}

	/**
	 * Muda o status pelo fluxo da RN15 (HU20, RF20). Ao bloquear, guarda o status atual; ao
	 * desbloquear, volta exatamente a ele. Pedir a ação cujo destino já é o status atual (ex.:
	 * concluir uma concluída) não é erro e não muda nada.
	 *
	 * @return {@code true} se o status mudou
	 * @throws TransicaoDeStatusInvalidaException se a ação não valer para o status atual
	 */
	public boolean aplicar(AcaoDeStatus acao) {
		Objects.requireNonNull(acao, "ação é obrigatória");
		StatusAtividade destino = switch (acao) {
			case INICIAR -> transicao(acao, StatusAtividade.EM_ANDAMENTO, StatusAtividade.A_FAZER);
			case CONCLUIR -> transicao(acao, StatusAtividade.CONCLUIDA, StatusAtividade.EM_ANDAMENTO);
			case REABRIR -> transicao(acao, StatusAtividade.REFAZER, StatusAtividade.CONCLUIDA);
			case RETOMAR -> transicao(acao, StatusAtividade.EM_ANDAMENTO, StatusAtividade.REFAZER);
			case BLOQUEAR -> transicao(acao, StatusAtividade.BLOQUEADA, StatusAtividade.A_FAZER,
					StatusAtividade.EM_ANDAMENTO, StatusAtividade.REFAZER);
			case CANCELAR -> transicao(acao, StatusAtividade.CANCELADA, StatusAtividade.A_FAZER,
					StatusAtividade.EM_ANDAMENTO, StatusAtividade.REFAZER, StatusAtividade.BLOQUEADA);
			case DESBLOQUEAR -> {
				if (status != StatusAtividade.BLOQUEADA) {
					throw new TransicaoDeStatusInvalidaException(acao, status);
				}
				yield statusAnterior;
			}
		};
		if (destino == status) {
			return false;
		}
		statusAnterior = destino == StatusAtividade.BLOQUEADA ? status : null;
		status = destino;
		return true;
	}

	/** O destino da ação se o status atual for uma das origens (ou já for o destino). */
	private StatusAtividade transicao(AcaoDeStatus acao, StatusAtividade destino, StatusAtividade... origens) {
		if (status != destino && !List.of(origens).contains(status)) {
			throw new TransicaoDeStatusInvalidaException(acao, status);
		}
		return destino;
	}

	private void exigirNaoFinalizada(String operacao) {
		if (status == StatusAtividade.CONCLUIDA || status == StatusAtividade.CANCELADA) {
			throw new AtividadeFinalizadaException(status, operacao);
		}
	}

	private void preencher(String titulo, String descricao, String tipo, Prioridade prioridade, LocalDate prazo,
			UUID clienteId, UUID processoId) {
		if (titulo == null || titulo.isBlank()) {
			throw new ValidacaoException("O título da atividade é obrigatório.");
		}
		if (prioridade == null) {
			throw new ValidacaoException("A prioridade da atividade é obrigatória (ALTA, MEDIA ou BAIXA).");
		}
		String tituloLimpo = texto(titulo, TAMANHO_TITULO, "O título");
		String descricaoLimpa = texto(descricao, TAMANHO_DESCRICAO, "A descrição");
		String tipoLimpo = texto(tipo, TAMANHO_TIPO, "O tipo");
		this.titulo = tituloLimpo;
		this.descricao = descricaoLimpa;
		this.tipo = tipoLimpo;
		this.prioridade = prioridade;
		this.prazo = prazo;
		this.clienteId = clienteId;
		this.processoId = processoId;
	}

	private static String texto(String valor, int tamanho, String campo) {
		if (valor == null || valor.isBlank()) {
			return null;
		}
		String limpo = valor.strip();
		if (limpo.length() > tamanho) {
			throw new ValidacaoException(campo + " da atividade deve ter até " + tamanho + " caracteres.");
		}
		return limpo;
	}

	public String getTitulo() {
		return titulo;
	}

	public String getDescricao() {
		return descricao;
	}

	public String getTipo() {
		return tipo;
	}

	public StatusAtividade getStatus() {
		return status;
	}

	public StatusAtividade getStatusAnterior() {
		return statusAnterior;
	}

	public Prioridade getPrioridade() {
		return prioridade;
	}

	public UUID getResponsavelId() {
		return responsavelId;
	}

	public UUID getEquipeId() {
		return equipeId;
	}

	public UUID getClienteId() {
		return clienteId;
	}

	public UUID getProcessoId() {
		return processoId;
	}

	public LocalDate getPrazo() {
		return prazo;
	}

	@Override
	public String toString() {
		return "Atividade[id=" + getId() + ", status=" + status + "]";
	}

}
