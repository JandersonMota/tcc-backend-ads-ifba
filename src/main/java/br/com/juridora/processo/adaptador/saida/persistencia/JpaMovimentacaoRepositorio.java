package br.com.juridora.processo.adaptador.saida.persistencia;

import java.util.Optional;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Movimentacao;
import br.com.juridora.processo.dominio.repositorio.MovimentacaoRepositorio;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link MovimentacaoRepositorio}. A linha do tempo tem ordem fixa
 * (data, depois o registro, depois o ID para desempate estável entre páginas), servida pelo
 * índice {@code idx_movimentacao_linha_do_tempo}.
 */
@Repository
class JpaMovimentacaoRepositorio implements MovimentacaoRepositorio {

	private static final Sort LINHA_DO_TEMPO = Sort.by(Sort.Direction.DESC, "data", "createdAt", "id");

	private final SpringMovimentacaoRepositorio spring;

	JpaMovimentacaoRepositorio(SpringMovimentacaoRepositorio spring) {
		this.spring = spring;
	}

	@Override
	public Movimentacao gravar(Movimentacao movimentacao) {
		// saveAndFlush: as colunas de controle (quem registrou e quando) já voltam preenchidas.
		return spring.saveAndFlush(movimentacao);
	}

	@Override
	public Optional<Movimentacao> buscar(UUID processoId, UUID id) {
		return spring.findByProcessoIdAndId(processoId, id);
	}

	@Override
	public Page<Movimentacao> listar(UUID processoId, Pageable pagina) {
		return spring.findByProcessoId(processoId,
				PageRequest.of(pagina.getPageNumber(), pagina.getPageSize(), LINHA_DO_TEMPO));
	}

	@Override
	public void excluir(Movimentacao movimentacao) {
		spring.delete(movimentacao);
		spring.flush();
	}

}
