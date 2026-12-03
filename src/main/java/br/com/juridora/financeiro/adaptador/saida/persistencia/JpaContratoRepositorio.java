package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.financeiro.dominio.modelo.Contrato;
import br.com.juridora.financeiro.dominio.modelo.FiltroContratos;
import br.com.juridora.financeiro.dominio.modelo.StatusContrato;
import br.com.juridora.financeiro.dominio.repositorio.ContratoRepositorio;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Repository;

/** Implementação JPA da porta {@link ContratoRepositorio} (HU31). */
@Repository
class JpaContratoRepositorio implements ContratoRepositorio {

	private final SpringContratoRepositorio spring;

	JpaContratoRepositorio(SpringContratoRepositorio spring) {
		this.spring = spring;
	}

	@Override
	public Contrato gravar(Contrato contrato) {
		// saveAndFlush: as colunas de controle (quem registrou e quando) já voltam preenchidas.
		return spring.saveAndFlush(contrato);
	}

	@Override
	public Optional<Contrato> buscar(UUID id) {
		return spring.findById(id);
	}

	@Override
	public Optional<Contrato> buscarParaAlterar(UUID id) {
		return spring.buscarComTravaDeEscrita(id);
	}

	@Override
	public Optional<Contrato> buscarParaVincular(UUID id) {
		return spring.buscarComTravaDeLeitura(id);
	}

	@Override
	public Page<Contrato> listar(FiltroContratos filtro, LocalDate hoje, Pageable pagina) {
		return spring.findAll(especificacao(filtro, hoje), pagina);
	}

	@Override
	public void excluir(Contrato contrato) {
		spring.delete(contrato);
		spring.flush();
	}

	private static Specification<Contrato> especificacao(FiltroContratos filtro, LocalDate hoje) {
		return (raiz, consulta, cb) -> {
			List<Predicate> condicoes = new ArrayList<>();
			if (filtro.clienteId() != null) {
				condicoes.add(cb.equal(raiz.get("clienteId"), filtro.clienteId()));
			}
			if (filtro.processoId() != null) {
				condicoes.add(cb.equal(raiz.get("processoId"), filtro.processoId()));
			}
			if (!filtro.status().isEmpty()) {
				condicoes.add(raiz.get("status").in(filtro.status()));
			}
			if (filtro.vencido() != null) {
				Predicate vencido = cb.and(cb.equal(raiz.get("status"), StatusContrato.VIGENTE),
						cb.isNotNull(raiz.get("fim")), cb.lessThan(raiz.get("fim"), hoje));
				condicoes.add(filtro.vencido() ? vencido : cb.not(vencido));
			}
			return cb.and(condicoes.toArray(Predicate[]::new));
		};
	}

}
