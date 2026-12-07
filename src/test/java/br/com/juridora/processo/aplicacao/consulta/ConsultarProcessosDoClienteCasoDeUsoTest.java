package br.com.juridora.processo.aplicacao.consulta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.processo.dominio.modelo.FiltroProcessos;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

/**
 * HU14 e HU17: lista de processos (geral e de um cliente), sem banco, com a busca pelo nome do
 * cliente resolvida no módulo cliente (a integração fica no {@code ProcessoIT} e no {@code ProcessosDoClienteIT}).
 */
class ConsultarProcessosDoClienteCasoDeUsoTest {

	private final ProcessoRepositorio processos = mock(ProcessoRepositorio.class);
	private final ClienteApi clienteApi = mock(ClienteApi.class);
	private final ConsultarProcessosCasoDeUso geral =
			new ConsultarProcessosCasoDeUso(processos, clienteApi, new MontagemDosProcessos(clienteApi));
	private final ConsultarProcessosDoClienteCasoDeUso consultar =
			new ConsultarProcessosDoClienteCasoDeUso(geral, clienteApi);

	@Test
	void filtraPeloClienteMantendoOsDemaisFiltros() {
		UUID cliente = UUID.randomUUID();
		UUID xavier = UUID.randomUUID();
		when(clienteApi.resumos(List.of(cliente)))
				.thenReturn(List.of(new ClienteResumo(cliente, "PF", "Ana", "52998224725", false)));
		when(clienteApi.idsPorNome("0001")).thenReturn(List.of(xavier));
		when(processos.listar(any(), any())).thenReturn(Page.empty());

		consultar.listar(cliente, new FiltroProcessos(" 0001 ", StatusProcesso.SUSPENSO), PageRequest.of(0, 20));

		verify(processos).listar(new FiltroProcessos("0001", StatusProcesso.SUSPENSO, cliente, Set.of(xavier)),
				PageRequest.of(0, 20));
	}

	@Test
	void semBuscaNaoProcuraClientesPeloNome() {
		when(processos.listar(any(), any())).thenReturn(Page.empty());

		geral.listar(new FiltroProcessos(null, null), PageRequest.of(0, 20));

		verify(clienteApi, never()).idsPorNome(any());
		verify(processos).listar(new FiltroProcessos(null, null), PageRequest.of(0, 20));
	}

	@Test
	void clienteInexistenteOuDeOutroEscritorioNaoConsultaProcessos() {
		UUID cliente = UUID.randomUUID();
		when(clienteApi.resumos(List.of(cliente))).thenReturn(List.of());

		assertThatThrownBy(() -> consultar.listar(cliente, new FiltroProcessos(null, null), PageRequest.of(0, 20)))
				.isInstanceOf(ClienteNaoEncontradoException.class)
				.satisfies(erro -> assertThat(erro.getMessage()).isEqualTo("Cliente não encontrado."));
		verifyNoInteractions(processos);
	}

}
