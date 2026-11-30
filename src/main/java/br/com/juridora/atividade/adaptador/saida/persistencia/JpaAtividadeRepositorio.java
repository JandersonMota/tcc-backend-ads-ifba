package br.com.juridora.atividade.adaptador.saida.persistencia;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.atividade.dominio.modelo.Atividade;
import br.com.juridora.atividade.dominio.modelo.FiltroAtividades;
import br.com.juridora.atividade.dominio.repositorio.AtividadeRepositorio;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/** Implementação JPA da porta {@link AtividadeRepositorio}. */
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
	public Page<Atividade> listar(FiltroAtividades filtro, Pageable pagina) {
		return spring.findAll(especificacao(filtro), pagina);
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
			return cb.and(condicoes.toArray(Predicate[]::new));
		};
	}

}
