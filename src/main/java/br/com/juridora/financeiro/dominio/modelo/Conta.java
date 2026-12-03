package br.com.juridora.financeiro.dominio.modelo;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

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
 * Nasce {@code ABERTA}; fica {@code ATRASADA} quando o vencimento passa sem quitação (calculado,
 * RN18); recebe pagamentos (HU24) até o valor e, quando eles somam o valor, passa a {@code PAGA}
 * (RN20); pode ser cancelada se não tiver pagamento. Conta paga ou cancelada não é editada nem
 * recebe pagamento (RN21). O estorno de um pagamento devolve a conta paga a {@code ABERTA}.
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

	/** Categoria do tipo da conta (receita ou despesa), opcional (HU31). */
	@Column(name = "categoria_id")
	private UUID categoriaId;

	/** Centro de custo, opcional (HU31). */
	@Column(name = "centro_custo_id")
	private UUID centroCustoId;

	/** O parcelamento de que a conta é parcela (HU31); {@code null} na conta avulsa. Não muda. */
	@Column(name = "parcelamento_id", updatable = false)
	private UUID parcelamentoId;

	/** O número da parcela (1 a N), só na conta de um parcelamento (HU31). */
	@Column(updatable = false)
	private Short parcela;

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

	/** Os pagamentos da conta, mapeados por cada subclasse na coluna dela. */
	protected abstract List<Pagamento> pagamentos();

	// ------------------------------------------------------------ pagamentos (HU24)

	/**
	 * Registra um pagamento (baixa) da conta; se os pagamentos somarem o valor, a conta passa a
	 * {@code PAGA} (RN20).
	 *
	 * @param hoje para recusar data futura
	 * @return o pagamento novo (o ID vem ao gravar a conta)
	 * @throws ContaNaoPermitePagamentoException se a conta estiver paga ou cancelada (RN21)
	 * @throws ValidacaoException se a data, o valor ou a forma forem inválidos
	 * @throws PagamentoAcimaDoSaldoException se o valor passar do saldo (RN20)
	 */
	public Pagamento registrarPagamento(LocalDate data, Dinheiro valor, FormaPagamento forma, LocalDate hoje) {
		if (status != StatusConta.ABERTA) {
			throw new ContaNaoPermitePagamentoException(status);
		}
		if (data == null) {
			throw new ValidacaoException("A data do pagamento é obrigatória.");
		}
		if (data.isAfter(hoje)) {
			throw new ValidacaoException("A data do pagamento não pode ser futura.");
		}
		if (valor == null || !valor.positivo()) {
			throw new ValidacaoException("O valor do pagamento deve ser maior que zero.");
		}
		if (forma == null) {
			throw new ValidacaoException("A forma do pagamento é obrigatória.");
		}
		Dinheiro saldo = saldo();
		if (valor.maiorQue(saldo)) {
			throw new PagamentoAcimaDoSaldoException(saldo);
		}
		Pagamento pagamento = new Pagamento(data, valor, forma);
		pagamentos().add(pagamento);
		atualizarQuitacao();
		return pagamento;
	}

	/**
	 * Desfaz um pagamento registrado por engano; a conta paga volta a {@code ABERTA}.
	 *
	 * @return o pagamento estornado, com o que ele tinha
	 * @throws PagamentoNaoEncontradoException se o pagamento não for desta conta
	 */
	public Pagamento estornarPagamento(UUID pagamentoId) {
		Pagamento pagamento = pagamentos().stream()
				.filter(existente -> existente.getId() != null && existente.getId().equals(pagamentoId))
				.findFirst()
				.orElseThrow(PagamentoNaoEncontradoException::new);
		pagamentos().remove(pagamento);
		if (status == StatusConta.PAGA) {
			status = StatusConta.ABERTA;
		}
		return pagamento;
	}

	/** Os pagamentos do mais antigo para o mais recente. */
	public List<Pagamento> getPagamentos() {
		return pagamentos().stream()
				.sorted(Comparator.comparing(Pagamento::getData)
						.thenComparing(Pagamento::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())))
				.toList();
	}

	public Dinheiro valorPago() {
		return pagamentos().stream().map(Pagamento::getValor).reduce(Dinheiro.ZERO, Dinheiro::somar);
	}

	/** Quanto falta pagar; zero na conta paga. */
	public Dinheiro saldo() {
		return getValor().subtrair(valorPago());
	}

	// --------------------------------------------------------- classificação (HU31)

	/**
	 * Troca a categoria e o centro de custo, em qualquer status: classificar não muda valores, por
	 * isso vale também para a conta paga ou cancelada (os relatórios dependem dela). Quem chama
	 * confere se existem e se a categoria é do tipo da conta, e leva a classificação às receitas ou
	 * despesas geradas pelos pagamentos.
	 *
	 * @return {@code true} se algo mudou
	 */
	public boolean classificar(Classificacao classificacao) {
		Classificacao nova = classificacao == null ? Classificacao.NENHUMA : classificacao;
		if (nova.equals(getClassificacao())) {
			return false;
		}
		this.categoriaId = nova.categoriaId();
		this.centroCustoId = nova.centroCustoId();
		return true;
	}

	public Classificacao getClassificacao() {
		return new Classificacao(categoriaId, centroCustoId);
	}

	// --------------------------------------------------------- parcelamento (HU31)

	/**
	 * Marca a conta nova como a parcela {@code numero} do parcelamento; só ao criá-la.
	 *
	 * @throws IllegalStateException se a conta já tiver sido gravada ou já for parcela
	 */
	public void tornarParcela(UUID parcelamentoId, int numero) {
		if (getId() != null || this.parcelamentoId != null) {
			throw new IllegalStateException("Só a conta nova, ainda avulsa, vira parcela.");
		}
		if (parcelamentoId == null || numero < 1) {
			throw new IllegalArgumentException("Parcelamento e número da parcela são obrigatórios.");
		}
		this.parcelamentoId = parcelamentoId;
		this.parcela = (short) numero;
	}

	public boolean ehParcela() {
		return parcelamentoId != null;
	}

	/** @throws ParcelaDeParcelamentoException se a conta for parcela: ela sai com o parcelamento inteiro */
	public void exigirForaDeParcelamento() {
		if (ehParcela()) {
			throw ParcelaDeParcelamentoException.naExclusao();
		}
	}

	public UUID getParcelamentoId() {
		return parcelamentoId;
	}

	/** O número da parcela, ou {@code null} na conta avulsa. */
	public Integer getParcela() {
		return parcela == null ? null : parcela.intValue();
	}

	// --------------------------------------------------------------- status

	/**
	 * Cancela a conta (diagrama de estados da conta).
	 *
	 * @return {@code false} se já estava cancelada
	 * @throws ContaNaoEditavelException se estiver paga
	 * @throws ContaComPagamentosException se tiver pagamento (HU24)
	 */
	public boolean cancelar() {
		if (status == StatusConta.CANCELADA) {
			return false;
		}
		exigirEditavel();
		exigirSemPagamentos();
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

	/** @throws ContaComPagamentosException se a conta tiver pagamento (HU24) */
	public void exigirSemPagamentos() {
		if (!pagamentos().isEmpty()) {
			throw ContaComPagamentosException.naSaida();
		}
	}

	// ------------------------------------------------------------ dados comuns

	/** Valida e preenche os dados comuns; quem chama confere antes o resto, para não mudar pela metade. */
	protected final void preencherConta(String descricao, Dinheiro valor, LocalDate vencimento) {
		String descricaoLimpa = validarDescricao(descricao);
		validarValorEVencimento(valor, vencimento);
		this.descricao = descricaoLimpa;
		this.valor = valor.valor();
		this.vencimento = vencimento;
	}

	/**
	 * Confere o valor novo contra o que já foi pago, antes de alterar (HU24).
	 *
	 * @throws ContaComPagamentosException se o valor ficar abaixo do que já foi pago
	 */
	protected final void validarContraPagamentos(Dinheiro novoValor) {
		Dinheiro pago = valorPago();
		if (pago.maiorQue(novoValor)) {
			throw ContaComPagamentosException.noValor(pago);
		}
	}

	/** Depois de um pagamento ou de mudar o valor: se o pago chegou ao valor, a conta está paga (RN20). */
	protected final void atualizarQuitacao() {
		if (status == StatusConta.ABERTA && !pagamentos().isEmpty() && !valorPago().maiorQue(getValor())
				&& !getValor().maiorQue(valorPago())) {
			status = StatusConta.PAGA;
		}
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
