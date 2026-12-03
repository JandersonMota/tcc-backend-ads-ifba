package br.com.juridora.atividade.adaptador.saida.persistencia;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.ContagemDePendentes;
import br.com.juridora.atividade.dominio.modelo.Equipe;
import br.com.juridora.atividade.dominio.modelo.FiltroAtividades;
import br.com.juridora.atividade.dominio.modelo.Prioridade;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link AtividadeRepositorio}. Os filtros da lista (HU18, HU21) usam
 * os índices {@code (tenant_id, cliente_id)}, {@code (tenant_id, processo_id)} e
 * {@code (tenant_id, responsavel_id, status)}.
 */
@Repository
class JpaAtividadeRepositorio implements AtividadeRepositorio {

	private final SpringAtividadeRepositorio spring;

	private final Clock relogio;

	JpaAtividadeRepositorio(SpringAtividadeRepositorio spring, Clock relogio) {
		this.spring = spring;
		this.relogio = relogio;
	}

	@Override
	public Atividade gravar(Atividade atividade) {
		// saveAndFlush: as colunas de controle (quem criou e quando) já voltam preenchidas.
		return spring.saveAndFlush(atividade);
	}

	@Override
	public Optional<Atividade> buscar(UUID id) {
		return spring.findById(id);
	}

	@Override
	public Optional<Atividade> buscarParaAlterar(UUID id) {
		return spring.buscarComTravaDeEscrita(id);
	}

	@Override
	public Optional<Atividade> buscarParaVincular(UUID id) {
		return spring.buscarComTravaDeLeitura(id);
	}

	@Override
	public boolean possuiNaFilaDaEquipe(UUID equipeId) {
		return spring.existsByEquipeIdAndResponsavelIdIsNull(equipeId);
	}

	@Override
	public int desvincularEquipe(UUID equipeId) {
		return spring.desvincularEquipe(equipeId, relogio.instant());
	}

	@Override
	public Page<Atividade> listar(FiltroAtividades filtro, Pageable pagina) {
		Specification<Atividade> especificacao = especificacao(filtro);
		if (pagina.getSort().isUnsorted()) {
			especificacao = especificacao.and(ordemPadrao());
		}
		return spring.findAll(especificacao, pagina);
	}

	@Override
	public ContagemDePendentes contarPendentes(UUID responsavelId, LocalDate hoje, LocalDate prazoAte) {
		Object[] linha = spring.contarPendentes(FiltroAtividades.PENDENTES, responsavelId, hoje, prazoAte).getFirst();
		return new ContagemDePendentes(numero(linha[0]), numero(linha[1]), numero(linha[2]), numero(linha[3]));
	}

	private static long numero(Object valor) {
		return valor == null ? 0 : ((Number) valor).longValue();
	}

	@Override
	public void excluir(Atividade atividade) {
		spring.delete(atividade);
		spring.flush();
	}

	@Override
	public int desvincularCliente(UUID clienteId) {
		return spring.desvincularCliente(clienteId, relogio.instant());
	}

	@Override
	public int desvincularProcesso(UUID processoId) {
		return spring.desvincularProcesso(processoId, relogio.instant());
	}

	private static Specification<Atividade> especificacao(FiltroAtividades filtro) {
		return (raiz, consulta, cb) -> {
			List<Predicate> condicoes = new ArrayList<>();
			if (filtro.clienteId() != null) {
				condicoes.add(cb.equal(raiz.get("clienteId"), filtro.clienteId()));
			}
			if (filtro.processoId() != null) {
				condicoes.add(cb.equal(raiz.get("processoId"), filtro.processoId()));
			}
			if (filtro.responsavelId() != null) {
				condicoes.add(cb.equal(raiz.get("responsavelId"), filtro.responsavelId()));
			}
			if (filtro.semResponsavel()) {
				condicoes.add(cb.isNull(raiz.get("responsavelId")));
			}
			if (filtro.equipeId() != null) {
				condicoes.add(cb.equal(raiz.get("equipeId"), filtro.equipeId()));
			}
			if (filtro.membroId() != null) {
				// Equipes de que o usuário é membro (HU28), pela tabela de membros do mesmo módulo.
				Subquery<UUID> equipes = consulta.subquery(UUID.class);
				Root<Equipe> equipe = equipes.from(Equipe.class);
				Join<Equipe, UUID> membro = equipe.join("membroIds");
				equipes.select(equipe.get("id")).where(cb.equal(membro, filtro.membroId()));
				condicoes.add(raiz.get("equipeId").in(equipes));
			}
			condicoes.add(raiz.get("status").in(filtro.status()));
			if (!filtro.prioridades().isEmpty()) {
				condicoes.add(raiz.get("prioridade").in(filtro.prioridades()));
			}
			return cb.and(condicoes.toArray(Predicate[]::new));
		};
	}

	/**
	 * Ordem padrão (HU21, decisão do autor em 30/11/2026): o que vence antes aparece antes. Prazo
	 * mais próximo primeiro, sem prazo no fim; no mesmo prazo, ALTA, MEDIA e BAIXA; depois a mais
	 * recente e o ID (desempate estável entre páginas). A contagem da página descarta essa ordem.
	 */
	private static Specification<Atividade> ordemPadrao() {
		return (raiz, consulta, cb) -> {
			Expression<Integer> semPrazo = cb.<Integer>selectCase().when(cb.isNull(raiz.get("prazo")), 1).otherwise(0);
			Expression<Integer> prioridade = cb.<Integer>selectCase()
					.when(cb.equal(raiz.get("prioridade"), Prioridade.ALTA), 0)
					.when(cb.equal(raiz.get("prioridade"), Prioridade.MEDIA), 1)
					.otherwise(2);
			consulta.orderBy(cb.asc(semPrazo), cb.asc(raiz.get("prazo")), cb.asc(prioridade),
					cb.desc(raiz.get("createdAt")), cb.asc(raiz.get("id")));
			return null;
		};
	}

}
