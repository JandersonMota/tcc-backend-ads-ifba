package br.com.juridora.processo.dominio.modelo;

import java.time.Instant;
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
 * Audiência do processo (HU27, RF17): tipo, data e hora, local (endereço, sala ou link da sessão
 * virtual), responsável e observações. Entidade do agregado {@link Processo}: só muda por ele.
 * <p>
 * Nasce agendada; redesignar é editar a data. Realizada só depois da data e hora; realizada ou
 * cancelada não é editada: reabra antes.
 */
@Entity
@Table(name = "audiencia")
public class Audiencia extends EntidadeTenant {

	public static final int TAMANHO_LOCAL = 300;
	public static final int TAMANHO_OBSERVACOES = 2000;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "processo_id", nullable = false, updatable = false)
	private Processo processo;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 25)
	private TipoAudiencia tipo;

	@Column(name = "data_hora", nullable = false)
	private Instant dataHora;

	@Column(length = TAMANHO_LOCAL)
	private String local;

	@Column(name = "responsavel_id", nullable = false)
	private UUID responsavelId;

	@Column(length = TAMANHO_OBSERVACOES)
	private String observacoes;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private StatusAudiencia status;

	protected Audiencia() {
	}

	Audiencia(Processo processo, TipoAudiencia tipo, Instant dataHora, String local, UUID responsavelId,
			String observacoes) {
		this.processo = Objects.requireNonNull(processo, "processo é obrigatório");
		this.status = StatusAudiencia.AGENDADA;
		preencher(tipo, dataHora, local, responsavelId, observacoes);
	}

	/**
	 * @return {@code true} se algum dado mudou
	 * @throws CompromissoFinalizadoException se a audiência não estiver agendada
	 */
	boolean alterar(TipoAudiencia tipo, Instant dataHora, String local, UUID responsavelId, String observacoes) {
		if (status != StatusAudiencia.AGENDADA) {
			throw CompromissoFinalizadoException.audiencia(status);
		}
		TipoAudiencia tipoAnterior = this.tipo;
		Instant dataHoraAnterior = this.dataHora;
		String localAnterior = this.local;
		UUID responsavelAnterior = this.responsavelId;
		String observacoesAnteriores = this.observacoes;
		preencher(tipo, dataHora, local, responsavelId, observacoes);
		return tipoAnterior != this.tipo || !dataHoraAnterior.equals(this.dataHora)
				|| !Objects.equals(localAnterior, this.local) || !responsavelAnterior.equals(this.responsavelId)
				|| !Objects.equals(observacoesAnteriores, this.observacoes);
	}

	/**
	 * @param agora instante atual: a audiência só é realizada depois de começar
	 * @return {@code true} se o status mudou
	 * @throws TransicaoDeCompromissoInvalidaException se a ação não partir do status atual ou a audiência ainda não tiver acontecido
	 */
	boolean aplicar(AcaoDaAudiencia acao, Instant agora) {
		Objects.requireNonNull(acao, "ação é obrigatória");
		if (status == acao.destino()) {
			return false;
		}
		if (acao != AcaoDaAudiencia.REABRIR && status != StatusAudiencia.AGENDADA) {
			throw TransicaoDeCompromissoInvalidaException.de("a audiência", status, acao);
		}
		if (acao == AcaoDaAudiencia.REALIZAR && dataHora.isAfter(agora)) {
			throw new TransicaoDeCompromissoInvalidaException(
					"A audiência ainda não aconteceu: só é marcada como realizada depois da data e hora.");
		}
		status = acao.destino();
		return true;
	}

	private void preencher(TipoAudiencia tipo, Instant dataHora, String local, UUID responsavelId,
			String observacoes) {
		if (tipo == null) {
			throw new ValidacaoException("O tipo da audiência é obrigatório.");
		}
		if (dataHora == null) {
			throw new ValidacaoException("A data e hora da audiência são obrigatórias.");
		}
		this.tipo = tipo;
		this.dataHora = dataHora;
		this.local = texto(local, TAMANHO_LOCAL, "O local da audiência");
		this.responsavelId = Objects.requireNonNull(responsavelId, "responsável é obrigatório");
		this.observacoes = texto(observacoes, TAMANHO_OBSERVACOES, "As observações da audiência");
	}

	private static String texto(String valor, int tamanho, String campo) {
		if (valor == null || valor.isBlank()) {
			return null;
		}
		String limpo = valor.strip();
		if (limpo.length() > tamanho) {
			throw new ValidacaoException(campo + " deve ter até " + tamanho + " caracteres.");
		}
		return limpo;
	}

	public UUID getProcessoId() {
		return processo.getId();
	}

	/** O processo da audiência (só leitura: as mudanças passam pelos métodos do processo). */
	public Processo getProcesso() {
		return processo;
	}

	public TipoAudiencia getTipo() {
		return tipo;
	}

	public Instant getDataHora() {
		return dataHora;
	}

	public String getLocal() {
		return local;
	}

	public UUID getResponsavelId() {
		return responsavelId;
	}

	public String getObservacoes() {
		return observacoes;
	}

	public StatusAudiencia getStatus() {
		return status;
	}

	@Override
	public String toString() {
		return "Audiencia[id=" + getId() + ", dataHora=" + dataHora + ", status=" + status + "]";
	}

}
