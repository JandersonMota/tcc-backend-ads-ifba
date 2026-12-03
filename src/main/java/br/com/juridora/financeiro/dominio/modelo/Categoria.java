package br.com.juridora.financeiro.dominio.modelo;

import java.util.Objects;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Categoria de receitas ou de despesas do escritório (HU31, RF32), ex.: Honorários, Aluguel.
 * Agregado do módulo financeiro, ligado às contas e aos lançamentos só pelo ID.
 * <p>
 * O tipo não muda depois de criada: as contas e os lançamentos já classificados ficariam com uma
 * categoria do outro tipo. O nome tem até {@value #TAMANHO_NOME} caracteres e é único por tipo no
 * escritório, sem diferenciar maiúsculas (índice {@code ux_categoria_tenant_tipo_nome}, V23).
 */
@Entity
@Table(name = "categoria")
public class Categoria extends EntidadeTenant {

	public static final int TAMANHO_NOME = 100;

	@Column(nullable = false, length = TAMANHO_NOME)
	private String nome;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10, updatable = false)
	private TipoCategoria tipo;

	protected Categoria() {
	}

	/** @throws ValidacaoException se o nome ou o tipo forem inválidos */
	public Categoria(String nome, TipoCategoria tipo) {
		if (tipo == null) {
			throw new ValidacaoException("O tipo da categoria é obrigatório (RECEITA ou DESPESA).");
		}
		this.nome = Nomes.validar(nome, "da categoria", TAMANHO_NOME);
		this.tipo = tipo;
	}

	/**
	 * Renomeia a categoria.
	 *
	 * @return {@code true} se o nome mudou
	 * @throws ValidacaoException se o nome for inválido
	 */
	public boolean renomear(String nome) {
		String novo = Nomes.validar(nome, "da categoria", TAMANHO_NOME);
		if (Objects.equals(novo, this.nome)) {
			return false;
		}
		this.nome = novo;
		return true;
	}

	public boolean ehDo(TipoCategoria tipo) {
		return this.tipo == tipo;
	}

	public String getNome() {
		return nome;
	}

	public TipoCategoria getTipo() {
		return tipo;
	}

	@Override
	public String toString() {
		return "Categoria[id=" + getId() + ", tipo=" + tipo + "]";
	}

}
