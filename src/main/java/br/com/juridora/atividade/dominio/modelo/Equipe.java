package br.com.juridora.atividade.dominio.modelo;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

/**
 * Equipe do escritório (HU28, RF21): um conjunto de usuários (ex.: Equipe Trabalhista) que pode
 * receber atividades. Agregado do módulo atividade, ligado às atividades só pelo ID.
 * <p>
 * Os membros são usuários da identidade, guardados só pelo ID; quem chama confere, pela API da
 * identidade, que os novos existem e estão ativos. Quem já era membro continua, mesmo desativado.
 * O nome tem até {@value #TAMANHO_NOME} caracteres e é único no escritório sem diferenciar
 * maiúsculas (índice {@code ux_equipe_tenant_nome}, V20).
 */
@Entity
@Table(name = "equipe")
public class Equipe extends EntidadeTenant {

	public static final int TAMANHO_NOME = 100;
	public static final int TAMANHO_DESCRICAO = 500;

	/** Máximo de membros de uma equipe. */
	public static final int MAXIMO_MEMBROS = 100;

	@Column(nullable = false, length = TAMANHO_NOME)
	private String nome;

	@Column(length = TAMANHO_DESCRICAO)
	private String descricao;

	@ElementCollection(fetch = FetchType.EAGER)
	@CollectionTable(name = "equipe_membro", joinColumns = @JoinColumn(name = "equipe_id"))
	@Column(name = "usuario_id", nullable = false)
	private Set<UUID> membroIds = new HashSet<>();

	protected Equipe() {
	}

	/**
	 * Equipe nova com os membros informados (vazio é permitido).
	 *
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public Equipe(String nome, String descricao, Set<UUID> membroIds) {
		preencher(nome, descricao);
		definirMembros(membroIds);
	}

	/**
	 * Substitui o nome e a descrição.
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public boolean alterar(String nome, String descricao) {
		String nomeAnterior = this.nome;
		String descricaoAnterior = this.descricao;
		preencher(nome, descricao);
		return !Objects.equals(nomeAnterior, this.nome) || !Objects.equals(descricaoAnterior, this.descricao);
	}

	/**
	 * Substitui os membros; conjunto vazio retira todos. Quem sai continua responsável pelas
	 * atividades que já assumiu.
	 *
	 * @return {@code true} se o conjunto mudou
	 * @throws ValidacaoException se a lista for nula, tiver item vazio ou passar de {@value #MAXIMO_MEMBROS}
	 */
	public boolean definirMembros(Set<UUID> novos) {
		// Sem contains(null): conjuntos imutáveis (Set.of) lançam NullPointerException nele.
		if (novos == null || novos.stream().anyMatch(Objects::isNull)) {
			throw new ValidacaoException("Informe a lista de membros (use [] para nenhum), sem itens vazios.");
		}
		if (novos.size() > MAXIMO_MEMBROS) {
			throw new ValidacaoException("A equipe pode ter até " + MAXIMO_MEMBROS + " membros.");
		}
		if (membroIds.equals(novos)) {
			return false;
		}
		membroIds.retainAll(novos);
		membroIds.addAll(novos);
		return true;
	}

	public boolean ehMembro(UUID usuarioId) {
		return usuarioId != null && membroIds.contains(usuarioId);
	}

	private void preencher(String nome, String descricao) {
		String nomeLimpo = nome == null ? "" : nome.strip();
		if (nomeLimpo.isEmpty()) {
			throw new ValidacaoException("O nome da equipe é obrigatório.");
		}
		if (nomeLimpo.length() > TAMANHO_NOME) {
			throw new ValidacaoException("O nome da equipe deve ter até " + TAMANHO_NOME + " caracteres.");
		}
		String descricaoLimpa = descricao == null || descricao.isBlank() ? null : descricao.strip();
		if (descricaoLimpa != null && descricaoLimpa.length() > TAMANHO_DESCRICAO) {
			throw new ValidacaoException("A descrição da equipe deve ter até " + TAMANHO_DESCRICAO + " caracteres.");
		}
		this.nome = nomeLimpo;
		this.descricao = descricaoLimpa;
	}

	public String getNome() {
		return nome;
	}

	public String getDescricao() {
		return descricao;
	}

	/** Cópia dos membros. */
	public Set<UUID> getMembroIds() {
		return Set.copyOf(membroIds);
	}

	@Override
	public String toString() {
		return "Equipe[id=" + getId() + "]";
	}

}
