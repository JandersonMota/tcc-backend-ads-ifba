package br.com.juridora.portabilidade.dominio;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import br.com.juridora.compartilhado.dominio.EntidadeTenant;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Pedido de backup ou exportação dos dados do escritório (HU35, RF38, RF39), feito pelo
 * proprietário. Nasce {@code PENDENTE}; uma tarefa em segundo plano gera o pacote ZIP e o guarda
 * no armazenamento de arquivos até {@link #getExpiraEm()} (7 dias, decisão do autor em
 * 03/12/2026). Quem pediu e quando ficam nas colunas de controle.
 */
@Entity
@Table(name = "solicitacao_portabilidade")
public class SolicitacaoDePortabilidade extends EntidadeTenant {

	/** Por quanto tempo o arquivo gerado fica disponível. */
	public static final Duration VALIDADE_DO_ARQUIVO = Duration.ofDays(7);

	/** Mensagem que o usuário vê quando a geração falha; o detalhe vai só para o log. */
	public static final String ERRO_NA_GERACAO = "Não foi possível gerar o arquivo. Tente de novo.";

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20, updatable = false)
	private TipoSolicitacao tipo;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10, updatable = false)
	private FormatoDosDados formato;

	/** Os conjuntos, na ordem de {@link ConjuntoDeDados}; gravado como array no PostgreSQL. */
	@JdbcTypeCode(SqlTypes.ARRAY)
	@Column(nullable = false, updatable = false)
	private List<String> conjuntos = new ArrayList<>();

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private StatusSolicitacao status;

	@Column(name = "chave_armazenamento", length = 200)
	private String chaveArmazenamento;

	private Long tamanho;

	@Column(length = 64)
	private String sha256;

	@Column(length = 200)
	private String erro;

	@Column(name = "iniciada_em")
	private Instant iniciadaEm;

	@Column(name = "concluida_em")
	private Instant concluidaEm;

	@Column(name = "expira_em")
	private Instant expiraEm;

	protected SolicitacaoDePortabilidade() {
	}

	private SolicitacaoDePortabilidade(TipoSolicitacao tipo, FormatoDosDados formato, Set<ConjuntoDeDados> conjuntos) {
		this.tipo = tipo;
		this.formato = formato;
		this.conjuntos = conjuntos.stream().sorted().map(Enum::name).toList();
		this.status = StatusSolicitacao.PENDENTE;
	}

	/** Backup completo (RN25): todos os conjuntos, em JSON, com os arquivos dos documentos. */
	public static SolicitacaoDePortabilidade backup() {
		return new SolicitacaoDePortabilidade(TipoSolicitacao.BACKUP, FormatoDosDados.JSON,
				EnumSet.allOf(ConjuntoDeDados.class));
	}

	/**
	 * Exportação dos conjuntos escolhidos (RN26), no formato escolhido.
	 *
	 * @throws ValidacaoException sem conjunto ou sem formato
	 */
	public static SolicitacaoDePortabilidade exportacao(Collection<ConjuntoDeDados> conjuntos,
			FormatoDosDados formato) {
		if (conjuntos == null || conjuntos.isEmpty() || conjuntos.stream().anyMatch(Objects::isNull)) {
			throw new ValidacaoException("Escolha ao menos um conjunto de dados, sem itens vazios.");
		}
		if (formato == null) {
			throw new ValidacaoException("Escolha o formato: JSON ou CSV.");
		}
		return new SolicitacaoDePortabilidade(TipoSolicitacao.EXPORTACAO, formato, EnumSet.copyOf(conjuntos));
	}

	/** @return {@code false} se não estava pendente (outra execução já começou ou terminou) */
	public boolean iniciar(Instant agora) {
		if (status != StatusSolicitacao.PENDENTE) {
			return false;
		}
		status = StatusSolicitacao.EM_ANDAMENTO;
		iniciadaEm = agora;
		return true;
	}

	/** O pacote foi gerado e guardado na chave. */
	public void concluir(String chave, long tamanho, String sha256, Instant agora) {
		exigirEmAndamento();
		this.chaveArmazenamento = Objects.requireNonNull(chave);
		this.tamanho = tamanho;
		this.sha256 = Objects.requireNonNull(sha256);
		this.status = StatusSolicitacao.CONCLUIDA;
		this.concluidaEm = agora;
		this.expiraEm = agora.plus(VALIDADE_DO_ARQUIVO);
	}

	public void falhar(Instant agora) {
		exigirEmAndamento();
		this.status = StatusSolicitacao.FALHOU;
		this.erro = ERRO_NA_GERACAO;
		this.concluidaEm = agora;
	}

	/** O arquivo pode ser baixado agora? */
	public boolean disponivel(Instant agora) {
		return status == StatusSolicitacao.CONCLUIDA && agora.isBefore(expiraEm);
	}

	/** Concluída com o prazo vencido, mesmo antes de a manutenção marcá-la, ou já marcada. */
	public boolean expirada(Instant agora) {
		return status == StatusSolicitacao.EXPIRADA
				|| (status == StatusSolicitacao.CONCLUIDA && !agora.isBefore(expiraEm));
	}

	private void exigirEmAndamento() {
		if (status != StatusSolicitacao.EM_ANDAMENTO) {
			throw new IllegalStateException("solicitação não está em andamento: " + status);
		}
	}

	public TipoSolicitacao getTipo() {
		return tipo;
	}

	public FormatoDosDados getFormato() {
		return formato;
	}

	public List<ConjuntoDeDados> getConjuntos() {
		return conjuntos.stream().map(ConjuntoDeDados::valueOf).toList();
	}

	public StatusSolicitacao getStatus() {
		return status;
	}

	public String getChaveArmazenamento() {
		return chaveArmazenamento;
	}

	public Long getTamanho() {
		return tamanho;
	}

	public String getSha256() {
		return sha256;
	}

	public String getErro() {
		return erro;
	}

	public Instant getIniciadaEm() {
		return iniciadaEm;
	}

	public Instant getConcluidaEm() {
		return concluidaEm;
	}

	public Instant getExpiraEm() {
		return expiraEm;
	}

	@Override
	public String toString() {
		return "SolicitacaoDePortabilidade[" + getId() + ", " + tipo + ", " + status + "]";
	}

}
