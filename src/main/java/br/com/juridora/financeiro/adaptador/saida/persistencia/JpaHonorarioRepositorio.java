package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Dinheiro;
import br.com.juridora.financeiro.dominio.modelo.FiltroHonorarios;
import br.com.juridora.financeiro.dominio.modelo.Honorario;
import br.com.juridora.financeiro.dominio.repositorio.HonorarioRepositorio;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link HonorarioRepositorio}. Os filtros da lista (HU22) usam os
 * índices {@code (tenant_id, cliente_id)} e {@code (tenant_id, processo_id)}.
 */
@Repository
class JpaHonorarioRepositorio implements HonorarioRepositorio {

	private final SpringHonorarioRepositorio spring;

	JpaHonorarioRepositorio(SpringHonorarioRepositorio spring) {
		this.spring = spring;
	}

	@Override
	public Honorario gravar(Honorario honorario) {
		// saveAndFlush: as colunas de controle (quem registrou e quando) já voltam preenchidas.
		return spring.saveAndFlush(honorario);
	}

	@Override
	public Optional<Honorario> buscar(UUID id) {
		return spring.findById(id);
	}

	@Override
	public Optional<Honorario> buscarParaAlterar(UUID id) {
		return spring.buscarComTravaDeEscrita(id);
	}

	@Override
	public Page<Honorario> listar(FiltroHonorarios filtro, Pageable pagina) {
		return spring.findAll(especificacao(filtro), pagina);
	}

	@Override
	public void excluir(Honorario honorario) {
		spring.delete(honorario);
		spring.flush();
	}

	@Override
	public Dinheiro somarDoContrato(UUID contratoId, UUID exceto) {
		return new Dinheiro(exceto == null ? spring.somarDoContrato(contratoId)
				: spring.somarDoContratoExceto(contratoId, exceto));
	}

	@Override
	public Map<UUID, Dinheiro> somarPorContrato(Collection<UUID> contratoIds) {
		Map<UUID, Dinheiro> somas = new HashMap<>();
		if (contratoIds.isEmpty()) {
			return somas;
		}
		for (Object[] linha : spring.somarPorContrato(contratoIds)) {
			somas.put((UUID) linha[0], new Dinheiro((BigDecimal) linha[1]));
		}
		return somas;
	}

	@Override
	public boolean existeDoContrato(UUID contratoId) {
		return spring.existsByContratoId(contratoId);
	}

	private static Specification<Honorario> especificacao(FiltroHonorarios filtro) {
		return (raiz, consulta, cb) -> {
			List<Predicate> condicoes = new ArrayList<>();
			if (filtro.clienteId() != null) {
				condicoes.add(cb.equal(raiz.get("clienteId"), filtro.clienteId()));
			}
			if (filtro.processoId() != null) {
				condicoes.add(cb.equal(raiz.get("processoId"), filtro.processoId()));
			}
			if (filtro.tipo() != null) {
				condicoes.add(cb.equal(raiz.get("tipo"), filtro.tipo()));
			}
			if (filtro.contratoId() != null) {
				condicoes.add(cb.equal(raiz.get("contratoId"), filtro.contratoId()));
			}
			return cb.and(condicoes.toArray(Predicate[]::new));
		};
	}

}
