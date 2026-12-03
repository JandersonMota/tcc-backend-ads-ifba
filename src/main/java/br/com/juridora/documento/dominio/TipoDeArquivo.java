package br.com.juridora.documento.dominio;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Tipos de arquivo aceitos nos documentos (HU33), pela extensão do nome. O tipo de conteúdo gravado
 * e devolvido no download vem daqui, nunca do que o navegador informou; e o começo do arquivo
 * precisa ter a assinatura do formato (OWASP File Upload Cheat Sheet): um executável renomeado
 * para {@code .pdf} é recusado. HTML, SVG e scripts ficam de fora: seriam executados ao abrir.
 */
public enum TipoDeArquivo {

	PDF("pdf", "application/pdf", Formato.PDF),
	PNG("png", "image/png", Formato.PNG),
	JPG("jpg", "image/jpeg", Formato.JPEG),
	JPEG("jpeg", "image/jpeg", Formato.JPEG),
	WEBP("webp", "image/webp", Formato.WEBP),
	HEIC("heic", "image/heic", Formato.HEIF),
	DOC("doc", "application/msword", Formato.OLE),
	DOCX("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", Formato.ZIP),
	XLS("xls", "application/vnd.ms-excel", Formato.OLE),
	XLSX("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", Formato.ZIP),
	PPT("ppt", "application/vnd.ms-powerpoint", Formato.OLE),
	PPTX("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation", Formato.ZIP),
	ODT("odt", "application/vnd.oasis.opendocument.text", Formato.ZIP),
	ODS("ods", "application/vnd.oasis.opendocument.spreadsheet", Formato.ZIP),
	RTF("rtf", "application/rtf", Formato.RTF),
	TXT("txt", "text/plain", Formato.TEXTO),
	CSV("csv", "text/csv", Formato.TEXTO),
	ZIP("zip", "application/zip", Formato.ZIP),
	/** Assinatura destacada de documento assinado digitalmente (ICP-Brasil, CAdES). */
	P7S("p7s", "application/pkcs7-signature", Formato.PKCS7);

	/** Quantos bytes do começo do arquivo bastam para conferir a assinatura. */
	public static final int BYTES_DA_ASSINATURA = 8192;

	private final String extensao;

	private final String tipoConteudo;

	private final Formato formato;

	TipoDeArquivo(String extensao, String tipoConteudo, Formato formato) {
		this.extensao = extensao;
		this.tipoConteudo = tipoConteudo;
		this.formato = formato;
	}

	public String extensao() {
		return extensao;
	}

	public String tipoConteudo() {
		return tipoConteudo;
	}

	/** O tipo pela extensão do nome do arquivo, sem diferenciar maiúsculas; vazio se não for aceito. */
	public static Optional<TipoDeArquivo> doNome(String nomeArquivo) {
		int ponto = nomeArquivo.lastIndexOf('.');
		if (ponto < 0 || ponto == nomeArquivo.length() - 1) {
			return Optional.empty();
		}
		String extensao = nomeArquivo.substring(ponto + 1).toLowerCase(Locale.ROOT);
		return Arrays.stream(values()).filter(tipo -> tipo.extensao.equals(extensao)).findFirst();
	}

	/**
	 * O começo do arquivo tem a assinatura do formato?
	 *
	 * @param inicio os primeiros bytes do arquivo (até {@link #BYTES_DA_ASSINATURA})
	 */
	public boolean confere(byte[] inicio) {
		return formato.confere(inicio);
	}

	/** As extensões aceitas, para a mensagem de erro e a documentação. */
	public static String extensoesAceitas() {
		return String.join(", ", Arrays.stream(values()).map(TipoDeArquivo::extensao).toList());
	}

	private enum Formato {

		PDF {
			@Override
			boolean confere(byte[] b) {
				return comeca(b, 0, "%PDF-");
			}
		},
		PNG {
			@Override
			boolean confere(byte[] b) {
				return comeca(b, 0, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A);
			}
		},
		JPEG {
			@Override
			boolean confere(byte[] b) {
				return comeca(b, 0, 0xFF, 0xD8, 0xFF);
			}
		},
		WEBP {
			@Override
			boolean confere(byte[] b) {
				return comeca(b, 0, "RIFF") && comeca(b, 8, "WEBP");
			}
		},
		HEIF {
			@Override
			boolean confere(byte[] b) {
				return comeca(b, 4, "ftyp") && (comeca(b, 8, "heic") || comeca(b, 8, "heix")
						|| comeca(b, 8, "mif1") || comeca(b, 8, "msf1") || comeca(b, 8, "hevc"));
			}
		},
		/** Office 97-2003 (Compound File Binary). */
		OLE {
			@Override
			boolean confere(byte[] b) {
				return comeca(b, 0, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1);
			}
		},
		/** ZIP com conteúdo (Office Open XML e OpenDocument também são ZIP). */
		ZIP {
			@Override
			boolean confere(byte[] b) {
				return comeca(b, 0, 'P', 'K', 0x03, 0x04);
			}
		},
		RTF {
			@Override
			boolean confere(byte[] b) {
				return comeca(b, 0, "{\\rtf");
			}
		},
		/** DER (sequência ASN.1) ou PEM. */
		PKCS7 {
			@Override
			boolean confere(byte[] b) {
				return comeca(b, 0, 0x30) || comeca(b, 0, "-----BEGIN");
			}
		},
		/** Texto: sem byte nulo no começo, o que separa texto (UTF-8, Latin-1) de binário. */
		TEXTO {
			@Override
			boolean confere(byte[] b) {
				for (byte valor : b) {
					if (valor == 0) {
						return false;
					}
				}
				return b.length > 0;
			}
		};

		abstract boolean confere(byte[] inicio);

		private static boolean comeca(byte[] b, int posicao, String texto) {
			return comeca(b, posicao, texto.getBytes(StandardCharsets.US_ASCII));
		}

		private static boolean comeca(byte[] b, int posicao, int... esperado) {
			byte[] bytes = new byte[esperado.length];
			for (int i = 0; i < esperado.length; i++) {
				bytes[i] = (byte) esperado[i];
			}
			return comeca(b, posicao, bytes);
		}

		private static boolean comeca(byte[] b, int posicao, byte[] esperado) {
			if (b.length < posicao + esperado.length) {
				return false;
			}
			return Arrays.equals(b, posicao, posicao + esperado.length, esperado, 0, esperado.length);
		}

	}

}
