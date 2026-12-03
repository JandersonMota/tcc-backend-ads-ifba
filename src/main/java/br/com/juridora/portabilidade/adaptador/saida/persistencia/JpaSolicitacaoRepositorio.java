package br.com.juridora.portabilidade.adaptador.saida.persistencia;

import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.portabilidade.dominio.PortabilidadeEmAndamentoException;
import br.com.juridora.portabilidade.dominio.SolicitacaoDePortabilidade;
import br.com.juridora.portabilidade.dominio.SolicitacaoRepositorio;
import br.com.juridora.portabilidade.dominio.StatusSolicitacao;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link SolicitacaoRepositorio}. A nova é gravada com {@code flush}:
 * duas ao mesmo tempo no mesmo escritório esbarram em {@code ux_solicitacao_portabilidade_em_andamento}
 * (V28), e a segunda vira {@link PortabilidadeEmAndamentoException}. A manutenção roda sem tenant,
 * fora de transação, pela função {@code encerrar_solicitacoes_portabilidade} ({@code SECURITY
 * DEFINER}), como a limpeza das notificações (HU34).
 */
@Repository
class JpaSolicitacaoRepositorio implements SolicitacaoRepositorio {

	static final String RESTRICAO_EM_ANDAMENTO = "ux_solicitacao_portabilidade_em_andamento";

	private static final String ENCERRAR = "select chave from encerrar_solicitacoes_portabilidade()";

	private final SpringSolicitacaoRepositorio spring;

	private final JdbcClient jdbc;

	JpaSolicitacaoRepositorio(SpringSolicitacaoRepositorio spring, JdbcClient jdbc) {
		this.spring = spring;
		this.jdbc = jdbc;
	}

	@Override
	public SolicitacaoDePortabilidade adicionar(SolicitacaoDePortabilidade solicitacao) {
		try {
			return spring.saveAndFlush(solicitacao);
		}
		catch (DataIntegrityViolationException excecao) {
			if (violouEmAndamento(excecao)) {
				throw new PortabilidadeEmAndamentoException();
			}
			throw excecao;
		}
	}

	@Override
	public boolean existeEmAndamento() {
		return spring.existsByStatusIn(EnumSet.of(StatusSolicitacao.PENDENTE, StatusSolicitacao.EM_ANDAMENTO));
	}

	@Override
	public Optional<SolicitacaoDePortabilidade> buscar(UUID id) {
		return spring.findById(id);
	}

	@Override
	public Optional<SolicitacaoDePortabilidade> buscarParaAlterar(UUID id) {
		return spring.buscarParaAlterar(id);
	}

	@Override
	public Page<SolicitacaoDePortabilidade> listar(Pageable pagina) {
		// A ordem é sempre a da mais recente: o sort pedido é ignorado.
		return spring.listar(PageRequest.of(pagina.getPageNumber(), pagina.getPageSize()));
	}

	@Override
	public List<String> encerrarVencidasEParadas() {
		return jdbc.sql(ENCERRAR).query(String.class).list();
	}

	private static boolean violouEmAndamento(Throwable excecao) {
		for (Throwable causa = excecao; causa != null; causa = causa.getCause()) {
			if (causa instanceof ConstraintViolationException violacao && violacao.getConstraintName() != null
					&& violacao.getConstraintName().toLowerCase(Locale.ROOT).contains(RESTRICAO_EM_ANDAMENTO)) {
				return true;
			}
		}
		return false;
	}

}
