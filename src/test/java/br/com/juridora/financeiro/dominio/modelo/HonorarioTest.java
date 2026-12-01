package br.com.juridora.financeiro.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;

/** HU22: regras do agregado {@link Honorario}. */
class HonorarioTest {

	private static final UUID CLIENTE = UUID.randomUUID();
	private static final UUID PROCESSO = UUID.randomUUID();

	@Test
	void nasceComClienteValorTotalEDescricaoSemEspacos() {
		Honorario honorario = new Honorario(CLIENTE, PROCESSO, TipoHonorario.PARCELADO, Dinheiro.de("4500"),
				"  Ação trabalhista: 3 parcelas ");

		assertThat(honorario.getClienteId()).isEqualTo(CLIENTE);
		assertThat(honorario.getProcessoId()).isEqualTo(PROCESSO);
		assertThat(honorario.getTipo()).isEqualTo(TipoHonorario.PARCELADO);
		assertThat(honorario.getValor()).isEqualTo(Dinheiro.de("4500.00"));
		assertThat(honorario.getDescricao()).isEqualTo("Ação trabalhista: 3 parcelas");
	}

	@Test
	void recusaDadosInvalidos() {
		Dinheiro valor = Dinheiro.de("100");
		assertThatThrownBy(() -> new Honorario(null, PROCESSO, TipoHonorario.FIXO, valor, "D"))
				.isInstanceOf(ValidacaoException.class).hasMessage("O cliente do honorário é obrigatório.");
		assertThatThrownBy(() -> new Honorario(CLIENTE, null, TipoHonorario.FIXO, valor, "D"))
				.isInstanceOf(ValidacaoException.class).hasMessage("O processo do honorário é obrigatório.");
		assertThatThrownBy(() -> new Honorario(CLIENTE, PROCESSO, null, valor, "D"))
				.isInstanceOf(ValidacaoException.class)
				.hasMessage("O tipo do honorário é obrigatório (FIXO, PARCELADO ou POR_ETAPA).");
		assertThatThrownBy(() -> new Honorario(CLIENTE, PROCESSO, TipoHonorario.FIXO, Dinheiro.ZERO, "D"))
				.isInstanceOf(ValidacaoException.class).hasMessage("O valor do honorário deve ser maior que zero.");
		assertThatThrownBy(() -> new Honorario(CLIENTE, PROCESSO, TipoHonorario.FIXO, Dinheiro.de("-5"), "D"))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Honorario(CLIENTE, PROCESSO, TipoHonorario.FIXO, valor, "  "))
				.isInstanceOf(ValidacaoException.class).hasMessage("A descrição do honorário é obrigatória.");
		assertThatThrownBy(() -> new Honorario(CLIENTE, PROCESSO, TipoHonorario.FIXO, valor, "x".repeat(501)))
				.isInstanceOf(ValidacaoException.class)
				.hasMessage("A descrição do honorário deve ter até 500 caracteres.");
	}

	@Test
	void alterarDizSeMudouEValorIgualComOutraEscalaNaoMuda() {
		Honorario honorario = new Honorario(CLIENTE, PROCESSO, TipoHonorario.FIXO, Dinheiro.de("1500"), "Inicial");

		assertThat(honorario.alterar(CLIENTE, PROCESSO, TipoHonorario.FIXO, Dinheiro.de("1500.0"), " Inicial "))
				.isFalse();
		UUID outroProcesso = UUID.randomUUID();
		assertThat(honorario.alterar(CLIENTE, outroProcesso, TipoHonorario.POR_ETAPA, Dinheiro.de("2000"), "Por etapa"))
				.isTrue();
		assertThat(honorario.getProcessoId()).isEqualTo(outroProcesso);
		assertThat(honorario.getTipo()).isEqualTo(TipoHonorario.POR_ETAPA);
	}

	@Test
	void alteracaoInvalidaNaoMudaNada() {
		Honorario honorario = new Honorario(CLIENTE, PROCESSO, TipoHonorario.FIXO, Dinheiro.de("1500"), "Inicial");

		assertThatThrownBy(() -> honorario.alterar(UUID.randomUUID(), UUID.randomUUID(), TipoHonorario.FIXO, Dinheiro.ZERO, "N"))
				.isInstanceOf(ValidacaoException.class);
		assertThat(honorario.getClienteId()).isEqualTo(CLIENTE);
		assertThat(honorario.getProcessoId()).isEqualTo(PROCESSO);
		assertThat(honorario.getDescricao()).isEqualTo("Inicial");
	}

}
