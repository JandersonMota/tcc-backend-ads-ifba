package br.com.juridora.processo.dominio.modelo;

/** Prazos pendentes dos processos ativos do escritório (dashboard, HU27): vencidos e próximos. */
public record ContagemDePrazos(long vencidos, long proximos) {
}
