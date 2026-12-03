package br.com.juridora.financeiro.aplicacao.consulta;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.Contrato;
import br.com.juridora.financeiro.dominio.modelo.ContratoNaoEncontradoException;
import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FiltroContratos;
import br.com.juridora.financeiro.dominio.repositorio.ContratoRepositorio;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Lista e detalha os contratos do escritório (HU31), com a soma dos honorários de cada um e o
 * "vencido" calculado pelo dia de hoje no fuso do escritório. Contrato de outro escritório responde
 * 404 (RN02).
 */
@Service
public class ConsultarContratosCasoDeUso {

	private final ContratoRepositorio contratos;

	private final HonorarioRepositorio honorarios;

	private final Clock relogio;

	ConsultarContratosCasoDeUso(ContratoRepositorio contratos, HonorarioRepositorio honorarios, Clock relogio) {
		this.contratos = contratos;
		this.honorarios = honorarios;
		this.relogio = relogio;
	}

	@Transactional(readOnly = true)
	public Page<DadosDoContrato> listar(FiltroContratos filtro, Pageable pagina) {
		LocalDate hoje = Conta.hoje(relogio);
		Page<Contrato> encontrados = contratos.listar(filtro, hoje, pagina);
		// Uma consulta só para as somas da página.
		Map<UUID, Dinheiro> somas = honorarios.somarPorContrato(encontrados.map(Contrato::getId).getContent());
		return encontrados.map(contrato -> DadosDoContrato.de(contrato,
				somas.getOrDefault(contrato.getId(), Dinheiro.ZERO), hoje));
	}

	/** @throws ContratoNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosDoContrato buscar(UUID id) {
		Contrato contrato = contratos.buscar(id).orElseThrow(ContratoNaoEncontradoException::new);
		return DadosDoContrato.de(contrato, honorarios.somarDoContrato(id, null), Conta.hoje(relogio));
	}

}
