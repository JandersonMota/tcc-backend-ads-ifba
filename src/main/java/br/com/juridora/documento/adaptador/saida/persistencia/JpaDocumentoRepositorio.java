package br.com.juridora.documento.adaptador.saida.persistencia;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.documento.dominio.Documento;
import br.com.juridora.documento.dominio.DocumentoRepositorio;
import br.com.juridora.documento.dominio.TipoVinculo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link DocumentoRepositorio}.
 * <p>
 * A soma do espaço usado com trava usa uma trava consultiva da transação
 * ({@code pg_advisory_xact_lock}) com a chave do tenant, como os limites de usuários (classe 1),
 * clientes (2) e processos (3): classe 4 aqui. Só serializa quem anexa no mesmo escritório e é
 * liberada sozinha no commit ou rollback.
 */
@Repository
class JpaDocumentoRepositorio implements DocumentoRepositorio {

	/** Classe da trava (4 = espaço dos documentos) e chave derivada do tenant da transação. */
	private static final String TRAVAR_ESPACO =
			"select pg_advisory_xact_lock(4, hashtext(current_setting('app.tenant_id')))";

	private final SpringDocumentoRepositorio spring;

	private final JdbcClient jdbc;

	JpaDocumentoRepositorio(SpringDocumentoRepositorio spring, JdbcClient jdbc) {
		this.spring = spring;
		this.jdbc = jdbc;
	}

	@Override
	public Documento adicionar(Documento documento) {
		return spring.saveAndFlush(documento);
	}

	@Override
	public Optional<Documento> buscar(TipoVinculo vinculo, UUID vinculoId, UUID id) {
		return spring.findByIdAndVinculoAndVinculoId(id, vinculo, vinculoId);
	}

	@Override
	public Page<Documento> listar(TipoVinculo vinculo, UUID vinculoId, Pageable pagina) {
		// A ordem é sempre a do mais recente: o sort pedido é ignorado.
		return spring.listar(vinculo, vinculoId, PageRequest.of(pagina.getPageNumber(), pagina.getPageSize()));
	}

	@Override
	public List<Documento> todosDoDono(TipoVinculo vinculo, UUID vinculoId) {
		return spring.findByVinculoAndVinculoId(vinculo, vinculoId);
	}

	@Override
	public void excluir(Documento documento) {
		spring.delete(documento);
		spring.flush();
	}

	@Override
	public long espacoUsadoComTrava() {
		jdbc.sql(TRAVAR_ESPACO).query().listOfRows();
		// Comando separado: em READ COMMITTED ele enxerga o que foi confirmado enquanto esperava a trava.
		return spring.somarTamanhos();
	}

	@Override
	public long espacoUsado() {
		return spring.somarTamanhos();
	}

}
