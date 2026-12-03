package br.com.juridora.financeiro.adaptador.saida.persistencia;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import br.com.juridora.financeiro.dominio.modelo.Conta;
import br.com.juridora.financeiro.dominio.modelo.FiltroContas;
import br.com.juridora.financeiro.dominio.modelo.StatusConta;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

/**
 * Condições comuns das listas de contas: status como o usuário vê e período de vencimento (HU23),
 * categoria, centro de custo e parcelamento (HU31).
 */
final class CondicoesDeConta {

	private CondicoesDeConta() {
	}

	static List<Predicate> comuns(Root<? extends Conta> raiz, CriteriaBuilder cb, FiltroContas filtro,
			LocalDate hoje) {
		List<Predicate> condicoes = new ArrayList<>();
		if (!filtro.status().isEmpty()) {
			condicoes.add(cb.or(filtro.status().stream()
					.map(status -> doStatus(raiz, cb, status, hoje))
					.toArray(Predicate[]::new)));
		}
		if (filtro.vencimentoDe() != null) {
			condicoes.add(cb.greaterThanOrEqualTo(raiz.get("vencimento"), filtro.vencimentoDe()));
		}
		if (filtro.vencimentoAte() != null) {
			condicoes.add(cb.lessThanOrEqualTo(raiz.get("vencimento"), filtro.vencimentoAte()));
		}
		if (filtro.categoriaId() != null) {
			condicoes.add(cb.equal(raiz.get("categoriaId"), filtro.categoriaId()));
		}
		if (filtro.centroCustoId() != null) {
			condicoes.add(cb.equal(raiz.get("centroCustoId"), filtro.centroCustoId()));
		}
		if (filtro.parcelamentoId() != null) {
			condicoes.add(cb.equal(raiz.get("parcelamentoId"), filtro.parcelamentoId()));
		}
		return condicoes;
	}

	/** {@code ABERTA} e {@code ATRASADA} dividem as contas abertas pelo vencimento (RN18). */
	private static Predicate doStatus(Root<? extends Conta> raiz, CriteriaBuilder cb, StatusConta status,
			LocalDate hoje) {
		return switch (status) {
			case ABERTA -> cb.and(cb.equal(raiz.get("status"), StatusConta.ABERTA),
					cb.greaterThanOrEqualTo(raiz.get("vencimento"), hoje));
			case ATRASADA -> cb.and(cb.equal(raiz.get("status"), StatusConta.ABERTA),
					cb.lessThan(raiz.get("vencimento"), hoje));
			case PAGA, CANCELADA -> cb.equal(raiz.get("status"), status);
		};
	}

}
