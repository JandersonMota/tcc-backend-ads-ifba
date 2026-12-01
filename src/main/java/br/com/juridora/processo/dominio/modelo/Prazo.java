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
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Prazo do processo (HU27, RF16): o que precisa ser feito até a data final (contestação, recurso,
 * manifestação), com responsável e prioridade. Entidade do agregado {@link Processo}: só muda por
 * ele.
 * <p>
 * A data inicial (intimação, publicação) é opcional e não passa da final. O status gravado é
 * pendente, cumprido ou cancelado; vencido é calculado ({@link #vencido}). Cumprido ou cancelado
 * não é editado: reabra antes.
 */
@Entity
@Table(name = "prazo")
public class Prazo extends EntidadeTenant {

	public static final int TAMANHO_DESCRICAO = 500;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "processo_id", nullable = false, updatable = false)
	private Processo processo;

	@Column(nullable = false, length = TAMANHO_DESCRICAO)
	private String descricao;

	@Column(name = "responsavel_id", nullable = false)
	private UUID responsavelId;

	@Column(name = "data_inicio")
	private LocalDate dataInicio;

	@Column(name = "data_fim", nullable = false)
	private LocalDate dataFim;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private PrioridadePrazo prioridade;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private StatusPrazo status;

	protected Prazo() {
	}

	Prazo(Processo processo, String descricao, UUID responsavelId, LocalDate dataInicio, LocalDate dataFim,
			PrioridadePrazo prioridade) {
		this.processo = Objects.requireNonNull(processo, "processo é obrigatório");
		this.status = StatusPrazo.PENDENTE;
		preencher(descricao, responsavelId, dataInicio, dataFim, prioridade);
	}

	/**
	 * @return {@code true} se algum dado mudou
	 * @throws CompromissoFinalizadoException se o prazo não estiver pendente
	 */
	boolean alterar(String descricao, UUID responsavelId, LocalDate dataInicio, LocalDate dataFim,
			PrioridadePrazo prioridade) {
		if (status != StatusPrazo.PENDENTE) {
			throw CompromissoFinalizadoException.prazo(status);
		}
		String descricaoAnterior = this.descricao;
		UUID responsavelAnterior = this.responsavelId;
		LocalDate inicioAnterior = this.dataInicio;
		LocalDate fimAnterior = this.dataFim;
		PrioridadePrazo prioridadeAnterior = this.prioridade;
		preencher(descricao, responsavelId, dataInicio, dataFim, prioridade);
		return !descricaoAnterior.equals(this.descricao) || !responsavelAnterior.equals(this.responsavelId)
				|| !Objects.equals(inicioAnterior, this.dataInicio) || !fimAnterior.equals(this.dataFim)
				|| prioridadeAnterior != this.prioridade;
	}

	/**
	 * @return {@code true} se o status mudou
	 * @throws TransicaoDeCompromissoInvalidaException se a ação não partir do status atual
	 */
	boolean aplicar(AcaoDoPrazo acao) {
		Objects.requireNonNull(acao, "ação é obrigatória");
		if (status == acao.destino()) {
			return false;
		}
		if (acao != AcaoDoPrazo.REABRIR && status != StatusPrazo.PENDENTE) {
			throw TransicaoDeCompromissoInvalidaException.de("o prazo", status, acao);
		}
		status = acao.destino();
		return true;
	}

	/** Pendente com a data final antes de hoje. */
	public boolean vencido(LocalDate hoje) {
		return status == StatusPrazo.PENDENTE && dataFim.isBefore(hoje);
	}

	private void preencher(String descricao, UUID responsavelId, LocalDate dataInicio, LocalDate dataFim,
			PrioridadePrazo prioridade) {
		if (descricao == null || descricao.isBlank()) {
			throw new ValidacaoException("A descrição do prazo é obrigatória.");
		}
		String limpa = descricao.strip();
		if (limpa.length() > TAMANHO_DESCRICAO) {
			throw new ValidacaoException("A descrição do prazo deve ter até " + TAMANHO_DESCRICAO + " caracteres.");
		}
		if (dataFim == null) {
			throw new ValidacaoException("A data final do prazo é obrigatória.");
		}
		if (dataInicio != null && dataInicio.isAfter(dataFim)) {
			throw new ValidacaoException("A data inicial do prazo não pode ser depois da data final.");
		}
		this.descricao = limpa;
		this.responsavelId = Objects.requireNonNull(responsavelId, "responsável é obrigatório");
		this.dataInicio = dataInicio;
		this.dataFim = dataFim;
		this.prioridade = prioridade == null ? PrioridadePrazo.MEDIA : prioridade;
	}

	public UUID getProcessoId() {
		return processo.getId();
	}

	public String getDescricao() {
		return descricao;
	}

	public UUID getResponsavelId() {
		return responsavelId;
	}

	public LocalDate getDataInicio() {
		return dataInicio;
	}

	public LocalDate getDataFim() {
		return dataFim;
	}

	public PrioridadePrazo getPrioridade() {
		return prioridade;
	}

	public StatusPrazo getStatus() {
		return status;
	}

	@Override
	public String toString() {
		return "Prazo[id=" + getId() + ", dataFim=" + dataFim + ", status=" + status + "]";
	}

}
