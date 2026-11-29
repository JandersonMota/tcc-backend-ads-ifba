package br.com.juridora.processo.dominio.modelo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import br.com.juridora.compartilhado.excecao.ValidacaoException;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

/** HU15: clientes, advogados e partes dentro do agregado {@link Processo} (RN12). */
class EnvolvidosDoProcessoTest {

	private static final String CPF = "52998224725";
	private static final String CNPJ_ALFANUMERICO = "12ABC34501DE35";

	private final Processo processo = new Processo(NumeroCnj.de("0001234-91.2026.8.05.0001"), null, null, null,
			null, null, null, LocalDate.of(2026, 11, 29));

	// -------------------------------------------------------- clientes e advogados

	@Test
	void substituiOsClientesEDizSeMudou() {
		UUID ana = UUID.randomUUID();
		UUID bruno = UUID.randomUUID();

		assertThat(processo.definirClientes(Set.of(ana, bruno))).isTrue();
		assertThat(processo.definirClientes(Set.of(bruno, ana))).isFalse();
		assertThat(processo.definirClientes(Set.of(bruno))).isTrue();
		assertThat(processo.getClienteIds()).containsExactly(bruno);
		assertThat(processo.definirClientes(Set.of())).isTrue();
		assertThat(processo.getClienteIds()).isEmpty();
	}

	@Test
	void substituiOsAdvogados() {
		UUID advogada = UUID.randomUUID();

		assertThat(processo.definirAdvogados(Set.of(advogada))).isTrue();
		assertThat(processo.getAdvogadoIds()).containsExactly(advogada);
		assertThat(processo.getClienteIds()).isEmpty();
	}

