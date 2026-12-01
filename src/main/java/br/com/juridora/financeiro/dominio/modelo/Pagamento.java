package br.com.juridora.financeiro.dominio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Pagamento (baixa) de uma conta (HU24, RF30): data, valor e forma. Entidade do agregado
 * {@link Conta}: nasce e sai só por {@link Conta#registrarPagamento} e {@link Conta#estornarPagamento}.
 * Numa conta a receber, é um recebimento. Quem registrou e quando ficam em {@code created_by} e
 * {@code created_at}.
 */
@Entity
@Table(name = "pagamento")
public class Pagamento extends EntidadeTenant {

	@Column(nullable = false, updatable = false)
	private LocalDate data;

	@Column(nullable = false, updatable = false, precision = 15, scale = 2)
	private BigDecimal valor;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false, length = 15)
	private FormaPagamento forma;

	protected Pagamento() {
	}

	/** Validado por quem cria ({@link Conta}). */
	Pagamento(LocalDate data, Dinheiro valor, FormaPagamento forma) {
		this.data = data;
		this.valor = valor.valor();
		this.forma = forma;
	}

	public LocalDate getData() {
		return data;
	}

	public Dinheiro getValor() {
		return new Dinheiro(valor);
	}

	public FormaPagamento getForma() {
		return forma;
	}

	@Override
	public String toString() {
		return "Pagamento[id=" + getId() + ", data=" + data + "]";
	}

}
