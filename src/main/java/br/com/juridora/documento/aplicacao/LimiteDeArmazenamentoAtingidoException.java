package br.com.juridora.documento.aplicacao;

import br.com.juridora.compartilhado.excecao.RegraNegocioException;
import org.springframework.util.unit.DataSize;

/**
 * RN09: o arquivo faria os documentos do escritório passarem do espaço do plano. Bloqueia só o
 * anexo; excluir documentos libera espaço.
 */
public class LimiteDeArmazenamentoAtingidoException extends RegraNegocioException {

	public LimiteDeArmazenamentoAtingidoException(DataSize limite) {
		super("limite-do-plano", "O plano do escritório permite até " + legivel(limite)
				+ " em documentos. Para anexar este arquivo, exclua documentos para liberar espaço.");
	}

	private static String legivel(DataSize limite) {
		long megabytes = limite.toMegabytes();
		return megabytes >= 1024 && megabytes % 1024 == 0 ? (megabytes / 1024) + " GB" : megabytes + " MB";
	}

}
