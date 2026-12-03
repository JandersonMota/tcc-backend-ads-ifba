package br.com.juridora.documento.aplicacao;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

import br.com.juridora.compartilhado.armazenamento.ArmazenamentoDeArquivos;
import br.com.juridora.compartilhado.excecao.ValidacaoException;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.documento.DadosDocumento;
import br.com.juridora.documento.DocumentoAnexadoEvent;
import br.com.juridora.documento.DocumentoExcluidoEvent;
import br.com.juridora.documento.dominio.ArquivoMuitoGrandeException;
import br.com.juridora.documento.dominio.ArquivoRecebido;
import br.com.juridora.documento.dominio.Documento;
import br.com.juridora.documento.dominio.DocumentoNaoEncontradoException;
import br.com.juridora.documento.dominio.DocumentoRepositorio;
import br.com.juridora.documento.dominio.TipoDeArquivo;
import br.com.juridora.documento.dominio.TipoDeArquivoNaoAceitoException;
import br.com.juridora.documento.dominio.TipoVinculo;
import br.com.juridora.escritorio.EscritorioApi;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.unit.DataSize;

/**
 * Documentos anexados a cliente, processo, atividade ou contrato (HU33, RF36): anexar, listar,
 * consultar, baixar e excluir. Tudo roda no tenant do token e sob RLS; a permissão (a do dono:
 * {@code *_VISUALIZAR} para ver e baixar, {@code *_EDITAR} para anexar e excluir) é exigida no
 * controller.
 * <p>
 * Anexar segue a ordem recomendada para upload (OWASP): confere nome, extensão, tamanho e a
 * assinatura do conteúdo; confere o dono e a cota sem trava (para não gravar à toa); grava o
 * conteúdo no armazenamento fora de transação, calculando o SHA-256; e só então, numa transação
 * curta, trava o dono ({@code FOR SHARE}) e a cota (trava consultiva) e grava os metadados. Se essa
 * transação falhar, o conteúdo gravado é apagado. A exclusão apaga o conteúdo depois do commit.
 */
@Service
public class DocumentosServico {

	private static final Logger log = LoggerFactory.getLogger(DocumentosServico.class);

	private final DocumentoRepositorio documentos;

	private final ArmazenamentoDeArquivos armazenamento;

	private final ConferenciaDoDono dono;

	private final EscritorioApi escritorioApi;

	private final TenantContext tenantContext;

	private final ApplicationEventPublisher eventos;

	private final Clock relogio;

	private final TransactionTemplate transacao;

	private final TransactionTemplate leitura;

	DocumentosServico(DocumentoRepositorio documentos, ArmazenamentoDeArquivos armazenamento, ConferenciaDoDono dono,
			EscritorioApi escritorioApi, TenantContext tenantContext, ApplicationEventPublisher eventos, Clock relogio,
			PlatformTransactionManager transacoes) {
		this.documentos = documentos;
		this.armazenamento = armazenamento;
		this.dono = dono;
		this.escritorioApi = escritorioApi;
		this.tenantContext = tenantContext;
		this.eventos = eventos;
		this.relogio = relogio;
		this.transacao = new TransactionTemplate(transacoes);
		this.leitura = new TransactionTemplate(transacoes);
		this.leitura.setReadOnly(true);
	}

