package br.com.juridora.processo.aplicacao.consulta;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.processo.dominio.modelo.FiltroProcessos;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;

/** HU17: processos de um cliente, sem banco (a integração fica no {@code ProcessosDoClienteIT}). */
class ConsultarProcessosDoClienteCasoDeUsoTest {

	private final ProcessoRepositorio processos = mock(ProcessoRepositorio.class);
	private final ClienteApi clienteApi = mock(ClienteApi.class);
	private final ConsultarProcessosDoClienteCasoDeUso consultar =
			new ConsultarProcessosDoClienteCasoDeUso(processos, clienteApi);

	@Test
	void filtraPeloClienteMantendoOsDemaisFiltros() {
		UUID cliente = UUID.randomUUID();
		when(clienteApi.resumos(List.of(cliente)))
				.thenReturn(List.of(new ClienteResumo(cliente, "PF", "Ana", "52998224725", false)));
		when(processos.listar(any(), any())).thenReturn(Page.empty());

		consultar.listar(cliente, new FiltroProcessos(" 0001 ", StatusProcesso.SUSPENSO), PageRequest.of(0, 20));

		verify(processos).listar(new FiltroProcessos("0001", StatusProcesso.SUSPENSO, cliente), PageRequest.of(0, 20));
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
