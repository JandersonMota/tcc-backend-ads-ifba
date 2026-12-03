package br.com.juridora.financeiro.dominio.modelo;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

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

	/** Pagamentos (recebimentos) da conta (HU24); em lote, para as listas não fazerem uma consulta por conta. */
	@OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
	@JoinColumn(name = "conta_receber_id", nullable = false, updatable = false)
	@BatchSize(size = 50)
	private List<Pagamento> pagamentos = new ArrayList<>();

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
	 * @throws ParcelaDeParcelamentoException se a conta for parcela e o cliente ou o honorário mudar (HU31)
	 * @throws ContaComPagamentosException se o valor ficar abaixo do que já foi pago (HU24)
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public boolean alterar(UUID clienteId, UUID honorarioId, String descricao, Dinheiro valor,
			LocalDate vencimento) {
		exigirEditavel();
		exigirVinculosDaParcela(clienteId, honorarioId);
		validarCliente(clienteId);
		validarDescricao(descricao);
		validarValorEVencimento(valor, vencimento);
		validarContraPagamentos(valor);
		Object[] antes = dados();
		preencherConta(descricao, valor, vencimento);
		this.clienteId = clienteId;
		this.honorarioId = honorarioId;
		atualizarQuitacao();
		return !Arrays.equals(antes, dados());
	}

	/**
	 * A parcela mantém o cliente e o honorário do parcelamento (HU31); a conta avulsa muda à vontade.
	 *
	 * @throws ParcelaDeParcelamentoException se a conta for parcela e algum dos dois mudar
	 */
	public void exigirVinculosDaParcela(UUID clienteId, UUID honorarioId) {
		if (ehParcela() && (!Objects.equals(this.clienteId, clienteId) || !Objects.equals(this.honorarioId, honorarioId))) {
			throw ParcelaDeParcelamentoException.nosVinculos();
		}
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

	@Override
	protected List<Pagamento> pagamentos() {
		return pagamentos;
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
