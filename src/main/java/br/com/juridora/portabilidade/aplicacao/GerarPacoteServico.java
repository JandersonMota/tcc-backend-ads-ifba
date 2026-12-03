package br.com.juridora.portabilidade.aplicacao;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.DigestOutputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.EnumSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.compartilhado.armazenamento.ArmazenamentoDeArquivos;
import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.compartilhado.exportacao.FonteDeExportacao;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.portabilidade.dominio.SolicitacaoDePortabilidade;
import br.com.juridora.portabilidade.dominio.SolicitacaoRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Gera o pacote de uma solicitação (HU35), em segundo plano, no escritório dela:
 * <ol>
 *   <li>marca {@code EM_ANDAMENTO} (só se ainda estiver {@code PENDENTE});</li>
 *   <li>escreve o ZIP num arquivo temporário, lendo todas as fontes numa transação só leitura
 *       {@code REPEATABLE READ}: o mesmo retrato do banco para todos os módulos;</li>
 *   <li>guarda o ZIP no armazenamento de arquivos e marca {@code CONCLUIDA} com o tamanho, o SHA-256
 *       e o prazo.</li>
 * </ol>
 * Qualquer erro marca {@code FALHOU} (com uma mensagem genérica; o detalhe vai para o log) e apaga o
 * que foi gravado. Se a aplicação parar no meio, a manutenção a dá como falha depois de 2 horas.
 */
@Service
public class GerarPacoteServico {

	private static final Logger log = LoggerFactory.getLogger(GerarPacoteServico.class);

	/** Versão do formato do pacote, no manifesto: muda quando a estrutura mudar. */
	static final int VERSAO_DO_PACOTE = 1;

	private final SolicitacaoRepositorio solicitacoes;

	private final List<FonteDeExportacao> fontes;

	private final EmpacotadorDeDados empacotador;

	private final ArmazenamentoDeArquivos armazenamento;

	private final TenantContext tenantContext;

	private final Clock relogio;

	private final TransactionTemplate transacao;

	private final TransactionTemplate retrato;

	GerarPacoteServico(SolicitacaoRepositorio solicitacoes, List<FonteDeExportacao> fontes,
			EmpacotadorDeDados empacotador, ArmazenamentoDeArquivos armazenamento, TenantContext tenantContext,
			Clock relogio, PlatformTransactionManager transacoes) {
		this.solicitacoes = solicitacoes;
		this.fontes = List.copyOf(fontes);
		this.empacotador = empacotador;
		this.armazenamento = armazenamento;
		this.tenantContext = tenantContext;
		this.relogio = relogio;
		this.transacao = new TransactionTemplate(transacoes);
		this.retrato = new TransactionTemplate(transacoes);
		this.retrato.setReadOnly(true);
		this.retrato.setIsolationLevel(TransactionDefinition.ISOLATION_REPEATABLE_READ);
	}

	/** Gera o pacote; chame no escritório da solicitação, fora de transação. */
	public void gerar(UUID solicitacaoId) {
		SolicitacaoDePortabilidade solicitacao = transacao.execute(status -> solicitacoes.buscarParaAlterar(solicitacaoId)
				.filter(encontrada -> encontrada.iniciar(relogio.instant()))
				.orElse(null));
		if (solicitacao == null) {
			return;
		}
		String chave = tenantContext.tenantAtual() + "/" + UUID.randomUUID();
		boolean gravado = false;
		Path temporario = null;
		try {
			temporario = Files.createTempFile("juridora-portabilidade-", ".zip");
			String sha256 = escrever(solicitacao, temporario);
			long tamanho = Files.size(temporario);
			try (InputStream conteudo = Files.newInputStream(temporario)) {
				armazenamento.gravar(chave, conteudo, tamanho, "application/zip");
			}
			gravado = true;
			transacao.executeWithoutResult(status -> solicitacoes.buscarParaAlterar(solicitacaoId).orElseThrow()
					.concluir(chave, tamanho, sha256, relogio.instant()));
			log.info("Pacote de portabilidade {} gerado: {} bytes", solicitacaoId, tamanho);
		}
		catch (Exception excecao) {
			log.error("Falha ao gerar o pacote de portabilidade {}", solicitacaoId, excecao);
			if (gravado) {
				removerSemFalhar(chave);
			}
			transacao.executeWithoutResult(status -> solicitacoes.buscarParaAlterar(solicitacaoId)
					.ifPresent(atual -> atual.falhar(relogio.instant())));
		}
		finally {
			apagarSemFalhar(temporario);
		}
	}

	/** Escreve o pacote no arquivo e devolve o SHA-256 dele em hexadecimal. */
	private String escrever(SolicitacaoDePortabilidade solicitacao, Path destino) throws IOException {
		MessageDigest digest = sha256();
		Set<ConjuntoDeDados> conjuntos = EnumSet.copyOf(solicitacao.getConjuntos());
		try (OutputStream arquivo = new DigestOutputStream(Files.newOutputStream(destino), digest)) {
			retrato.executeWithoutResult(status -> {
				try (EmpacotadorDeDados.Pacote pacote = empacotador.abrir(arquivo, solicitacao.getFormato())) {
					for (ConjuntoDeDados conjunto : conjuntos) {
						fontes.stream()
								.filter(fonte -> fonte.conjunto() == conjunto)
								.forEach(fonte -> fonte.exportar(pacote));
					}
					pacote.concluir(cabecalho(solicitacao, conjuntos));
				}
			});
		}
		return HexFormat.of().formatHex(digest.digest());
	}

	private Map<String, Object> cabecalho(SolicitacaoDePortabilidade solicitacao, Set<ConjuntoDeDados> conjuntos) {
		Map<String, Object> cabecalho = new LinkedHashMap<>();
		cabecalho.put("formato", "juridora-portabilidade");
		cabecalho.put("versao", VERSAO_DO_PACOTE);
		cabecalho.put("tipo", solicitacao.getTipo().name());
		cabecalho.put("formatoDosDados", solicitacao.getFormato().name());
		cabecalho.put("escritorioId", tenantContext.tenantAtual().toString());
		cabecalho.put("solicitacaoId", solicitacao.getId().toString());
		cabecalho.put("solicitadaPor", String.valueOf(solicitacao.getCreatedBy()));
		cabecalho.put("geradoEm", relogio.instant().toString());
		cabecalho.put("conjuntos", conjuntos.stream().map(Enum::name).toList());
		return cabecalho;
	}

	private void removerSemFalhar(String chave) {
		try {
			armazenamento.remover(chave);
		}
		catch (RuntimeException excecao) {
			log.warn("Pacote de portabilidade não foi apagado do armazenamento: {}", chave, excecao);
		}
	}

	private static void apagarSemFalhar(Path temporario) {
		if (temporario == null) {
			return;
		}
		try {
			Files.deleteIfExists(temporario);
		}
		catch (IOException excecao) {
			log.warn("Arquivo temporário não foi apagado: {}", temporario, excecao);
		}
	}

	private static MessageDigest sha256() {
		try {
			return MessageDigest.getInstance("SHA-256");
		}
		catch (NoSuchAlgorithmException excecao) {
			throw new IllegalStateException(excecao);
		}
	}

}
