package br.com.juridora.notificacao.dominio;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Notificação de um usuário na central do sistema (HU34, RF37). Nasce de um evento de outro módulo
 * e aponta para o registro só pelo ID ({@link #getEntidade() entidade}, {@link #getEntidadeId()} e,
 * para um prazo, uma audiência ou um comentário, {@link #getItemId()}). A mensagem é montada na
 * hora, com os dados de então, e não muda. Quem causou fica em {@code created_by}; só a leitura
 * muda depois.
 */
@Entity
@Table(name = "notificacao")
public class Notificacao extends EntidadeTenant {

	public static final int TAMANHO_MENSAGEM = 500;

	@Column(name = "destinatario_id", nullable = false, updatable = false)
	private UUID destinatarioId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 40, updatable = false)
	private TipoNotificacao tipo;

	@Column(nullable = false, length = TAMANHO_MENSAGEM, updatable = false)
	private String mensagem;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20, updatable = false)
	private EntidadeNotificada entidade;

	@Column(name = "entidade_id", nullable = false, updatable = false)
	private UUID entidadeId;

	@Column(name = "item_id", updatable = false)
	private UUID itemId;

	@Column(name = "ocorrida_em", nullable = false, updatable = false)
	private Instant ocorridaEm;

	@Column(name = "lida_em")
	private Instant lidaEm;

	protected Notificacao() {
	}

	/**
	 * @param entidadeId a atividade ou o processo, conforme o tipo
	 * @param itemId     o prazo, a audiência ou o comentário, quando houver
	 * @param ocorridaEm quando o evento aconteceu
	 */
	public Notificacao(UUID destinatarioId, TipoNotificacao tipo, String mensagem, UUID entidadeId, UUID itemId,
			Instant ocorridaEm) {
		this.destinatarioId = Objects.requireNonNull(destinatarioId, "destinatário é obrigatório");
		this.tipo = Objects.requireNonNull(tipo, "tipo é obrigatório");
		this.mensagem = mensagem(mensagem);
		this.entidade = tipo.entidade();
		this.entidadeId = Objects.requireNonNull(entidadeId, "entidade é obrigatória");
		this.itemId = itemId;
		this.ocorridaEm = Objects.requireNonNull(ocorridaEm, "momento é obrigatório");
	}

	/**
	 * Texto numa linha só, sem espaços repetidos; longo demais, termina em reticências. A mensagem
	 * leva dados digitados pelos usuários (título da atividade, texto do comentário): quem exibe
	 * deve tratá-la como texto, não como HTML.
	 */
	static String mensagem(String texto) {
		String limpo = Objects.requireNonNull(texto, "mensagem é obrigatória").replaceAll("\\s+", " ").strip();
		if (limpo.isEmpty()) {
			throw new IllegalArgumentException("mensagem é obrigatória");
		}
		if (limpo.length() <= TAMANHO_MENSAGEM) {
			return limpo;
		}
		int fim = TAMANHO_MENSAGEM - 1;
		if (Character.isHighSurrogate(limpo.charAt(fim - 1))) {
			fim--;
		}
		return limpo.substring(0, fim).stripTrailing() + "…";
	}

	/** @return {@code false} se já estava lida (a data da primeira leitura fica) */
	public boolean marcarComoLida(Instant agora) {
		if (lidaEm != null) {
			return false;
		}
		lidaEm = Objects.requireNonNull(agora);
		return true;
	}

	public boolean isLida() {
		return lidaEm != null;
	}

	public UUID getDestinatarioId() {
		return destinatarioId;
	}

	public TipoNotificacao getTipo() {
		return tipo;
	}

	public String getMensagem() {
		return mensagem;
	}

	public EntidadeNotificada getEntidade() {
		return entidade;
	}

	public UUID getEntidadeId() {
		return entidadeId;
	}

	public UUID getItemId() {
		return itemId;
	}

	public Instant getOcorridaEm() {
		return ocorridaEm;
	}

	public Instant getLidaEm() {
		return lidaEm;
	}

	@Override
	public String toString() {
		return "Notificacao[" + getId() + ", " + tipo + "]";
	}

}
