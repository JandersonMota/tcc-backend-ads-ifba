package br.com.juridora.processo.dominio.modelo;

/**
 * Filtro da lista de processos (HU14).
 *
 * @param busca  trecho do número CNJ (com ou sem pontuação), da classe ou do assunto; {@code null} para não filtrar
 * @param status {@code null} para todos os status
 */
public record FiltroProcessos(String busca, StatusProcesso status) {

	public FiltroProcessos {
		busca = busca == null || busca.isBlank() ? null : busca.strip();
	}

}
