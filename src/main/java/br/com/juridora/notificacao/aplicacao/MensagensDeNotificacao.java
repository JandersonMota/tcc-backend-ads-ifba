package br.com.juridora.notificacao.aplicacao;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Map;

/**
 * Textos das notificações (HU34), em português, com datas no fuso do escritório
 * ({@code America/Sao_Paulo}). Montados na hora do evento: renomear a atividade depois não muda a
 * notificação.
 */
final class MensagensDeNotificacao {

	static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	/** Do comentário, só o começo: a notificação é um aviso, o texto inteiro está na atividade. */
	static final int TRECHO_DO_COMENTARIO = 200;

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private static final DateTimeFormatter DATA_E_HORA = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

	/**
	 * Os tipos de audiência do processo (HU27) por extenso; {@code OUTRA} e os desconhecidos ficam
	 * só "Audiência".
	 */
	private static final Map<String, String> TIPOS_DE_AUDIENCIA = Map.of("CONCILIACAO", "de conciliação",
			"MEDIACAO", "de mediação", "INSTRUCAO", "de instrução", "JULGAMENTO", "de julgamento",
			"INSTRUCAO_E_JULGAMENTO", "de instrução e julgamento", "UNA", "una", "JUSTIFICACAO", "de justificação");

	private MensagensDeNotificacao() {
	}

	static String atividadeDelegada(String titulo) {
		return "Atividade delegada a você: “" + titulo + "”.";
	}

	static String atividadeNaFila(String equipe, String titulo) {
		return "Nova atividade na fila da equipe " + equipe + ": “" + titulo + "”.";
	}

	static String atividadeComentada(String titulo, String comentario) {
		String trecho = comentario.strip();
		if (trecho.length() > TRECHO_DO_COMENTARIO) {
			int fim = TRECHO_DO_COMENTARIO - 1;
			if (Character.isHighSurrogate(trecho.charAt(fim - 1))) {
				fim--;
			}
			trecho = trecho.substring(0, fim).stripTrailing() + "…";
		}
		return "Novo comentário em “" + titulo + "”: " + trecho;
	}

	/** @param dataFim ISO ({@code 2026-08-20}) */
	static String prazoAtribuido(String numeroCnj, String descricao, String dataFim) {
		return "Prazo atribuído a você no processo " + numeroCnj + ": “" + descricao + "”, até "
				+ LocalDate.parse(dataFim).format(DATA) + ".";
	}

	/**
	 * @param tipo     da audiência ({@code CONCILIACAO}...)
	 * @param dataHora ISO em UTC ({@code 2026-08-20T13:00:00Z})
	 */
	static String audienciaAtribuida(String numeroCnj, String tipo, String dataHora) {
		return audiencia(tipo) + " atribuída a você no processo " + numeroCnj + ": " + noFuso(dataHora) + ".";
	}

	/** @param dataHora ISO em UTC, a nova */
	static String audienciaRedesignada(String numeroCnj, String tipo, String dataHora) {
		return audiencia(tipo) + " redesignada no processo " + numeroCnj + ": " + noFuso(dataHora) + ".";
	}

	private static String audiencia(String tipo) {
		String complemento = tipo == null ? "" : TIPOS_DE_AUDIENCIA.getOrDefault(tipo, "");
		return complemento.isEmpty() ? "Audiência" : "Audiência " + complemento;
	}

	private static String noFuso(String dataHora) {
		return Instant.parse(dataHora).atZone(FUSO).format(DATA_E_HORA);
	}

}
