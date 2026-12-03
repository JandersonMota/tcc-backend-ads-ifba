package br.com.juridora.compartilhado.exportacao;

import java.util.Objects;

/** Um valor que já é JSON (uma coluna {@code jsonb}): no JSON entra como está; no CSV, como texto. */
public record ValorJson(String json) {

	public ValorJson {
		Objects.requireNonNull(json);
	}

}
