package br.com.juridora.atividade.dominio.modelo;

import java.util.Objects;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Comentário de uma atividade (HU29, RF22). Imutável (decisão do autor em 02/12/2026): não é
 * editado nem excluído, e sai junto com a atividade.
 * <p>
 * Agregado próprio, ligado à {@link Atividade} pelo ID (como a movimentação ao processo, HU16):
 * uma atividade acumula comentários sem limite, e carregá-los a cada mudança na atividade não
 * escala. Nasce em {@link Atividade#comentar}. O autor e o momento ficam nas colunas de controle
 * ({@code created_by}, {@code created_at}).
 */
@Entity
@Table(name = "atividade_comentario")
public class ComentarioAtividade extends EntidadeTenant {

	public static final int TAMANHO_TEXTO = 5000;

	@Column(name = "atividade_id", nullable = false, updatable = false)
	private UUID atividadeId;

	@Column(nullable = false, length = TAMANHO_TEXTO, updatable = false)
	private String texto;

	protected ComentarioAtividade() {
	}

	/** @throws ValidacaoException se o texto for vazio ou longo demais */
	ComentarioAtividade(UUID atividadeId, String texto) {
		this.atividadeId = Objects.requireNonNull(atividadeId, "atividade é obrigatória");
		if (texto == null || texto.isBlank()) {
			throw new ValidacaoException("O texto do comentário é obrigatório.");
		}
		String limpo = texto.strip();
		if (limpo.length() > TAMANHO_TEXTO) {
			throw new ValidacaoException("O comentário deve ter até " + TAMANHO_TEXTO + " caracteres.");
		}
		this.texto = limpo;
	}

	public UUID getAtividadeId() {
		return atividadeId;
	}

	public String getTexto() {
		return texto;
	}

	@Override
	public String toString() {
		return "ComentarioAtividade[id=" + getId() + "]";
	}

}
