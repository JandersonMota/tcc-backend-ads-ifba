package br.com.juridora.financeiro.dominio.modelo;

import java.math.BigDecimal;
import java.util.Arrays;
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
 * Honorário combinado com um cliente em um processo (HU22, RF25): o que o escritório vai cobrar
 * pelo serviço, com a forma de cobrança ({@link TipoHonorario}), o valor total e uma descrição.
 * Agregado do módulo financeiro.
 * <p>
 * Cliente e processo são de outros módulos e ficam só pelo ID, sem chave estrangeira. O cliente é
 * obrigatório (quem paga), e o processo também, com o cliente entre os seus (decisões do autor em
 * 30/11/2026). Quem chama confere os vínculos pelas APIs deles; cliente e processo com honorário
 * não são excluídos.
 * <p>
 * O valor é o total combinado; parcelas e etapas, com vencimento, são contas a receber (HU23).
 * Quem registrou e quando ficam nas colunas de controle ({@code created_by}, {@code created_at}).
 */
@Entity
@Table(name = "honorario")
public class Honorario extends EntidadeTenant {

	public static final int TAMANHO_DESCRICAO = 500;

	@Column(name = "cliente_id", nullable = false)
	private UUID clienteId;

	@Column(name = "processo_id", nullable = false)
	private UUID processoId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private TipoHonorario tipo;

	@Column(nullable = false, precision = 15, scale = 2)
	private BigDecimal valor;

	@Column(nullable = false, length = TAMANHO_DESCRICAO)
	private String descricao;

	/** O contrato a que o honorário pertence (HU31), opcional; mesmo cliente e somando até o valor dele. */
	@Column(name = "contrato_id")
	private UUID contratoId;

	protected Honorario() {
	}

	/**
	 * Liga o honorário a um contrato, ou o desliga com {@code null} (HU31). Quem chama confere o
	 * contrato, o cliente e a soma.
	 *
	 * @return {@code true} se mudou
	 */
	public boolean vincularAoContrato(UUID contratoId) {
		if (Objects.equals(this.contratoId, contratoId)) {
			return false;
		}
		this.contratoId = contratoId;
		return true;
	}

	public UUID getContratoId() {
		return contratoId;
	}

	/** @throws ValidacaoException se algum dado for inválido */
	public Honorario(UUID clienteId, UUID processoId, TipoHonorario tipo, Dinheiro valor, String descricao) {
		preencher(clienteId, processoId, tipo, valor, descricao);
	}

	/**
	 * Substitui os dados do honorário, inclusive os vínculos.
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public boolean alterar(UUID clienteId, UUID processoId, TipoHonorario tipo, Dinheiro valor, String descricao) {
		Object[] antes = { this.clienteId, this.processoId, this.tipo, this.valor, this.descricao };
		preencher(clienteId, processoId, tipo, valor, descricao);
		Object[] depois = { this.clienteId, this.processoId, this.tipo, this.valor, this.descricao };
		return !Arrays.equals(antes, depois);
	}

	private void preencher(UUID clienteId, UUID processoId, TipoHonorario tipo, Dinheiro valor, String descricao) {
		if (clienteId == null) {
			throw new ValidacaoException("O cliente do honorário é obrigatório.");
		}
		if (processoId == null) {
			throw new ValidacaoException("O processo do honorário é obrigatório.");
		}
		if (tipo == null) {
			throw new ValidacaoException("O tipo do honorário é obrigatório (FIXO, PARCELADO ou POR_ETAPA).");
		}
		if (valor == null || !valor.positivo()) {
			throw new ValidacaoException("O valor do honorário deve ser maior que zero.");
		}
		if (descricao == null || descricao.isBlank()) {
			throw new ValidacaoException("A descrição do honorário é obrigatória.");
		}
		String descricaoLimpa = descricao.strip();
		if (descricaoLimpa.length() > TAMANHO_DESCRICAO) {
			throw new ValidacaoException(
					"A descrição do honorário deve ter até " + TAMANHO_DESCRICAO + " caracteres.");
		}
		this.clienteId = clienteId;
		this.processoId = processoId;
		this.tipo = tipo;
		this.valor = valor.valor();
		this.descricao = descricaoLimpa;
	}

	public UUID getClienteId() {
		return clienteId;
	}

	public UUID getProcessoId() {
		return processoId;
	}

	public TipoHonorario getTipo() {
		return tipo;
	}

	public Dinheiro getValor() {
		return new Dinheiro(valor);
	}

	public String getDescricao() {
		return descricao;
	}

	@Override
	public String toString() {
		return "Honorario[id=" + getId() + ", tipo=" + tipo + "]";
	}

}
