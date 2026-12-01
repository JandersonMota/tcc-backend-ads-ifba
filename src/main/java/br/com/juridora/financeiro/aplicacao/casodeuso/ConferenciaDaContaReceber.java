package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.Objects;
import java.util.UUID;

import br.com.juridora.cliente.ClienteApi;
import br.com.juridora.cliente.ClienteResumo;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import org.springframework.stereotype.Component;

/**
 * Confere os vínculos e o valor de uma conta a receber (HU23):
 * <ul>
 *   <li>cliente novo: existe no escritório e está ativo (quem já estava continua, mesmo desativado);</li>
 *   <li>com honorário: ele existe no escritório e é do cliente da conta;</li>
 *   <li>a soma das contas não canceladas do honorário, com esta, não passa do valor total dele.</li>
 * </ul>
 * O cliente novo fica travado para leitura ({@code FOR SHARE}) e o honorário para escrita
 * ({@code FOR UPDATE}) até o fim da transação: duas contas do mesmo honorário são conferidas uma
 * depois da outra, e o honorário não é editado nem excluído no meio.
 */
@Component
class ConferenciaDaContaReceber {

	private final ClienteApi clienteApi;

	private final HonorarioRepositorio honorarios;

	private final ContaReceberRepositorio contas;

	ConferenciaDaContaReceber(ClienteApi clienteApi, HonorarioRepositorio honorarios,
			ContaReceberRepositorio contas) {
		this.clienteApi = clienteApi;
		this.honorarios = honorarios;
		this.contas = contas;
	}

	/**
	 * @param clienteAtual cliente que a conta já tem ({@code null} se é nova)
	 * @param contaId      a conta editada, fora da soma ({@code null} se é nova)
	 * @param cliente      cliente informado ({@code null} é recusado pelo domínio)
	 * @param honorarioId  honorário informado ({@code null} para cobrança avulsa)
	 * @param valor        valor informado
	 * @throws ClienteNaoVinculavelException se o cliente novo não existir ou estiver desativado
	 * @throws HonorarioNaoVinculavelException se o honorário não existir no escritório
	 * @throws HonorarioDeOutroClienteException se o honorário não for do cliente
	 * @throws ContasExcedemHonorarioException se a soma das contas passar do valor do honorário
	 */
	void conferir(UUID clienteAtual, UUID contaId, UUID cliente, UUID honorarioId, Dinheiro valor) {
		if (cliente == null) {
			return;
		}
		if (!Objects.equals(clienteAtual, cliente)) {
			ClienteResumo resumo = clienteApi.travarParaVinculo(cliente)
					.orElseThrow(() -> ClienteNaoVinculavelException.inexistente(cliente));
			if (!resumo.ativo()) {
				throw ClienteNaoVinculavelException.desativado(cliente);
			}
		}
		if (honorarioId == null) {
			return;
		}
		Honorario honorario = honorarios.buscarParaAlterar(honorarioId)
				.orElseThrow(() -> new HonorarioNaoVinculavelException(honorarioId));
		if (!honorario.getClienteId().equals(cliente)) {
			throw new HonorarioDeOutroClienteException(honorarioId, cliente);
		}
		Dinheiro outras = contas.somarDoHonorario(honorarioId, contaId);
		if (outras.somar(valor).maiorQue(honorario.getValor())) {
			throw new ContasExcedemHonorarioException(honorario.getValor(), honorario.getValor().subtrair(outras));
		}
	}

}
