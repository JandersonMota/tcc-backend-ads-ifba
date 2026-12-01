package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.Clock;
import java.time.LocalDate;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.ContaNaoEncontradaException;
import br.com.juridora.financeiro.dominio.modelo.FiltroContas;
import br.com.juridora.financeiro.dominio.repositorio.ContaPagarRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.ContaReceberRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista e detalha as contas a receber e a pagar do escritório (HU23), com o status como o usuário vê
 * (atrasada calculada pelo dia de hoje no fuso do escritório). Conta de outro escritório responde
 * 404 (RN02).
 */
@Service
public class ConsultarContasCasoDeUso {

	private final ContaReceberRepositorio contasReceber;

	private final ContaPagarRepositorio contasPagar;

	private final Clock relogio;

	ConsultarContasCasoDeUso(ContaReceberRepositorio contasReceber, ContaPagarRepositorio contasPagar,
			Clock relogio) {
		this.contasReceber = contasReceber;
		this.contasPagar = contasPagar;
		this.relogio = relogio;
	}

	@Transactional(readOnly = true)
	public Page<DadosDaContaReceber> listarReceber(FiltroContas filtro, Pageable pagina) {
		LocalDate hoje = Conta.hoje(relogio);
		return contasReceber.listar(filtro, hoje, pagina).map(conta -> DadosDaContaReceber.de(conta, hoje));
	}

	/** @throws ContaNaoEncontradaException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosDaContaReceber buscarReceber(UUID id) {
		LocalDate hoje = Conta.hoje(relogio);
		return contasReceber.buscar(id).map(conta -> DadosDaContaReceber.de(conta, hoje))
				.orElseThrow(ContaNaoEncontradaException::new);
	}

	@Transactional(readOnly = true)
	public Page<DadosDaContaPagar> listarPagar(FiltroContas filtro, Pageable pagina) {
		LocalDate hoje = Conta.hoje(relogio);
		return contasPagar.listar(filtro, hoje, pagina).map(conta -> DadosDaContaPagar.de(conta, hoje));
	}

	/** @throws ContaNaoEncontradaException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosDaContaPagar buscarPagar(UUID id) {
		LocalDate hoje = Conta.hoje(relogio);
		return contasPagar.buscar(id).map(conta -> DadosDaContaPagar.de(conta, hoje))
				.orElseThrow(ContaNaoEncontradaException::new);
	}

}
