package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Conta a receber (HU23, RF28): o que um cliente deve ao escritório, com vencimento. Agregado do
 * módulo financeiro.
 * <p>
 * O cliente é obrigatório e fica só pelo ID (outro módulo). O honorário é opcional: parcelas e
 * etapas de um honorário são contas dele, do mesmo cliente e somando até o valor total; sem
 * honorário, é uma cobrança avulsa (decisões do autor em 01/12/2026). Quem chama confere os
 * vínculos e a soma.
 */
@Entity
@Table(name = "conta_receber")
public class ContaReceber extends Conta {

	@Column(name = "cliente_id", nullable = false)
	private UUID clienteId;

	@Column(name = "honorario_id")
	private UUID honorarioId;

	protected ContaReceber() {
	}

	/** @throws ValidacaoException se algum dado for inválido */
	public ContaReceber(UUID clienteId, UUID honorarioId, String descricao, Dinheiro valor, LocalDate vencimento) {
		super(descricao, valor, vencimento);
		this.clienteId = validarCliente(clienteId);
		this.honorarioId = honorarioId;
	}

	/**
	 * Substitui os dados da conta, inclusive os vínculos ({@code null} tira o honorário).
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws ContaNaoEditavelException se a conta estiver paga ou cancelada (RN21)
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public boolean alterar(UUID clienteId, UUID honorarioId, String descricao, Dinheiro valor,
			LocalDate vencimento) {
		exigirEditavel();
		validarCliente(clienteId);
		validarDescricao(descricao);
		validarValorEVencimento(valor, vencimento);
		Object[] antes = dados();
		preencherConta(descricao, valor, vencimento);
		this.clienteId = clienteId;
		this.honorarioId = honorarioId;
		return !Arrays.equals(antes, dados());
	}

	private static UUID validarCliente(UUID clienteId) {
		if (clienteId == null) {
			throw new ValidacaoException("O cliente da conta a receber é obrigatório.");
		}
		return clienteId;
	}

	private Object[] dados() {
		Object[] comuns = dadosDaConta();
		Object[] todos = Arrays.copyOf(comuns, comuns.length + 2);
		todos[comuns.length] = clienteId;
		todos[comuns.length + 1] = honorarioId;
		return todos;
	}

	public UUID getClienteId() {
		return clienteId;
	}

	public UUID getHonorarioId() {
		return honorarioId;
	}

	@Override
	public String toString() {
		return "ContaReceber[id=" + getId() + ", status=" + getStatus() + "]";
	}

}
