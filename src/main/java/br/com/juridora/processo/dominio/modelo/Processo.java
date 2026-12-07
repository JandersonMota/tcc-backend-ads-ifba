package br.com.juridora.processo.dominio.modelo;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import org.hibernate.annotations.BatchSize;

/**
 * Processo judicial acompanhado pelo escritório (HU14, RF12). Agregado do módulo processo:
 * os envolvidos (HU15), os {@link Prazo prazos} e as {@link Audiencia audiências} (HU27) são parte dele. As {@link Movimentacao movimentações} (HU16) são um agregado
 * próprio, ligado pelo ID, mas nascem e mudam por aqui, que confere as regras do processo.
 * <p>
 * Envolvidos (RN12): vários clientes e advogados responsáveis, guardados só pelo ID (são de
 * outros módulos), e várias {@link Parte partes}, até {@value #MAXIMO_ENVOLVIDOS} de cada. Nenhum
 * é obrigatório: o processo pode ser cadastrado só com o número e ganhar os envolvidos depois.
 * <p>
 * O número CNJ é válido (RN11) e único no escritório; o tribunal sai do número. Comarca, vara,
 * classe, assunto, valor da causa e data de distribuição são opcionais, para cadastrar só com o
 * número e completar depois. Todo processo conta no limite do plano, qualquer que seja o status
 * (RN09): só a exclusão libera vaga.
 */
@Entity
@Table(name = "processo")
public class Processo extends EntidadeTenant {

	public static final int TAMANHO_COMARCA = 100;
	public static final int TAMANHO_VARA = 150;
	public static final int TAMANHO_CLASSE = 150;
	public static final int TAMANHO_ASSUNTO = 200;

	/** Máximo de clientes, de advogados e de partes de um processo (HU15). */
	public static final int MAXIMO_ENVOLVIDOS = 50;

	/** Máximo de prazos e de audiências de um processo (HU27), contando os encerrados. */
	public static final int MAXIMO_COMPROMISSOS = 500;

	private static final String SO_EM_PROCESSO_ATIVO =
			"prazos e audiências só são agendados, editados ou reabertos em processo ativo";

	/** Até R$ 9.999.999.999.999,99 ({@code NUMERIC(15, 2)}). */
	public static final BigDecimal VALOR_MAXIMO_CAUSA = new BigDecimal("9999999999999.99");

	@Column(name = "numero_cnj", nullable = false, length = NumeroCnj.DIGITOS)
	private String numeroCnj;

	/** Sigla derivada do número (J.TR), gravada para filtrar e ordenar. */
	@Column(nullable = false, length = 10)
	private String tribunal;

	@Column(length = TAMANHO_COMARCA)
	private String comarca;

	@Column(length = TAMANHO_VARA)
	private String vara;

	@Column(length = TAMANHO_CLASSE)
	private String classe;

	@Column(length = TAMANHO_ASSUNTO)
	private String assunto;

	@Column(name = "valor_causa", precision = 15, scale = 2)
	private BigDecimal valorCausa;

	@Column(name = "data_distribuicao")
	private LocalDate dataDistribuicao;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private StatusProcesso status;

	/** Clientes do escritório vinculados (RF13), só pelo ID: o cliente é de outro módulo. */
	@ElementCollection
	@BatchSize(size = 50) // a lista de processos lê os clientes de uma página em poucas consultas
	@CollectionTable(name = "processo_cliente", joinColumns = @JoinColumn(name = "processo_id"))
	@Column(name = "cliente_id", nullable = false)
	private Set<UUID> clienteIds = new HashSet<>();

	/** Usuários do escritório responsáveis pelo processo (RF12), só pelo ID. */
	@ElementCollection
	@CollectionTable(name = "processo_advogado", joinColumns = @JoinColumn(name = "processo_id"))
	@Column(name = "usuario_id", nullable = false)
	private Set<UUID> advogadoIds = new HashSet<>();