	/**
	 * @throws ValidacaoException se o arquivo vier sem nome, vazio ou com descrição longa demais
	 * @throws TipoDeArquivoNaoAceitoException se a extensão não for aceita ou o conteúdo não for dela
	 * @throws ArquivoMuitoGrandeException se passar de {@link Documento#TAMANHO_MAXIMO}
	 * @throws br.com.juridora.documento.dominio.DonoNaoEncontradoException se o dono não existir
	 * @throws LimiteDeArmazenamentoAtingidoException se o arquivo estourar o espaço do plano (RN09)
	 */
	public DadosDoDocumento anexar(TipoVinculo vinculo, UUID vinculoId, ArquivoEnviado arquivo, String descricao) {
		String nome = Documento.nomeLimpo(arquivo.nome());
		TipoDeArquivo tipo = TipoDeArquivo.doNome(nome).orElseThrow(TipoDeArquivoNaoAceitoException::new);
		long tamanho = arquivo.tamanho();
		if (tamanho <= 0) {
			throw new ValidacaoException("O arquivo está vazio.");
		}
		if (tamanho > Documento.TAMANHO_MAXIMO) {
			throw new ArquivoMuitoGrandeException();
		}
		if (!tipo.confere(inicio(arquivo))) {
			throw new TipoDeArquivoNaoAceitoException();
		}
		leitura.executeWithoutResult(status -> {
			dono.exigir(vinculo, vinculoId);
			garantirEspaco(documentos.espacoUsado(), tamanho);
		});

		String chave = tenantContext.tenantAtual() + "/" + UUID.randomUUID();
		try {
			byte[] sha256 = gravar(chave, arquivo, tamanho, tipo);
			ArquivoRecebido recebido = new ArquivoRecebido(nome, tipo, tamanho, sha256, chave);
			return transacao.execute(status -> registrar(vinculo, vinculoId, recebido, descricao));
		}
		catch (RuntimeException excecao) {
			removerSemFalhar(chave);
			throw excecao;
		}
	}

	private DadosDoDocumento registrar(TipoVinculo vinculo, UUID vinculoId, ArquivoRecebido arquivo,
			String descricao) {
		Documento novo = new Documento(vinculo, vinculoId, arquivo, descricao);
		dono.travar(vinculo, vinculoId);
		garantirEspaco(documentos.espacoUsadoComTrava(), arquivo.tamanho());
		Documento gravado = documentos.adicionar(novo);
		eventos.publishEvent(new DocumentoAnexadoEvent(tenantContext.tenantAtual(), gravado.getId(), dados(gravado),
				tenantContext.usuarioAtual(), relogio.instant()));
		return DadosDoDocumento.de(gravado);
	}

	/** Documentos do dono, do mais recente para o mais antigo. */
	public Page<DadosDoDocumento> listar(TipoVinculo vinculo, UUID vinculoId, Pageable pagina) {
		return leitura.execute(status -> {
			dono.exigir(vinculo, vinculoId);
			return documentos.listar(vinculo, vinculoId, pagina).map(DadosDoDocumento::de);
		});
	}

	public DadosDoDocumento buscar(TipoVinculo vinculo, UUID vinculoId, UUID id) {
		return leitura.execute(status -> DadosDoDocumento.de(encontrar(vinculo, vinculoId, id)));
	}

	/** Os metadados e o conteúdo aberto, lido fora da transação. */
	public ConteudoDoDocumento baixar(TipoVinculo vinculo, UUID vinculoId, UUID id) {
		Documento documento = leitura.execute(status -> encontrar(vinculo, vinculoId, id));
		return new ConteudoDoDocumento(DadosDoDocumento.de(documento),
				armazenamento.abrir(documento.getChaveArmazenamento()));
	}

	/** Exclui o documento; o conteúdo sai do armazenamento depois do commit. */
	public void excluir(TipoVinculo vinculo, UUID vinculoId, UUID id) {
		transacao.executeWithoutResult(status -> {
			Documento documento = encontrar(vinculo, vinculoId, id);
			documentos.excluir(documento);
			removerDepoisDoCommit(List.of(documento.getChaveArmazenamento()));
			eventos.publishEvent(new DocumentoExcluidoEvent(tenantContext.tenantAtual(), id, dados(documento),
					tenantContext.usuarioAtual(), relogio.instant()));
		});
	}

