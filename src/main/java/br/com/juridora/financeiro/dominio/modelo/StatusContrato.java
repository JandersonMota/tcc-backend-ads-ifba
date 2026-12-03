package br.com.juridora.financeiro.dominio.modelo;

/**
 * Status gravado do contrato (HU31): nasce {@code VIGENTE}; {@code ENCERRADO} quando o serviço
 * terminou e {@code CANCELADO} quando foi desfeito, os dois por ação do usuário e reabertos de volta
 * a {@code VIGENTE}. "Vencido" (vigente com o fim já passado) é calculado, não gravado.
 */
public enum StatusContrato {

	VIGENTE,
	ENCERRADO,
	CANCELADO

}
