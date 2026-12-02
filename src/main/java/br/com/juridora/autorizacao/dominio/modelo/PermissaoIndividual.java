package br.com.juridora.autorizacao.dominio.modelo;

import java.util.Objects;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Permissão concedida ou revogada para um usuário, em relação ao grupo dele (HU30, RF07, RN06).
 * O usuário é da identidade e fica só pelo ID. Fica gravada mesmo quando é redundante com o grupo
 * (ex.: concedida que o grupo já dá), para continuar valendo se o grupo mudar (decisão do autor
 * em 02/12/2026).
 */
@Entity
@Table(name = "permissao_individual")
public class PermissaoIndividual extends EntidadeTenant {

	@Column(name = "usuario_id", nullable = false, updatable = false)
	private UUID usuarioId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 60, updatable = false)
	private Permissao permissao;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10, updatable = false)
	private TipoPermissaoIndividual tipo;

	protected PermissaoIndividual() {
	}

	public PermissaoIndividual(UUID usuarioId, Permissao permissao, TipoPermissaoIndividual tipo) {
		this.usuarioId = Objects.requireNonNull(usuarioId, "usuário é obrigatório");
		this.permissao = Objects.requireNonNull(permissao, "permissão é obrigatória");
		this.tipo = Objects.requireNonNull(tipo, "tipo é obrigatório");
	}

	public UUID getUsuarioId() {
		return usuarioId;
	}

	public Permissao getPermissao() {
		return permissao;
	}

	public TipoPermissaoIndividual getTipo() {
		return tipo;
	}

	public boolean ehConcedida() {
		return tipo == TipoPermissaoIndividual.CONCEDIDA;
	}

	@Override
	public String toString() {
		return "PermissaoIndividual[" + tipo + " " + permissao + "]";
	}

}
