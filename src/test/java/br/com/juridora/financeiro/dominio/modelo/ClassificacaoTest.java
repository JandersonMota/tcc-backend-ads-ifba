package br.com.juridora.financeiro.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** HU31: categorias, centros de custo e a classificação das contas e dos lançamentos. */
class ClassificacaoTest {

	private static final LocalDate HOJE = LocalDate.of(2026, 12, 1);

	private static final Classificacao HONORARIOS_TRABALHISTA = new Classificacao(UUID.randomUUID(),
			UUID.randomUUID());

	@Test
	void categoriaNasceComNomeLimpoETipoQueNaoMuda() {
		Categoria categoria = new Categoria("  Honorários ", TipoCategoria.RECEITA);

		assertThat(categoria.getNome()).isEqualTo("Honorários");
		assertThat(categoria.ehDo(TipoCategoria.RECEITA)).isTrue();
		assertThat(categoria.ehDo(TipoCategoria.DESPESA)).isFalse();
		assertThat(categoria.renomear(" Honorários ")).isFalse();
		assertThat(categoria.renomear("Honorários contratuais")).isTrue();
		assertThat(categoria.getNome()).isEqualTo("Honorários contratuais");
	}

	@Test
	void recusaNomeOuTipoInvalido() {
		assertThatThrownBy(() -> new Categoria(" ", TipoCategoria.RECEITA)).isInstanceOf(ValidacaoException.class)
				.hasMessage("O nome da categoria é obrigatório.");
		assertThatThrownBy(() -> new Categoria("x".repeat(101), TipoCategoria.DESPESA))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new Categoria("Aluguel", null)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> new CentroCusto(null)).isInstanceOf(ValidacaoException.class)
				.hasMessage("O nome do centro de custo é obrigatório.");

		CentroCusto centro = new CentroCusto("Trabalhista");
		assertThatThrownBy(() -> centro.renomear("")).isInstanceOf(ValidacaoException.class);
		assertThat(centro.getNome()).isEqualTo("Trabalhista");
		assertThat(centro.renomear("Cível")).isTrue();
	}

	@Test
	void contaEClassificadaEmQualquerStatus() {
		ContaReceber conta = new ContaReceber(UUID.randomUUID(), null, "Parcela", Dinheiro.de("100"), HOJE);
		assertThat(conta.getClassificacao()).isEqualTo(Classificacao.NENHUMA);

		assertThat(conta.classificar(HONORARIOS_TRABALHISTA)).isTrue();
		assertThat(conta.classificar(HONORARIOS_TRABALHISTA)).isFalse();
		conta.registrarPagamento(HOJE, Dinheiro.de("100"), FormaPagamento.PIX, HOJE);
		assertThat(conta.getStatus()).isEqualTo(StatusConta.PAGA);

		// Paga não é editada (RN21), mas classificar não muda valores.
		assertThat(conta.classificar(null)).isTrue();
		assertThat(conta.getClassificacao()).isEqualTo(Classificacao.NENHUMA);
	}

	@Test
	void lancamentoGeradoHerdaAClassificacaoDaContaEAvulsoEClassificado() {
		ContaPagar conta = new ContaPagar("Imobiliária", "Aluguel", Dinheiro.de("100"), HOJE);
		conta.classificar(HONORARIOS_TRABALHISTA);
		Pagamento pagamento = conta.registrarPagamento(HOJE, Dinheiro.de("40"), FormaPagamento.PIX, HOJE);
		ReflectionTestUtils.setField(pagamento, "id", UUID.randomUUID());

		assertThat(Despesa.doPagamento(conta, pagamento).getClassificacao()).isEqualTo(HONORARIOS_TRABALHISTA);

		Receita avulsa = Receita.avulsa("Venda", Dinheiro.de("10"), HOJE, HOJE);
		assertThat(avulsa.getClassificacao()).isEqualTo(Classificacao.NENHUMA);
		assertThat(avulsa.classificar(new Classificacao(null, HONORARIOS_TRABALHISTA.centroCustoId()))).isTrue();
		assertThat(avulsa.getClassificacao().categoriaId()).isNull();
	}

}
