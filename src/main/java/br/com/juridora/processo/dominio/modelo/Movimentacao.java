package br.com.juridora.processo.dominio.modelo;

import java.time.LocalDate;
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
 * Movimentação do processo (HU16, RF15): um andamento com data e descrição, exibido na linha do
 * tempo. No MVP é sempre manual (RN14).
 * <p>
 * Agregado próprio, ligado ao {@link Processo} pelo ID: um processo acumula movimentações sem
 * limite, e carregá-las todas a cada mudança no processo não escala. As regras que dependem do
 * processo (ele precisa estar ativo, a data fica entre o ano do ajuizamento e hoje) são conferidas
 * por ele: a movimentação nasce em {@link Processo#registrarMovimentacao} e muda por
 * {@link Processo#alterarMovimentacao}. Quem registrou e quando ficam nas colunas de controle
 * ({@code created_by}, {@code created_at}).
 */
@Entity
@Table(name = "movimentacao")
public class Movimentacao extends EntidadeTenant {

	public static final int TAMANHO_DESCRICAO = 2000;

	@Column(name = "processo_id", nullable = false, updatable = false)
	private UUID processoId;

	@Column(nullable = false)
	private LocalDate data;

	@Column(nullable = false, length = TAMANHO_DESCRICAO)
	private String descricao;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10, updatable = false)
	private OrigemMovimentacao origem;

	protected Movimentacao() {
	}

	/** A data já vem conferida pelo processo. */
	Movimentacao(UUID processoId, LocalDate data, String descricao) {
		this.processoId = Objects.requireNonNull(processoId, "processo é obrigatório");
		this.origem = OrigemMovimentacao.MANUAL;
		preencher(data, descricao);
	}

	/** @return {@code true} se a data ou a descrição mudou */
	boolean alterar(LocalDate data, String descricao) {
		LocalDate dataAnterior = this.data;
		String descricaoAnterior = this.descricao;
		preencher(data, descricao);
		return !dataAnterior.equals(this.data) || !descricaoAnterior.equals(this.descricao);
	}

	private void preencher(LocalDate data, String descricao) {
		if (descricao == null || descricao.isBlank()) {
			throw new ValidacaoException("A descrição da movimentação é obrigatória.");
		}
		String limpa = descricao.strip();
		if (limpa.length() > TAMANHO_DESCRICAO) {
			throw new ValidacaoException(
					"A descrição da movimentação deve ter até " + TAMANHO_DESCRICAO + " caracteres.");
		}
		this.data = Objects.requireNonNull(data, "data é obrigatória");
		this.descricao = limpa;
	}

	public UUID getProcessoId() {
		return processoId;
	}

	public LocalDate getData() {
		return data;
	}

	public String getDescricao() {
		return descricao;
	}

	public OrigemMovimentacao getOrigem() {
		return origem;
	}

	@Override
	public String toString() {
		return "Movimentacao[id=" + getId() + ", processoId=" + processoId + ", data=" + data + "]";
	}

}
