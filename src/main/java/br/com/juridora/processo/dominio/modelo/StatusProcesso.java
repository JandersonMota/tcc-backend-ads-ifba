package br.com.juridora.processo.dominio.modelo;

/**
 * Situação do processo no escritório (HU14). Todas contam no limite do plano (RN09): só a
 * exclusão libera vaga.
 */
public enum StatusProcesso {
	/** Em andamento. */
	ATIVO,
	/** Parado por decisão judicial ou acordo (ex.: sobrestamento). */
	SUSPENSO,
	/** Encerrado, baixado ou fora do acompanhamento; continua consultável. */
	DESATIVADO
}
