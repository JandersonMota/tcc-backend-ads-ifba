package br.com.juridora.financeiro.aplicacao.casodeuso;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Categoria;
import br.com.juridora.financeiro.dominio.modelo.CentroCusto;
import br.com.juridora.financeiro.dominio.modelo.Classificacao;
import br.com.juridora.financeiro.dominio.modelo.TipoCategoria;
import br.com.juridora.financeiro.dominio.repositorio.ClassificacaoRepositorio;
import org.junit.jupiter.api.Test;

/** HU31: conferência da categoria e do centro de custo, sem banco (a integração fica no {@code ClassificacoesIT}). */
class ConferenciaDaClassificacaoTest {

	private static final UUID HONORARIOS = UUID.randomUUID();
	private static final UUID ALUGUEL = UUID.randomUUID();
	private static final UUID TRABALHISTA = UUID.randomUUID();

	private final ClassificacaoRepositorio classificacoes = mock(ClassificacaoRepositorio.class);

	private final ConferenciaDaClassificacao conferencia = new ConferenciaDaClassificacao(classificacoes);

	@Test
	void aceitaCategoriaDoTipoECentroExistente() {
		when(classificacoes.buscarCategoriaParaVincular(HONORARIOS))
				.thenReturn(Optional.of(new Categoria("Honorários", TipoCategoria.RECEITA)));
		when(classificacoes.buscarCentroCustoParaVincular(TRABALHISTA))
				.thenReturn(Optional.of(new CentroCusto("Trabalhista")));

		assertThatCode(() -> conferencia.conferir(Classificacao.NENHUMA, new Classificacao(HONORARIOS, TRABALHISTA),
				TipoCategoria.RECEITA)).doesNotThrowAnyException();
		assertThatCode(() -> conferencia.conferir(Classificacao.NENHUMA, null, TipoCategoria.RECEITA))
				.doesNotThrowAnyException();
	}

	@Test
	void recusaCategoriaDoOutroTipoOuInexistenteECentroInexistente() {
		when(classificacoes.buscarCategoriaParaVincular(ALUGUEL))
				.thenReturn(Optional.of(new Categoria("Aluguel", TipoCategoria.DESPESA)));
		when(classificacoes.buscarCategoriaParaVincular(HONORARIOS)).thenReturn(Optional.empty());
		when(classificacoes.buscarCentroCustoParaVincular(TRABALHISTA)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> conferencia.conferir(Classificacao.NENHUMA, new Classificacao(ALUGUEL, null),
				TipoCategoria.RECEITA)).isInstanceOf(CategoriaNaoVinculavelException.class)
				.hasMessageContaining("não é de receita");
		assertThatThrownBy(() -> conferencia.conferir(Classificacao.NENHUMA, new Classificacao(HONORARIOS, null),
				TipoCategoria.RECEITA)).isInstanceOf(CategoriaNaoVinculavelException.class);
		assertThatThrownBy(() -> conferencia.conferir(Classificacao.NENHUMA, new Classificacao(null, TRABALHISTA),
				TipoCategoria.DESPESA)).isInstanceOf(CentroCustoNaoVinculavelException.class);
	}

	@Test
	void naoConfereDeNovoOQueORegistroJaTinha() {
		Classificacao atual = new Classificacao(HONORARIOS, TRABALHISTA);

		assertThatCode(() -> conferencia.conferir(atual, atual, TipoCategoria.RECEITA)).doesNotThrowAnyException();
		verify(classificacoes, never()).buscarCategoriaParaVincular(HONORARIOS);
		verify(classificacoes, never()).buscarCentroCustoParaVincular(TRABALHISTA);
	}

}
