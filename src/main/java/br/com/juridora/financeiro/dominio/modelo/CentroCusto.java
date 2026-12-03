package br.com.juridora.financeiro.dominio.modelo;

import java.util.Objects;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * Centro de custo do escritório (HU31, RF33): a área onde receitas e despesas se concentram (ex.:
 * Trabalhista). Agregado do módulo financeiro, ligado às contas e aos lançamentos só pelo ID. O nome
 * tem até {@value #TAMANHO_NOME} caracteres e é único no escritório, sem diferenciar maiúsculas
 * (índice {@code ux_centro_custo_tenant_nome}, V23).
 */
@Entity
@Table(name = "centro_custo")
public class CentroCusto extends EntidadeTenant {

	public static final int TAMANHO_NOME = 100;

	@Column(nullable = false, length = TAMANHO_NOME)
	private String nome;

	protected CentroCusto() {
	}

	/** @throws ValidacaoException se o nome for inválido */
	public CentroCusto(String nome) {
		this.nome = Nomes.validar(nome, "do centro de custo", TAMANHO_NOME);
	}

	/**
	 * Renomeia o centro de custo.
	 *
	 * @return {@code true} se o nome mudou
	 * @throws ValidacaoException se o nome for inválido
	 */
	public boolean renomear(String nome) {
		String novo = Nomes.validar(nome, "do centro de custo", TAMANHO_NOME);
		if (Objects.equals(novo, this.nome)) {
			return false;
		}
		this.nome = novo;
		return true;
	}

	public String getNome() {
		return nome;
	}

	@Override
	public String toString() {
		return "CentroCusto[id=" + getId() + "]";
	}

}
