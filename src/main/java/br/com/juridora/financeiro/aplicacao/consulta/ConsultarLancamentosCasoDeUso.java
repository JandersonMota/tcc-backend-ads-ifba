package br.com.juridora.financeiro.aplicacao.consulta;

import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.FiltroLancamentos;
import br.com.juridora.financeiro.dominio.modelo.LancamentoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.repositorio.LancamentoRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista e detalha as receitas e despesas do escritório (HU25), avulsas e geradas por pagamento
 * (RN19). Lançamento de outro escritório responde 404 (RN02).
 */
@Service
public class ConsultarLancamentosCasoDeUso {

	private final LancamentoRepositorio lancamentos;

	ConsultarLancamentosCasoDeUso(LancamentoRepositorio lancamentos) {
		this.lancamentos = lancamentos;
	}

	@Transactional(readOnly = true)
	public Page<DadosDoLancamento> listarReceitas(FiltroLancamentos filtro, Pageable pagina) {
		return lancamentos.listarReceitas(filtro, pagina).map(DadosDoLancamento::de);
	}

	/** @throws LancamentoNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosDoLancamento buscarReceita(UUID id) {
		return lancamentos.buscarReceita(id).map(DadosDoLancamento::de)
				.orElseThrow(LancamentoNaoEncontradoException::receita);
	}

	@Transactional(readOnly = true)
	public Page<DadosDoLancamento> listarDespesas(FiltroLancamentos filtro, Pageable pagina) {
		return lancamentos.listarDespesas(filtro, pagina).map(DadosDoLancamento::de);
	}

	/** @throws LancamentoNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosDoLancamento buscarDespesa(UUID id) {
		return lancamentos.buscarDespesa(id).map(DadosDoLancamento::de)
				.orElseThrow(LancamentoNaoEncontradoException::despesa);
	}

}
