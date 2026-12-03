package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ParcelamentoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.modelo.TipoParcelamento;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ParcelamentoRepositorio;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Detalha um parcelamento com as parcelas, da primeira à última (HU31), com o status de cada uma
 * como o usuário vê. Parcelamento de outro escritório ou do outro tipo de conta responde 404 (RN02).
 */
@Service
public class ConsultarParcelamentosCasoDeUso {

	private final ParcelamentoRepositorio parcelamentos;

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final Clock relogio;

	ConsultarParcelamentosCasoDeUso(ParcelamentoRepositorio parcelamentos, ContaReceberRepositorio contasReceber,
			ContaPagarRepositorio contasPagar, Clock relogio) {
		this.parcelamentos = parcelamentos;
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.relogio = relogio;
	}

	/** @throws ParcelamentoNaoEncontradoException se não existir, for de outro escritório ou de contas a pagar */
	@Transactional(readOnly = true)
	public DadosDoParcelamento<DadosDaContaReceber> buscarReceber(UUID id) {
		LocalDate hoje = Conta.hoje(relogio);
		return parcelamentos.buscar(id, TipoParcelamento.RECEBER)
				.map(parcelamento -> DadosDoParcelamento.de(parcelamento, contasReceber.doParcelamento(id).stream()
						.map(conta -> DadosDaContaReceber.de(conta, hoje)).toList()))
				.orElseThrow(ParcelamentoNaoEncontradoException::new);
	}

	/** @throws ParcelamentoNaoEncontradoException se não existir, for de outro escritório ou de contas a receber */
	@Transactional(readOnly = true)
	public DadosDoParcelamento<DadosDaContaPagar> buscarPagar(UUID id) {
		LocalDate hoje = Conta.hoje(relogio);
		return parcelamentos.buscar(id, TipoParcelamento.PAGAR)
				.map(parcelamento -> DadosDoParcelamento.de(parcelamento, contasPagar.doParcelamento(id).stream()
						.map(conta -> DadosDaContaPagar.de(conta, hoje)).toList()))
				.orElseThrow(ParcelamentoNaoEncontradoException::new);
	}

}
