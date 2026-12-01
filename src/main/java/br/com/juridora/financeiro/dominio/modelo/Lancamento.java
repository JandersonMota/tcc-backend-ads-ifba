package br.com.juridora.financeiro.dominio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

/**
 * Entrada ou saída do caixa: base de {@link Receita} e {@link Despesa}. Na HU24, só as geradas por
 * um pagamento de conta (RN19, com o {@code pagamentoId}); as avulsas vêm na HU25.
 */
@MappedSuperclass
public abstract class Lancamento extends EntidadeTenant {

	@Column(nullable = false, length = Conta.TAMANHO_DESCRICAO)
	private String descricao;

	@Column(nullable = false, precision = 15, scale = 2)
	private BigDecimal valor;

	@Column(nullable = false)
	private LocalDate data;

	@Column(name = "pagamento_id", updatable = false)
	private UUID pagamentoId;

	protected Lancamento() {
	}

	/** O lançamento de um pagamento: a descrição da conta, o valor e a data do pagamento. */
	protected Lancamento(Conta conta, Pagamento pagamento) {
		this.descricao = conta.getDescricao();
		this.valor = pagamento.getValor().valor();
		this.data = pagamento.getData();
		this.pagamentoId = pagamento.getId();
	}

	public String getDescricao() {
		return descricao;
	}

	public Dinheiro getValor() {
		return new Dinheiro(valor);
	}

	public LocalDate getData() {
		return data;
	}

	public UUID getPagamentoId() {
		return pagamentoId;
	}

}
