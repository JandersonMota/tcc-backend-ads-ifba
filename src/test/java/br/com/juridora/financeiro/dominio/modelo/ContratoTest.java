package br.com.juridora.financeiro.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;

/** HU31: regras do agregado {@link Contrato}. */
class ContratoTest {

	private static final UUID CLIENTE = UUID.randomUUID();
	private static final LocalDate INICIO = LocalDate.of(2026, 1, 1);
	private static final LocalDate FIM = LocalDate.of(2026, 12, 31);

	@Test
	void nasceVigenteComObjetoSemEspacosEProcessoOpcional() {
		Contrato contrato = new Contrato(CLIENTE, null, "  Ação trabalhista ", Dinheiro.de("12000"), INICIO, FIM);

		assertThat(contrato.getStatus()).isEqualTo(StatusContrato.VIGENTE);
		assertThat(contrato.getObjeto()).isEqualTo("Ação trabalhista");
		assertThat(contrato.getValor()).isEqualTo(Dinheiro.de("12000.00"));
		assertThat(contrato.getProcessoId()).isNull();
		assertThat(contrato.vigente()).isTrue();
	}

	@Test
	void recusaDadosInvalidos() {
		Dinheiro valor = Dinheiro.de("100");
		assertThatThrownBy(() -> new Contrato(null, null, "O", valor, INICIO, null))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Contrato(CLIENTE, null, " ", valor, INICIO, null))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Contrato(CLIENTE, null, "x".repeat(501), valor, INICIO, null))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Contrato(CLIENTE, null, "O", Dinheiro.ZERO, INICIO, null))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Contrato(CLIENTE, null, "O", valor, null, null))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Contrato(CLIENTE, null, "O", valor, INICIO, INICIO.minusDays(1)))
				.isInstanceOf(ValidacaoException.class).hasMessageContaining("antes do início");
		assertThat(new Contrato(CLIENTE, null, "O", valor, INICIO, INICIO).getFim()).isEqualTo(INICIO);
	}

	@Test
	void alterarDizSeMudouESoNoVigente() {
		Contrato contrato = new Contrato(CLIENTE, null, "Objeto", Dinheiro.de("100"), INICIO, null);

		assertThat(contrato.alterar(CLIENTE, null, " Objeto ", Dinheiro.de("100.00"), INICIO, null)).isFalse();
		assertThat(contrato.alterar(CLIENTE, null, "Objeto", Dinheiro.de("150"), INICIO, FIM)).isTrue();
		assertThat(contrato.getFim()).isEqualTo(FIM);

		contrato.encerrar();
		assertThatThrownBy(() -> contrato.alterar(CLIENTE, null, "Outro", Dinheiro.de("150"), INICIO, FIM))
				.isInstanceOf(ContratoNaoEditavelException.class);
		assertThat(contrato.getObjeto()).isEqualTo("Objeto");
	}

	@Test
	void encerrarECancelarSoDoVigenteEReabrirVoltaAVigente() {
		Contrato contrato = new Contrato(CLIENTE, null, "Objeto", Dinheiro.de("100"), INICIO, null);

		assertThat(contrato.reabrir()).as("já vigente").isFalse();
		assertThat(contrato.encerrar()).isTrue();
		assertThat(contrato.encerrar()).as("já encerrado").isFalse();
		assertThatThrownBy(contrato::cancelar).isInstanceOf(TransicaoDeContratoInvalidaException.class);
		assertThat(contrato.getStatus()).isEqualTo(StatusContrato.ENCERRADO);

		assertThat(contrato.reabrir()).isTrue();
		assertThat(contrato.cancelar()).isTrue();
		assertThat(contrato.cancelar()).as("já cancelado").isFalse();
		assertThatThrownBy(contrato::encerrar).isInstanceOf(TransicaoDeContratoInvalidaException.class);
		assertThat(contrato.reabrir()).isTrue();
		assertThat(contrato.getStatus()).isEqualTo(StatusContrato.VIGENTE);
	}

	@Test
	void vencidoEVigenteComOFimAntesDeHoje() {
		Contrato contrato = new Contrato(CLIENTE, null, "Objeto", Dinheiro.de("100"), INICIO, FIM);

		assertThat(contrato.vencido(FIM)).as("no último dia ainda vale").isFalse();
		assertThat(contrato.vencido(FIM.plusDays(1))).isTrue();
		contrato.encerrar();
		assertThat(contrato.vencido(FIM.plusDays(1))).as("encerrado não vence").isFalse();
		assertThat(new Contrato(CLIENTE, null, "O", Dinheiro.de("1"), INICIO, null).vencido(FIM.plusYears(9)))
				.as("sem fim não vence").isFalse();
	}

}
