package br.com.juridora.financeiro.aplicacao.casodeuso;

import java.util.Objects;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Contrato;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.repositorio.ContratoRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import org.springframework.stereotype.Component;

/**
 * Confere o contrato de um honorário (HU31, decisões do autor em 03/12/2026):
 * <ul>
 *   <li>contrato novo no honorário: existe no escritório e está vigente;</li>
 *   <li>o honorário é do cliente do contrato e, se o contrato tiver processo, do processo dele;</li>
 *   <li>os honorários do contrato, com este, somam até o valor do contrato.</li>
 * </ul>
 * O honorário que já estava no contrato continua nele mesmo encerrado ou cancelado depois, mas
 * cliente, processo e soma continuam conferidos. O contrato fica travado ({@code FOR UPDATE}) até o
 * fim da transação: dois honorários ao mesmo tempo não estouram o valor, e a edição do contrato
 * espera.
 */
@Component
class ConferenciaDoContratoDoHonorario {

	private final ContratoRepositorio contratos;

	private final HonorarioRepositorio honorarios;

	ConferenciaDoContratoDoHonorario(ContratoRepositorio contratos, HonorarioRepositorio honorarios) {
		this.contratos = contratos;
		this.honorarios = honorarios;
	}

	/**
	 * @param honorarioId  o honorário editado, fora da soma ({@code null} se é novo)
	 * @param contratoAtual contrato que o honorário já tem ({@code null} se não tem)
	 * @param contrato     contrato informado ({@code null}: sem contrato, nada a conferir)
	 * @throws ContratoNaoVinculavelException se o contrato novo não existir ou não estiver vigente
	 * @throws HonorarioForaDoContratoException se o cliente ou o processo não forem os do contrato
	 * @throws HonorariosExcedemContratoException se a soma passar do valor do contrato
	 */
	void conferir(UUID honorarioId, UUID contratoAtual, UUID contrato, UUID cliente, UUID processo,
			Dinheiro valor) {
		if (contrato == null) {
			return;
		}
		Contrato encontrado = contratos.buscarParaAlterar(contrato)
				.orElseThrow(() -> ContratoNaoVinculavelException.inexistente(contrato));
		if (!Objects.equals(contratoAtual, contrato) && !encontrado.vigente()) {
			throw ContratoNaoVinculavelException.naoVigente(contrato);
		}
		if (!encontrado.getClienteId().equals(cliente)
				|| (encontrado.getProcessoId() != null && !encontrado.getProcessoId().equals(processo))) {
			throw new HonorarioForaDoContratoException();
		}
		Dinheiro outros = honorarios.somarDoContrato(contrato, honorarioId);
		if (outros.somar(valor).maiorQue(encontrado.getValor())) {
			throw new HonorariosExcedemContratoException(encontrado.getValor().subtrair(outros));
		}
	}

}
