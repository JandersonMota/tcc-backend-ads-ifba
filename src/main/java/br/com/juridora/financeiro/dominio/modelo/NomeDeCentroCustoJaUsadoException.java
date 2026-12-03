package br.com.juridora.financeiro.dominio.modelo;

import br.com.juridora.compartilhado.excecao.ConflitoException;

/** Já existe centro de custo com esse nome no escritório, sem diferenciar maiúsculas (HU31, 409). */
public class NomeDeCentroCustoJaUsadoException extends ConflitoException {

	public NomeDeCentroCustoJaUsadoException() {
		super("centro-custo-ja-existe", "Já existe um centro de custo com este nome.");
	}

}
