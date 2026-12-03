package br.com.juridora.atividade.aplicacao.consulta;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.AtividadeApi;
import br.com.juridora.atividade.AtividadeResumo;
import br.com.juridora.atividade.EquipeResumo;
import br.com.juridora.atividade.IndicadoresDeAtividades;
import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.ContagemDePendentes;
import br.com.juridora.atividade.dominio.modelo.FiltroAtividades;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import br.com.juridora.atividade.dominio.repositorio.EquipeRepositorio;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Implementa a {@link AtividadeApi} (HU26) sobre a porta de persistência das atividades. */
@Service
class AtividadeFachada implements AtividadeApi {

	private final AtividadeRepositorio atividades;

	private final EquipeRepositorio equipes;

	AtividadeFachada(AtividadeRepositorio atividades, EquipeRepositorio equipes) {
		this.atividades = atividades;
		this.equipes = equipes;
	}

	@Override
	@Transactional(readOnly = true)
	public IndicadoresDeAtividades indicadores(UUID usuarioId, LocalDate hoje, LocalDate prazoAte) {
		ContagemDePendentes contagem = atividades.contarPendentes(usuarioId, hoje, prazoAte);
		return new IndicadoresDeAtividades(contagem.pendentes(), contagem.doResponsavel(), contagem.prazosVencidos(),
				contagem.prazosProximos());
	}

	@Override
	@Transactional(readOnly = true)
	public List<AtividadeResumo> pendentesDoResponsavel(UUID usuarioId, int limite) {
		// Sem ordenação: o repositório aplica a ordem de "minhas atividades" (HU21).
		return atividades.listar(new FiltroAtividades(null, null, usuarioId, null, null), PageRequest.of(0, limite))
				.map(AtividadeFachada::resumo)
				.getContent();
	}

	@Override
	@Transactional(readOnly = true)
	public boolean existe(UUID atividadeId) {
		return atividadeId != null && atividades.buscar(atividadeId).isPresent();
	}

	@Override
	@Transactional
	public boolean travarParaVinculo(UUID atividadeId) {
		return atividadeId != null && atividades.buscarParaVincular(atividadeId).isPresent();
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<EquipeResumo> equipe(UUID equipeId) {
		return equipeId == null ? Optional.empty()
				: equipes.buscar(equipeId).map(e -> new EquipeResumo(e.getId(), e.getNome(), e.getMembroIds()));
	}

	private static AtividadeResumo resumo(Atividade atividade) {
		return new AtividadeResumo(atividade.getId(), atividade.getTitulo(), atividade.getStatus().name(),
				atividade.getPrioridade().name(), atividade.getPrazo());
	}

}
