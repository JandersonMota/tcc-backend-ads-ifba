package br.com.juridora.processo.aplicacao.comando;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Dados do processo no cadastro e na edição (HU14). A edição substitui os dados inteiros:
 * campo opcional não enviado fica vazio. O tribunal não entra: sai do número CNJ.
 *
 * @param numeroCnj com ou sem pontuação
 */
public record SalvarProcessoComando(String numeroCnj, String comarca, String vara, String classe, String assunto,
		BigDecimal valorCausa, LocalDate dataDistribuicao) {
}
