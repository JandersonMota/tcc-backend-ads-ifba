package br.com.juridora.portabilidade.adaptador.entrada.web;

import java.util.Set;

import br.com.juridora.compartilhado.exportacao.ConjuntoDeDados;
import br.com.juridora.portabilidade.dominio.FormatoDosDados;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

/** Os conjuntos de dados e o formato da exportação (HU35, RN26). */
record ExportacaoRequest(@NotEmpty Set<@NotNull ConjuntoDeDados> conjuntos, @NotNull FormatoDosDados formato) {
}
