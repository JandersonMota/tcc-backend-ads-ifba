package br.com.juridora.financeiro.dominio.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Contrato de prestação de serviços com um cliente (HU31, RF31): o objeto, o valor combinado e a
 * vigência, com processo opcional. Agregado do módulo financeiro; os honorários apontam para ele
 * pelo ID e somam até o valor dele (quem chama confere).
 * <p>
 * Decisões do autor (02 e 03/12/2026): o status só muda por ação do usuário ({@link #encerrar},
 * {@link #cancelar}, {@link #reabrir}); "vencido" é calculado na leitura ({@link #vencido}); só o
 * contrato vigente é editado e recebe honorário novo. Cliente e processo são de outros módulos e
 * ficam só pelo ID. O arquivo assinado fica para a HU33.
 */
@Entity
@Table(name = "contrato")
public class Contrato extends EntidadeTenant {

	public static final int TAMANHO_OBJETO = 500;

	@Column(name = "cliente_id", nullable = false)
	private UUID clienteId;

	@Column(name = "processo_id")
	private UUID processoId;

	@Column(nullable = false, length = TAMANHO_OBJETO)
	private String objeto;

	@Column(nullable = false, precision = 15, scale = 2)
	private BigDecimal valor;

	@Column(nullable = false)
	private LocalDate inicio;

	private LocalDate fim;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private StatusContrato status;

	protected Contrato() {
	}

	/** @throws ValidacaoException se algum dado for inválido */
	public Contrato(UUID clienteId, UUID processoId, String objeto, Dinheiro valor, LocalDate inicio, LocalDate fim) {
		preencher(clienteId, processoId, objeto, valor, inicio, fim);
		this.status = StatusContrato.VIGENTE;
	}

	/**
	 * Substitui os dados do contrato vigente, inclusive os vínculos ({@code null} tira o processo).
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws ContratoNaoEditavelException se o contrato estiver encerrado ou cancelado
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public boolean alterar(UUID clienteId, UUID processoId, String objeto, Dinheiro valor, LocalDate inicio,
			LocalDate fim) {
		exigirVigente();
		Object[] antes = dados();
		preencher(clienteId, processoId, objeto, valor, inicio, fim);
		return !Arrays.equals(antes, dados());
	}

	// --------------------------------------------------------------- status

	/**
	 * O serviço terminou.
	 *
	 * @return {@code false} se já estava encerrado
	 * @throws TransicaoDeContratoInvalidaException se estiver cancelado
	 */
	public boolean encerrar() {
		return mudarDeVigentePara(StatusContrato.ENCERRADO);
	}

	/**
	 * O contrato foi desfeito.
	 *
	 * @return {@code false} se já estava cancelado
	 * @throws TransicaoDeContratoInvalidaException se estiver encerrado
	 */
	public boolean cancelar() {
		return mudarDeVigentePara(StatusContrato.CANCELADO);
	}

	/**
	 * Volta o contrato encerrado ou cancelado a {@code VIGENTE}.
	 *
	 * @return {@code false} se já estava vigente
	 */
	public boolean reabrir() {
		if (status == StatusContrato.VIGENTE) {
			return false;
		}
		status = StatusContrato.VIGENTE;
		return true;
	}

	private boolean mudarDeVigentePara(StatusContrato destino) {
		if (status == destino) {
			return false;
		}
		if (status != StatusContrato.VIGENTE) {
			throw new TransicaoDeContratoInvalidaException(status, destino);
		}
		status = destino;
		return true;
	}

	/** Vigente com o fim antes de hoje: o prazo acabou e ninguém encerrou nem reabriu. */
	public boolean vencido(LocalDate hoje) {
		return status == StatusContrato.VIGENTE && fim != null && fim.isBefore(hoje);
	}

	public boolean vigente() {
		return status == StatusContrato.VIGENTE;
	}

	/** @throws ContratoNaoEditavelException se o contrato estiver encerrado ou cancelado */
	public void exigirVigente() {
		if (status != StatusContrato.VIGENTE) {
			throw new ContratoNaoEditavelException(status);
		}
	}

	// ------------------------------------------------------------ dados

	private void preencher(UUID clienteId, UUID processoId, String objeto, Dinheiro valor, LocalDate inicio,
			LocalDate fim) {
		if (clienteId == null) {
			throw new ValidacaoException("O cliente do contrato é obrigatório.");
		}
		if (objeto == null || objeto.isBlank()) {
			throw new ValidacaoException("O objeto do contrato é obrigatório.");
		}
		String objetoLimpo = objeto.strip();
		if (objetoLimpo.length() > TAMANHO_OBJETO) {
			throw new ValidacaoException("O objeto do contrato deve ter até " + TAMANHO_OBJETO + " caracteres.");
		}
		if (valor == null || !valor.positivo()) {
			throw new ValidacaoException("O valor do contrato deve ser maior que zero.");
		}
		if (inicio == null) {
			throw new ValidacaoException("O início da vigência do contrato é obrigatório.");
		}
		if (fim != null && fim.isBefore(inicio)) {
			throw new ValidacaoException("O fim da vigência não pode ser antes do início.");
		}
		this.clienteId = clienteId;
		this.processoId = processoId;
		this.objeto = objetoLimpo;
		this.valor = valor.valor();
		this.inicio = inicio;
		this.fim = fim;
	}

	private Object[] dados() {
		return new Object[] { clienteId, processoId, objeto, valor, inicio, fim };
	}

	public UUID getClienteId() {
		return clienteId;
	}

	public UUID getProcessoId() {
		return processoId;
	}

	public String getObjeto() {
		return objeto;
	}

	public Dinheiro getValor() {
		return new Dinheiro(valor);
	}

	public LocalDate getInicio() {
		return inicio;
	}

	public LocalDate getFim() {
		return fim;
	}

	public StatusContrato getStatus() {
		return status;
	}

	@Override
	public String toString() {
		return "Contrato[id=" + getId() + ", status=" + status + "]";
	}

}