	@OneToMany(mappedBy = "processo", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Parte> partes = new ArrayList<>();

	@OneToMany(mappedBy = "processo", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Prazo> prazos = new ArrayList<>();

	@OneToMany(mappedBy = "processo", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<Audiencia> audiencias = new ArrayList<>();

	protected Processo() {
	}

	/**
	 * Processo novo, ativo.
	 *
	 * @param hoje data atual, para recusar datas no futuro
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public Processo(NumeroCnj numero, String comarca, String vara, String classe, String assunto,
			BigDecimal valorCausa, LocalDate dataDistribuicao, LocalDate hoje) {
		preencher(numero, comarca, vara, classe, assunto, valorCausa, dataDistribuicao, hoje);
		this.status = StatusProcesso.ATIVO;
	}

	/**
	 * Substitui os dados do processo, inclusive o número (para corrigir um cadastro errado). O
	 * número novo precisa continuar único no escritório; quem confere é o banco. O status não muda.
	 *
	 * @throws ValidacaoException se algum dado for inválido
	 */
	public void alterar(NumeroCnj numero, String comarca, String vara, String classe, String assunto,
			BigDecimal valorCausa, LocalDate dataDistribuicao, LocalDate hoje) {
		preencher(numero, comarca, vara, classe, assunto, valorCausa, dataDistribuicao, hoje);
	}

	/**
	 * Muda o status (ativo, suspenso ou desativado); qualquer transição é permitida, inclusive
	 * reativar um desativado. Não mexe no limite do plano.
	 *
	 * @return {@code true} se o status mudou
	 */
	public boolean mudarStatus(StatusProcesso novo) {
		if (novo == null) {
			throw new ValidacaoException("O status é obrigatório (ATIVO, SUSPENSO ou DESATIVADO).");
		}
		boolean mudou = status != novo;
		status = novo;
		return mudou;
	}

	// --------------------------------------------------------- envolvidos (HU15)

	/**
	 * Substitui os clientes vinculados (RN12); conjunto vazio desvincula todos. Quem chama confere
	 * antes, pela API do cliente, que os clientes novos existem e estão ativos.
	 *
	 * @return {@code true} se o conjunto mudou
	 * @throws ValidacaoException se passar de {@value #MAXIMO_ENVOLVIDOS} clientes
	 */
	public boolean definirClientes(Set<UUID> novos) {
		return substituir(clienteIds, novos, "clientes");
	}

	/**
	 * Substitui os advogados responsáveis (RN12); conjunto vazio retira todos. Quem chama confere
	 * antes, pela API da identidade, que os usuários novos existem e estão ativos.
	 *
	 * @return {@code true} se o conjunto mudou
	 * @throws ValidacaoException se passar de {@value #MAXIMO_ENVOLVIDOS} advogados
	 */
	public boolean definirAdvogados(Set<UUID> novos) {
		return substituir(advogadoIds, novos, "advogados");
	}

	/**
	 * Acrescenta uma parte (RF14).
	 *
	 * @throws ValidacaoException se algum dado for inválido ou o processo já tiver {@value #MAXIMO_ENVOLVIDOS} partes
	 * @throws DocumentoDaParteRepetidoException se o documento já for de outra parte do processo
	 */
	public Parte adicionarParte(String nome, TipoPessoa tipoPessoa, String documento, Polo polo) {
		if (partes.size() >= MAXIMO_ENVOLVIDOS) {
			throw new ValidacaoException("O processo pode ter até " + MAXIMO_ENVOLVIDOS + " partes.");
		}
		Parte parte = new Parte(this, nome, tipoPessoa, documento, polo);
		garantirDocumentoUnico(parte.getDocumento(), parte);
		partes.add(parte);
		return parte;
	}

	/**
	 * Substitui os dados de uma parte.
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws ParteNaoEncontradaException se a parte não for deste processo
	 * @throws DocumentoDaParteRepetidoException se o documento novo já for de outra parte do processo
	 */
	public boolean alterarParte(UUID parteId, String nome, TipoPessoa tipoPessoa, String documento, Polo polo) {
		Parte parte = parte(parteId);
		garantirDocumentoUnico(tipoPessoa == null ? null : Parte.documentoValido(tipoPessoa, documento), parte);
		return parte.alterar(nome, tipoPessoa, documento, polo);
	}

	/**
	 * Retira a parte do processo.
	 *
	 * @return a parte retirada, para o registro do que saiu
	 * @throws ParteNaoEncontradaException se a parte não for deste processo
	 */
	public Parte removerParte(UUID parteId) {
		Parte parte = parte(parteId);
		partes.remove(parte);
		return parte;
	}

	/** @throws ParteNaoEncontradaException se a parte não for deste processo */
	public Parte parte(UUID parteId) {
		return partes.stream().filter(parte -> parte.getId() != null && parte.getId().equals(parteId)).findFirst()
				.orElseThrow(ParteNaoEncontradaException::new);
	}

	// ------------------------------------------------------ movimentações (HU16)

	/**
	 * Registra uma movimentação manual (RF15, RN14). Só em processo ativo; a data não fica no
	 * futuro nem antes do ano do ajuizamento (AAAA do número). Quem grava é o repositório das
	 * movimentações: elas não ficam carregadas no processo.
	 *
	 * @param hoje data atual, para recusar datas no futuro
	 * @throws ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 * @throws ValidacaoException se a data ou a descrição for inválida
	 */
	public Movimentacao registrarMovimentacao(LocalDate data, String descricao, LocalDate hoje) {
		exigirAtivoParaMovimentar();
		return new Movimentacao(getId(), dataDaMovimentacao(data, hoje), descricao);
	}

	/**
	 * Substitui a data e a descrição de uma movimentação deste processo, nas mesmas regras do
	 * registro.
	 *
	 * @return {@code true} se algo mudou
	 * @throws MovimentacaoNaoEncontradaException se a movimentação for de outro processo
	 * @throws ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 * @throws ValidacaoException se a data ou a descrição for inválida
	 */
	public boolean alterarMovimentacao(Movimentacao movimentacao, LocalDate data, String descricao,
			LocalDate hoje) {
		exigirPropria(movimentacao);
		exigirAtivoParaMovimentar();
		return movimentacao.alterar(dataDaMovimentacao(data, hoje), descricao);
	}

	/**
	 * Confere se a movimentação pode sair do processo; quem apaga é o repositório.
	 *
	 * @throws MovimentacaoNaoEncontradaException se a movimentação for de outro processo
	 * @throws ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 */
	public void removerMovimentacao(Movimentacao movimentacao) {
		exigirPropria(movimentacao);
		exigirAtivoParaMovimentar();
	}

	// ------------------------------------------------ prazos e audiências (HU27)

	/**
	 * Agenda um prazo (RF16), pendente. Só em processo ativo; a data inicial, se vier, não passa da
	 * final. Quem chama confere antes que o responsável é usuário ativo do escritório.
	 *
	 * @param prioridade {@code null} vira {@link PrioridadePrazo#MEDIA}
	 * @throws ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 * @throws ValidacaoException se algum dado for inválido ou o processo já tiver {@value #MAXIMO_COMPROMISSOS} prazos
	 */
	public Prazo registrarPrazo(String descricao, UUID responsavelId, LocalDate dataInicio, LocalDate dataFim,
			PrioridadePrazo prioridade) {
		exigirAtivoParaAgendar();
		if (prazos.size() >= MAXIMO_COMPROMISSOS) {
			throw new ValidacaoException("O processo pode ter até " + MAXIMO_COMPROMISSOS + " prazos.");
		}
		Prazo prazo = new Prazo(this, descricao, responsavelId, dataInicio, dataFim, prioridade);
		prazos.add(prazo);
		return prazo;
	}

	/**
	 * Substitui os dados de um prazo pendente.
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws PrazoNaoEncontradoException se o prazo não for deste processo
	 * @throws ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 * @throws CompromissoFinalizadoException se o prazo estiver cumprido ou cancelado
	 */
	public boolean alterarPrazo(UUID prazoId, String descricao, UUID responsavelId, LocalDate dataInicio,
			LocalDate dataFim, PrioridadePrazo prioridade) {
		Prazo prazo = prazo(prazoId);
		exigirAtivoParaAgendar();
		return prazo.alterar(descricao, responsavelId, dataInicio, dataFim, prioridade);
	}

	/**
	 * Cumpre, cancela ou reabre um prazo. Cumprir e cancelar valem em qualquer status do processo
	 * (encerrar o que ficou pendente); reabrir, só em processo ativo.
	 *
	 * @return {@code true} se o status mudou
	 * @throws PrazoNaoEncontradoException se o prazo não for deste processo
	 * @throws ProcessoNaoAtivoException se reabrir em processo suspenso ou desativado
	 * @throws TransicaoDeCompromissoInvalidaException se a ação não partir do status atual
	 */
	public boolean mudarStatusDoPrazo(UUID prazoId, AcaoDoPrazo acao) {
		Prazo prazo = prazo(prazoId);
		if (acao == AcaoDoPrazo.REABRIR && prazo.getStatus() != StatusPrazo.PENDENTE) {
			exigirAtivoParaAgendar();
		}
		return prazo.aplicar(acao);
	}

	/**
	 * Retira o prazo do processo, em qualquer status.
	 *
	 * @return o prazo retirado, para o registro do que saiu
	 * @throws PrazoNaoEncontradoException se o prazo não for deste processo
	 */
	public Prazo removerPrazo(UUID prazoId) {
		Prazo prazo = prazo(prazoId);
		prazos.remove(prazo);
		return prazo;
	}

	/** @throws PrazoNaoEncontradoException se o prazo não for deste processo */
	public Prazo prazo(UUID prazoId) {
		return prazos.stream().filter(prazo -> prazo.getId() != null && prazo.getId().equals(prazoId)).findFirst()
				.orElseThrow(PrazoNaoEncontradoException::new);
	}

	/**
	 * Agenda uma audiência (RF17). Só em processo ativo; a data pode estar no passado (registro de
	 * audiência já ocorrida). Quem chama confere antes que o responsável é usuário ativo do escritório.
	 *
	 * @throws ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 * @throws ValidacaoException se algum dado for inválido ou o processo já tiver {@value #MAXIMO_COMPROMISSOS} audiências
	 */
	public Audiencia agendarAudiencia(TipoAudiencia tipo, Instant dataHora, String local, UUID responsavelId,
			String observacoes) {
		exigirAtivoParaAgendar();
		if (audiencias.size() >= MAXIMO_COMPROMISSOS) {
			throw new ValidacaoException("O processo pode ter até " + MAXIMO_COMPROMISSOS + " audiências.");
		}
		Audiencia audiencia = new Audiencia(this, tipo, dataHora, local, responsavelId, observacoes);
		audiencias.add(audiencia);
		return audiencia;
	}

	/**
	 * Substitui os dados de uma audiência agendada (redesignar é mudar a data).
	 *
	 * @return {@code true} se algum dado mudou
	 * @throws AudienciaNaoEncontradaException se a audiência não for deste processo
	 * @throws ProcessoNaoAtivoException se o processo estiver suspenso ou desativado
	 * @throws CompromissoFinalizadoException se a audiência estiver realizada ou cancelada
	 */
	public boolean alterarAudiencia(UUID audienciaId, TipoAudiencia tipo, Instant dataHora, String local,
			UUID responsavelId, String observacoes) {
		Audiencia audiencia = audiencia(audienciaId);
		exigirAtivoParaAgendar();
		return audiencia.alterar(tipo, dataHora, local, responsavelId, observacoes);
	}

	/**
	 * Realiza, cancela ou reabre uma audiência, nas mesmas regras de status do processo que os
	 * prazos.
	 *
	 * @param agora instante atual: só se realiza audiência que já começou
	 * @return {@code true} se o status mudou
	 * @throws AudienciaNaoEncontradaException se a audiência não for deste processo
	 * @throws ProcessoNaoAtivoException se reabrir em processo suspenso ou desativado
	 * @throws TransicaoDeCompromissoInvalidaException se a ação não partir do status atual
	 */
	public boolean mudarStatusDaAudiencia(UUID audienciaId, AcaoDaAudiencia acao, Instant agora) {
		Audiencia audiencia = audiencia(audienciaId);
		if (acao == AcaoDaAudiencia.REABRIR && audiencia.getStatus() != StatusAudiencia.AGENDADA) {
			exigirAtivoParaAgendar();
		}
		return audiencia.aplicar(acao, agora);
	}

	/**
	 * Retira a audiência do processo, em qualquer status.
	 *
	 * @return a audiência retirada, para o registro do que saiu
	 * @throws AudienciaNaoEncontradaException se a audiência não for deste processo
	 */
	public Audiencia removerAudiencia(UUID audienciaId) {
		Audiencia audiencia = audiencia(audienciaId);
		audiencias.remove(audiencia);
		return audiencia;
	}

	/** @throws AudienciaNaoEncontradaException se a audiência não for deste processo */
	public Audiencia audiencia(UUID audienciaId) {
		return audiencias.stream()
				.filter(audiencia -> audiencia.getId() != null && audiencia.getId().equals(audienciaId)).findFirst()
				.orElseThrow(AudienciaNaoEncontradaException::new);
	}

	private void exigirAtivoParaAgendar() {
		if (status != StatusProcesso.ATIVO) {
			throw new ProcessoNaoAtivoException(status, SO_EM_PROCESSO_ATIVO);
		}
	}

	private void exigirAtivoParaMovimentar() {
		if (status != StatusProcesso.ATIVO) {
			throw new ProcessoNaoAtivoException(status);
		}
	}

	private void exigirPropria(Movimentacao movimentacao) {
		if (movimentacao == null || !movimentacao.getProcessoId().equals(getId())) {
			throw new MovimentacaoNaoEncontradaException();
		}
	}

	private LocalDate dataDaMovimentacao(LocalDate data, LocalDate hoje) {
		if (data == null) {
			throw new ValidacaoException("A data da movimentação é obrigatória.");
		}
		if (data.isAfter(hoje)) {
			throw new ValidacaoException("A data da movimentação não pode estar no futuro.");
		}
		if (data.getYear() < getNumeroCnj().ano()) {
			throw new ValidacaoException("A data da movimentação não pode ser anterior ao ano do número CNJ.");
		}
		return data;
	}

	private void garantirDocumentoUnico(String documento, Parte propria) {
		if (documento != null && partes.stream()
				.anyMatch(outra -> outra != propria && documento.equals(outra.getDocumento()))) {
			throw new DocumentoDaParteRepetidoException();
		}
	}

	private static boolean substituir(Set<UUID> atuais, Set<UUID> novos, String nome) {
		// Sem contains(null): conjuntos imutáveis (Set.of) lançam NullPointerException nele.
		if (novos == null || novos.stream().anyMatch(Objects::isNull)) {
			throw new ValidacaoException("Informe a lista de " + nome + " (use [] para nenhum), sem itens vazios.");
		}
		if (novos.size() > MAXIMO_ENVOLVIDOS) {
			throw new ValidacaoException("O processo pode ter até " + MAXIMO_ENVOLVIDOS + " " + nome + ".");
		}
		if (atuais.equals(novos)) {
			return false;
		}
		atuais.retainAll(novos);
		atuais.addAll(novos);
		return true;
	}

	private void preencher(NumeroCnj numero, String comarca, String vara, String classe, String assunto,
			BigDecimal valorCausa, LocalDate dataDistribuicao, LocalDate hoje) {
		if (numero == null) {
			throw new ValidacaoException("O número CNJ é obrigatório.");
		}
		if (numero.ano() > hoje.getYear()) {
			throw new ValidacaoException("Número CNJ inválido: o ano do ajuizamento está no futuro.");
		}
		this.numeroCnj = numero.valor();
		this.tribunal = numero.tribunal();
		this.comarca = texto(comarca, TAMANHO_COMARCA, "A comarca");
		this.vara = texto(vara, TAMANHO_VARA, "A vara");
		this.classe = texto(classe, TAMANHO_CLASSE, "A classe");
		this.assunto = texto(assunto, TAMANHO_ASSUNTO, "O assunto");
		this.valorCausa = valorValido(valorCausa);
		this.dataDistribuicao = dataValida(dataDistribuicao, numero, hoje);
	}

	private static BigDecimal valorValido(BigDecimal valor) {
		if (valor == null) {
			return null;
		}
		if (valor.signum() < 0) {
			throw new ValidacaoException("O valor da causa não pode ser negativo.");
		}
		if (valor.stripTrailingZeros().scale() > 2) {
			throw new ValidacaoException("O valor da causa deve ter no máximo 2 casas decimais.");
		}
		if (valor.compareTo(VALOR_MAXIMO_CAUSA) > 0) {
			throw new ValidacaoException("O valor da causa passa do máximo permitido.");
		}
		return valor.setScale(2);
	}

	/** A distribuição não fica no futuro nem antes do ano do ajuizamento (AAAA do número). */
	private static LocalDate dataValida(LocalDate data, NumeroCnj numero, LocalDate hoje) {
		if (data == null) {
			return null;
		}
		if (data.isAfter(hoje)) {
			throw new ValidacaoException("A data de distribuição não pode estar no futuro.");
		}
		if (data.getYear() < numero.ano()) {
			throw new ValidacaoException("A data de distribuição não pode ser anterior ao ano do número CNJ.");
		}
		return data;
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

	public NumeroCnj getNumeroCnj() {
		return new NumeroCnj(numeroCnj);
	}

	public String getTribunal() {
		return tribunal;
	}

	public String getComarca() {
		return comarca;
	}

	public String getVara() {
		return vara;
	}

	public String getClasse() {
		return classe;
	}

	public String getAssunto() {
		return assunto;
	}

	public BigDecimal getValorCausa() {
		return valorCausa;
	}

	public LocalDate getDataDistribuicao() {
		return dataDistribuicao;
	}

	public StatusProcesso getStatus() {
		return status;
	}

	public Set<UUID> getClienteIds() {
		return Set.copyOf(clienteIds);
	}

	public Set<UUID> getAdvogadoIds() {
		return Set.copyOf(advogadoIds);
	}

	/** Partes do processo: polo ativo, passivo e terceiros, cada polo em ordem de nome. */
	public List<Parte> getPartes() {
		return partes.stream()
				.sorted(Comparator.comparing(Parte::getPolo).thenComparing(Parte::getNome, String.CASE_INSENSITIVE_ORDER))
				.toList();
	}

	/** Prazos do processo, da data final mais próxima para a mais distante (empate pela ordem de registro). */
	public List<Prazo> getPrazos() {
		return prazos.stream()
				.sorted(Comparator.comparing(Prazo::getDataFim).thenComparing(Prazo::getId,
						Comparator.nullsLast(Comparator.naturalOrder())))
				.toList();
	}

	/** Audiências do processo em ordem de data e hora (empate pela ordem de registro). */
	public List<Audiencia> getAudiencias() {
		return audiencias.stream()
				.sorted(Comparator.comparing(Audiencia::getDataHora).thenComparing(Audiencia::getId,
						Comparator.nullsLast(Comparator.naturalOrder())))
				.toList();
	}

	@Override
	public String toString() {
		return "Processo[id=" + getId() + ", status=" + status + "]";
	}

}
