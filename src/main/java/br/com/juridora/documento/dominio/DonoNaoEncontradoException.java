package br.com.juridora.documento.dominio;

import br.com.juridora.compartilhado.excecao.RecursoNaoEncontradoException;

/**
 * O cliente, processo, atividade ou contrato da rota não existe ou é de outro escritório (RN02):
 * o mesmo 404 da rota do próprio recurso.
 */
public class DonoNaoEncontradoException extends RecursoNaoEncontradoException {

	public DonoNaoEncontradoException(TipoVinculo vinculo) {
		super(tipo(vinculo), mensagem(vinculo));
	}

	private static String tipo(TipoVinculo vinculo) {
		return switch (vinculo) {
			case CLIENTE -> "cliente-nao-encontrado";
			case PROCESSO -> "processo-nao-encontrado";
			case ATIVIDADE -> "atividade-nao-encontrada";
			case CONTRATO -> "contrato-nao-encontrado";
		};
	}

	private static String mensagem(TipoVinculo vinculo) {
		return switch (vinculo) {
			case CLIENTE -> "Cliente não encontrado.";
			case PROCESSO -> "Processo não encontrado.";
			case ATIVIDADE -> "Atividade não encontrada.";
			case CONTRATO -> "Contrato não encontrado.";
		};
	}

}
