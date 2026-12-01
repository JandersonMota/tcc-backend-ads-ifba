package br.com.juridora.financeiro.aplicacao.consulta;

import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.FiltroHonorarios;
import br.com.juridora.financeiro.dominio.modelo.HonorarioNaoEncontradoException;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lista e detalha os honorários do escritório (HU22); honorário de outro escritório responde 404 (RN02). */
@Service
public class ConsultarHonorariosCasoDeUso {

	private final HonorarioRepositorio honorarios;

	ConsultarHonorariosCasoDeUso(HonorarioRepositorio honorarios) {
		this.honorarios = honorarios;
	}

	@Transactional(readOnly = true)
	public Page<DadosDoHonorario> listar(FiltroHonorarios filtro, Pageable pagina) {
		return honorarios.listar(filtro, pagina).map(DadosDoHonorario::de);
	}

	/** @throws HonorarioNaoEncontradoException se não existir ou for de outro escritório */
	@Transactional(readOnly = true)
	public DadosDoHonorario buscar(UUID id) {
		return honorarios.buscar(id).map(DadosDoHonorario::de).orElseThrow(HonorarioNaoEncontradoException::new);
	}

}
