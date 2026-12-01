package br.com.juridora.financeiro.adaptador.entrada.web;

import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Ordenação das listas de contas (HU23): por padrão, o vencimento mais próximo primeiro, depois a
 * registrada antes; {@code sort} aceita {@code vencimento}, {@code valor}, {@code descricao} e
 * {@code criadoEm} e substitui o padrão. O ID desempata, para a paginação não repetir nem pular.
 */
final class OrdenacaoDeContas {

	private static final Map<String, String> ORDENACOES = Map.of("vencimento", "vencimento", "valor", "valor",
			"descricao", "descricao", "criadoEm", "createdAt");

	private static final Sort PADRAO = Sort.by(Sort.Order.asc("vencimento"), Sort.Order.asc("createdAt"),
			Sort.Order.asc("id"));

	private OrdenacaoDeContas() {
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