	@Test
	void listaNulaComItemVazioOuAcimaDoMaximoERecusada() {
		Set<UUID> comNulo = new HashSet<>();
		comNulo.add(null);
		Set<UUID> demais = IntStream.rangeClosed(0, Processo.MAXIMO_ENVOLVIDOS).mapToObj(i -> UUID.randomUUID())
				.collect(Collectors.toSet());

		assertThatThrownBy(() -> processo.definirClientes(null)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.definirClientes(comNulo)).isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.definirAdvogados(demais)).isInstanceOf(ValidacaoException.class)
				.hasMessage("O processo pode ter até 50 advogados.");
	}

	// ---------------------------------------------------------------------- partes

	@Test
	void adicionaParteComDocumentoValidadoESemPontuacao() {
		Parte parte = processo.adicionarParte(" Ana Souza ", TipoPessoa.PF, "529.982.247-25", Polo.ATIVO);

		assertThat(parte.getNome()).isEqualTo("Ana Souza");
		assertThat(parte.getDocumento()).isEqualTo(CPF);
		assertThat(processo.adicionarParte("Empresa", TipoPessoa.PJ, "12.ABC.345/01DE-35", Polo.PASSIVO)
				.getDocumento()).isEqualTo(CNPJ_ALFANUMERICO);
		assertThat(processo.adicionarParte("Sem documento", TipoPessoa.PF, " ", Polo.TERCEIRO).getDocumento())
				.isNull();
	}

	@Test
	void dadosInvalidosDaParteSaoRecusados() {
		assertThatThrownBy(() -> processo.adicionarParte(" ", TipoPessoa.PF, null, Polo.ATIVO))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.adicionarParte("Ana", null, null, Polo.ATIVO))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.adicionarParte("Ana", TipoPessoa.PF, null, null))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.adicionarParte("Ana", TipoPessoa.PF, "529.982.247-24", Polo.ATIVO))
				.isInstanceOf(ValidacaoException.class).hasMessage("CPF da parte inválido.");
		// CNPJ informado como PF não passa.
		assertThatThrownBy(() -> processo.adicionarParte("Empresa", TipoPessoa.PF, CNPJ_ALFANUMERICO, Polo.ATIVO))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.adicionarParte("x".repeat(201), TipoPessoa.PF, null, Polo.ATIVO))
				.isInstanceOf(ValidacaoException.class);
		assertThat(processo.getPartes()).isEmpty();
	}

	@Test
	void documentoNaoSeRepeteNoMesmoProcesso() {
		processo.adicionarParte("Ana", TipoPessoa.PF, CPF, Polo.ATIVO);

		assertThatThrownBy(() -> processo.adicionarParte("Ana de novo", TipoPessoa.PF, "529.982.247-25", Polo.PASSIVO))
				.isInstanceOf(DocumentoDaParteRepetidoException.class);
		// Sem documento, nomes iguais são permitidos.
		processo.adicionarParte("Herdeiro", TipoPessoa.PF, null, Polo.TERCEIRO);
		processo.adicionarParte("Herdeiro", TipoPessoa.PF, null, Polo.TERCEIRO);
		assertThat(processo.getPartes()).hasSize(3);
	}

	@Test
	void partesSaemPorPoloENome() {
		processo.adicionarParte("Zeca", TipoPessoa.PF, null, Polo.PASSIVO);
		processo.adicionarParte("terceira", TipoPessoa.PF, null, Polo.TERCEIRO);
		processo.adicionarParte("bruno", TipoPessoa.PF, null, Polo.ATIVO);
		processo.adicionarParte("Ana", TipoPessoa.PF, null, Polo.ATIVO);

		assertThat(processo.getPartes()).extracting(Parte::getNome)
				.containsExactly("Ana", "bruno", "Zeca", "terceira");
	}

	@Test
	void alteraARemoveAParte() {
		Parte ana = comId(processo.adicionarParte("Ana", TipoPessoa.PF, CPF, Polo.ATIVO));
		Parte bruno = comId(processo.adicionarParte("Bruno", TipoPessoa.PF, null, Polo.PASSIVO));

		assertThat(processo.alterarParte(ana.getId(), "Ana", TipoPessoa.PF, "529.982.247-25", Polo.ATIVO)).isFalse();
		assertThat(processo.alterarParte(ana.getId(), "Ana Souza", TipoPessoa.PF, CPF, Polo.TERCEIRO)).isTrue();
		assertThat(ana.getPolo()).isEqualTo(Polo.TERCEIRO);
		// O documento da Ana não pode passar para o Bruno.
		assertThatThrownBy(() -> processo.alterarParte(bruno.getId(), "Bruno", TipoPessoa.PF, CPF, Polo.PASSIVO))
				.isInstanceOf(DocumentoDaParteRepetidoException.class);
		assertThat(bruno.getDocumento()).isNull();

		assertThat(processo.removerParte(bruno.getId())).isSameAs(bruno);
		assertThat(processo.getPartes()).containsExactly(ana);
		assertThatThrownBy(() -> processo.removerParte(bruno.getId())).isInstanceOf(ParteNaoEncontradaException.class);
		assertThatThrownBy(() -> processo.alterarParte(UUID.randomUUID(), "X", TipoPessoa.PF, null, Polo.ATIVO))
				.isInstanceOf(ParteNaoEncontradaException.class);
	}

	@Test
	void alteracaoInvalidaNaoMexeNaParte() {
		Parte ana = comId(processo.adicionarParte("Ana", TipoPessoa.PF, CPF, Polo.ATIVO));

		assertThatThrownBy(() -> processo.alterarParte(ana.getId(), "Ana", TipoPessoa.PJ, CPF, Polo.ATIVO))
				.isInstanceOf(ValidacaoException.class);
		assertThatThrownBy(() -> processo.alterarParte(ana.getId(), "Outra", TipoPessoa.PF, CPF, null))
				.isInstanceOf(ValidacaoException.class);
		assertThat(ana.getNome()).isEqualTo("Ana");
		assertThat(ana.getTipoPessoa()).isEqualTo(TipoPessoa.PF);
		assertThat(ana.getPolo()).isEqualTo(Polo.ATIVO);
	}

	@Test
	void processoTemNoMaximoCinquentaPartes() {
		IntStream.range(0, Processo.MAXIMO_ENVOLVIDOS)
				.forEach(i -> processo.adicionarParte("Parte " + i, TipoPessoa.PF, null, Polo.ATIVO));

		assertThatThrownBy(() -> processo.adicionarParte("Mais uma", TipoPessoa.PF, null, Polo.ATIVO))
				.isInstanceOf(ValidacaoException.class).hasMessage("O processo pode ter até 50 partes.");
	}

	private static Parte comId(Parte parte) {
		ReflectionTestUtils.setField(parte, "id", UUID.randomUUID());
		return parte;
	}

}
