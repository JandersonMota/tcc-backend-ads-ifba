package br.com.juridora.financeiro.dominio.modelo;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.MappedSuperclass;

/**
 * Conta com vencimento (HU23, RF28, RF29): o que o escritório tem a receber ou a pagar. Base de
 * {@link ContaReceber} e {@link ContaPagar}, que são tabelas distintas.
 * <p>
 * Nasce {@code ABERTA}; fica {@code ATRASADA} quando o vencimento passa sem pagamento (calculado,
 * RN18); pode ser cancelada. Conta paga ou cancelada não é editada (RN21). A baixa por pagamento,
 * que leva a {@code PAGA} (RN20), é da HU24.
 */
@MappedSuperclass
public abstract class Conta extends EntidadeTenant {

	public static final int TAMANHO_DESCRICAO = 500;

	/** O "hoje" do escritório, para saber se a conta está atrasada. */
	public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	@Column(nullable = false, length = TAMANHO_DESCRICAO)
	private String descricao;

	@Column(nullable = false, precision = 15, scale = 2)
	private BigDecimal valor;

	@Column(nullable = false)
	private LocalDate vencimento;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private StatusConta status;

	protected Conta() {
	}

	/** @throws ValidacaoException se algum dado for inválido */
	protected Conta(String descricao, Dinheiro valor, LocalDate vencimento) {
		preencherConta(descricao, valor, vencimento);
		this.status = StatusConta.ABERTA;
	}

	/** Data de hoje no fuso do escritório. */
	public static LocalDate hoje(Clock relogio) {
		return LocalDate.now(relogio.withZone(FUSO));
	}

	/**
	 * Cancela a conta (diagrama de estados da conta).
	 *
	 * @return {@code false} se já estava cancelada
	 * @throws ContaNaoEditavelException se estiver paga
	 */
	public boolean cancelar() {
		if (status == StatusConta.CANCELADA) {
			return false;
		}
		exigirEditavel();
		status = StatusConta.CANCELADA;
		return true;
	}

	/** O status como o usuário vê: aberta com o vencimento antes de hoje é {@code ATRASADA} (RN18). */
	public StatusConta situacao(LocalDate hoje) {
		return status == StatusConta.ABERTA && vencimento.isBefore(hoje) ? StatusConta.ATRASADA : status;
	}

	/** @throws ContaNaoEditavelException se a conta estiver paga ou cancelada (RN21) */
	public void exigirEditavel() {
		if (status != StatusConta.ABERTA) {
			throw new ContaNaoEditavelException(status);
		}
	}

	/** Valida e preenche os dados comuns; quem chama confere antes o resto, para não mudar pela metade. */
	protected final void preencherConta(String descricao, Dinheiro valor, LocalDate vencimento) {
		String descricaoLimpa = validarDescricao(descricao);
		validarValorEVencimento(valor, vencimento);
		this.descricao = descricaoLimpa;
		this.valor = valor.valor();
		this.vencimento = vencimento;
	}

	/** @return a descrição sem espaços nas pontas */
	protected static String validarDescricao(String descricao) {
		if (descricao == null || descricao.isBlank()) {
			throw new ValidacaoException("A descrição da conta é obrigatória.");
		}
		String limpa = descricao.strip();
		if (limpa.length() > TAMANHO_DESCRICAO) {
			throw new ValidacaoException("A descrição da conta deve ter até " + TAMANHO_DESCRICAO + " caracteres.");
		}
		return limpa;
	}

	protected static void validarValorEVencimento(Dinheiro valor, LocalDate vencimento) {
		if (valor == null || !valor.positivo()) {
			throw new ValidacaoException("O valor da conta deve ser maior que zero.");
		}
		if (vencimento == null) {
			throw new ValidacaoException("O vencimento da conta é obrigatório.");
		}
	}

	public String getDescricao() {
		return descricao;
	}

	public Dinheiro getValor() {
		return new Dinheiro(valor);
	}

	public LocalDate getVencimento() {
		return vencimento;
	}

	/** O status gravado: {@code ABERTA}, {@code PAGA} ou {@code CANCELADA}; veja {@link #situacao}. */
	public StatusConta getStatus() {
		return status;
	}

	/** Os dados comuns, para comparar antes e depois de uma alteração. */
	protected Object[] dadosDaConta() {
		return new Object[] { descricao, valor, vencimento };
	}

}
