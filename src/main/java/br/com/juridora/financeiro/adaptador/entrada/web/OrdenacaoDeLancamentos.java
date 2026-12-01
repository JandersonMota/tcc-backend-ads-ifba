package br.com.juridora.financeiro.adaptador.entrada.web;

import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Ordenação das listas de receitas e despesas (HU25): por padrão, a data mais recente primeiro,
 * depois a registrada por último; {@code sort} aceita {@code data}, {@code valor}, {@code descricao}
 * e {@code criadoEm} e substitui o padrão. O ID desempata, para a paginação não repetir nem pular.
 */
final class OrdenacaoDeLancamentos {

	private static final Map<String, String> ORDENACOES = Map.of("data", "data", "valor", "valor",
			"descricao", "descricao", "criadoEm", "createdAt");

	private static final Sort PADRAO = Sort.by(Sort.Order.desc("data"), Sort.Order.desc("createdAt"),
			Sort.Order.asc("id"));

	private OrdenacaoDeLancamentos() {
	}

	static Pageable permitida(Pageable pagina) {
		Sort ordenacao = Sort.by(pagina.getSort().stream()
				.filter(ordem -> ORDENACOES.containsKey(ordem.getProperty()))
				.map(ordem -> ordem.withProperty(ORDENACOES.get(ordem.getProperty())))
				.toList());
		Sort efetiva = ordenacao.isUnsorted() ? PADRAO : ordenacao.and(Sort.by("id"));
		return PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), efetiva);
	}

}