	/**
	 * Tira todos os documentos do dono excluído (cliente, processo, atividade ou contrato). Sem evento
	 * por documento: a exclusão do dono já é auditada.
	 */
	public void excluirDoDono(TipoVinculo vinculo, UUID vinculoId) {
		transacao.executeWithoutResult(status -> {
			List<Documento> doDono = documentos.todosDoDono(vinculo, vinculoId);
			doDono.forEach(documentos::excluir);
			removerDepoisDoCommit(doDono.stream().map(Documento::getChaveArmazenamento).toList());
		});
	}

	private Documento encontrar(TipoVinculo vinculo, UUID vinculoId, UUID id) {
		dono.exigir(vinculo, vinculoId);
		return documentos.buscar(vinculo, vinculoId, id).orElseThrow(DocumentoNaoEncontradoException::new);
	}

	private void garantirEspaco(long usado, long tamanho) {
		DataSize limite = escritorioApi.limitesDoPlano().armazenamento();
		if (usado + tamanho > limite.toBytes()) {
			throw new LimiteDeArmazenamentoAtingidoException(limite);
		}
	}

	private static byte[] inicio(ArquivoEnviado arquivo) {
		try (InputStream entrada = arquivo.abrir()) {
			return entrada.readNBytes(TipoDeArquivo.BYTES_DA_ASSINATURA);
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
	}

	/** Grava o conteúdo e devolve o SHA-256 do que foi gravado. */
	private byte[] gravar(String chave, ArquivoEnviado arquivo, long tamanho, TipoDeArquivo tipo) {
		MessageDigest sha256 = novoSha256();
		try (InputStream entrada = new LimitadoAoTamanho(new DigestInputStream(arquivo.abrir(), sha256), tamanho)) {
			armazenamento.gravar(chave, entrada, tamanho, tipo.tipoConteudo());
		}
		catch (IOException excecao) {
			throw new UncheckedIOException(excecao);
		}
		return sha256.digest();
	}

	private void removerDepoisDoCommit(List<String> chaves) {
		if (chaves.isEmpty()) {
			return;
		}
		TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {

			@Override
			public void afterCommit() {
				chaves.forEach(DocumentosServico.this::removerSemFalhar);
			}

		});
	}

	/** Um conteúdo que não sai fica órfão no armazenamento, sem metadados: não é visto por ninguém. */
	private void removerSemFalhar(String chave) {
		try {
			armazenamento.remover(chave);
		}
		catch (RuntimeException excecao) {
			log.warn("Conteúdo de documento não removido do armazenamento (chave {})", chave, excecao);
		}
	}

	private static MessageDigest novoSha256() {
		try {
			return MessageDigest.getInstance("SHA-256");
		}
		catch (NoSuchAlgorithmException excecao) {
			throw new IllegalStateException("SHA-256 indisponível", excecao);
		}
	}

	static DadosDocumento dados(Documento documento) {
		return new DadosDocumento(documento.getVinculo().name(), documento.getVinculoId().toString(),
				documento.getNomeArquivo(), documento.getTipoConteudo(), String.valueOf(documento.getTamanho()),
				documento.getSha256(), documento.getDescricao());
	}

	/** Lê no máximo o tamanho informado: o armazenamento recebe exatamente os bytes declarados. */
	private static final class LimitadoAoTamanho extends FilterInputStream {

		private long restante;

		LimitadoAoTamanho(InputStream entrada, long tamanho) {
			super(entrada);
			this.restante = tamanho;
		}

		@Override
		public int read() throws IOException {
			if (restante <= 0) {
				return -1;
			}
			int lido = super.read();
			if (lido >= 0) {
				restante--;
			}
			return lido;
		}

		@Override
		public int read(byte[] destino, int inicio, int quantidade) throws IOException {
			if (restante <= 0) {
				return -1;
			}
			int lidos = super.read(destino, inicio, (int) Math.min(quantidade, restante));
			if (lidos > 0) {
				restante -= lidos;
			}
			return lidos;
		}

		@Override
		public long skip(long quantidade) {
			return 0;
		}

		@Override
		public boolean markSupported() {
			return false;
		}

	}

}
