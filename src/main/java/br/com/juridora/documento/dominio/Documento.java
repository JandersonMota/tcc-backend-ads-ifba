package br.com.juridora.documento.dominio;

import java.text.Normalizer;
import java.util.HexFormat;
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
 * Arquivo anexado a um cliente, processo, atividade ou contrato (HU33, RF36). Aqui ficam os
 * metadados; o conteúdo fica no armazenamento de arquivos, na {@link #getChaveArmazenamento() chave},
 * que não usa o nome enviado (sem travessia de diretório). Imutável: trocar o arquivo é excluir e
 * anexar de novo. Quem anexou e quando ficam nas colunas de controle ({@code created_by},
 * {@code created_at}).
 */
@Entity
@Table(name = "documento")
public class Documento extends EntidadeTenant {

	/** Tamanho máximo de um arquivo: 25 MB (decisão do autor em 03/12/2026). */
	public static final long TAMANHO_MAXIMO = 25L * 1024 * 1024;

	public static final int TAMANHO_NOME = 255;

	public static final int TAMANHO_DESCRICAO = 500;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20, updatable = false)
	private TipoVinculo vinculo;

	@Column(name = "vinculo_id", nullable = false, updatable = false)
	private UUID vinculoId;

	@Column(name = "nome_arquivo", nullable = false, length = TAMANHO_NOME, updatable = false)
	private String nomeArquivo;

	@Column(name = "tipo_conteudo", nullable = false, length = 100, updatable = false)
	private String tipoConteudo;

	@Column(nullable = false, updatable = false)
	private long tamanho;

	@Column(nullable = false, length = 64, updatable = false)
	private String sha256;

	@Column(name = "chave_armazenamento", nullable = false, length = 200, updatable = false)
	private String chaveArmazenamento;

	@Column(length = TAMANHO_DESCRICAO, updatable = false)
	private String descricao;

	protected Documento() {
	}

	/**
	 * @param arquivo o arquivo já conferido e gravado no armazenamento
	 * @throws ValidacaoException se a descrição for longa demais
	 */
	public Documento(TipoVinculo vinculo, UUID vinculoId, ArquivoRecebido arquivo, String descricao) {
		this.vinculo = Objects.requireNonNull(vinculo, "vínculo é obrigatório");
		this.vinculoId = Objects.requireNonNull(vinculoId, "dono é obrigatório");
		Objects.requireNonNull(arquivo, "arquivo é obrigatório");
		this.nomeArquivo = arquivo.nome();
		this.tipoConteudo = arquivo.tipo().tipoConteudo();
		this.tamanho = arquivo.tamanho();
		this.sha256 = HexFormat.of().formatHex(Objects.requireNonNull(arquivo.sha256(), "hash é obrigatório"));
		this.chaveArmazenamento = Objects.requireNonNull(arquivo.chave(), "chave é obrigatória");
		this.descricao = descricao(descricao);
	}

	/**
	 * Nome para guardar e exibir: só a última parte de um caminho, em NFC, sem caracteres de
	 * controle nem espaços nas pontas; longo demais, encurta antes da extensão.
	 *
	 * @throws ValidacaoException se sobrar vazio
	 */
	public static String nomeLimpo(String enviado) {
		if (enviado == null) {
			throw new ValidacaoException("O nome do arquivo é obrigatório.");
		}
		String nome = enviado.substring(Math.max(enviado.lastIndexOf('/'), enviado.lastIndexOf('\\')) + 1);
		nome = Normalizer.normalize(nome, Normalizer.Form.NFC).replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]", "").strip();
		if (nome.isEmpty() || nome.equals(".") || nome.equals("..")) {
			throw new ValidacaoException("O nome do arquivo é obrigatório.");
		}
		if (nome.length() > TAMANHO_NOME) {
			int ponto = nome.lastIndexOf('.');
			String extensao = ponto > 0 && nome.length() - ponto <= 10 ? nome.substring(ponto) : "";
			nome = nome.substring(0, TAMANHO_NOME - extensao.length()).strip() + extensao;
		}
		return nome;
	}

	private static String descricao(String descricao) {
		if (descricao == null || descricao.isBlank()) {
			return null;
		}
		String limpa = descricao.strip();
		if (limpa.length() > TAMANHO_DESCRICAO) {
			throw new ValidacaoException("A descrição deve ter até " + TAMANHO_DESCRICAO + " caracteres.");
		}
		return limpa;
	}

	public TipoVinculo getVinculo() {
		return vinculo;
	}

	public UUID getVinculoId() {
		return vinculoId;
	}

	public String getNomeArquivo() {
		return nomeArquivo;
	}

	public String getTipoConteudo() {
		return tipoConteudo;
	}

	public long getTamanho() {
		return tamanho;
	}

	public String getSha256() {
		return sha256;
	}

	public String getChaveArmazenamento() {
		return chaveArmazenamento;
	}

	public String getDescricao() {
		return descricao;
	}

	@Override
	public String toString() {
		return "Documento[id=" + getId() + "]";
	}

}
