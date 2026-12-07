package br.com.juridora.cliente.adaptador.saida.persistencia;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.cliente.dominio.Cliente;
import br.com.juridora.cliente.dominio.ClienteRepositorio;
import br.com.juridora.cliente.dominio.Documento;
import br.com.juridora.cliente.dominio.DocumentoJaCadastradoException;
import br.com.juridora.cliente.dominio.FiltroClientes;
import jakarta.persistence.criteria.Predicate;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link ClienteRepositorio}.
 * <p>
 * Grava com {@code flush} para que a violação de {@code uk_cliente_documento} apareça aqui e
 * vire {@link DocumentoJaCadastradoException}, sem consulta prévia e sem condição de corrida.
 * A chave inclui o {@code tenant_id}: o mesmo documento pode existir em outro escritório.
 * <p>
 * A contagem de ativos usa uma trava consultiva da transação ({@code pg_advisory_xact_lock})
 * com a chave do tenant, como a de usuários (classe 2 aqui, 1 lá): só serializa quem conta
 * clientes do mesmo escritório e é liberada sozinha no commit ou rollback.
 */
@Repository
class JpaClienteRepositorio implements ClienteRepositorio {

	static final String RESTRICAO_DOCUMENTO_UNICO = "uk_cliente_documento";

	/** Classe da trava (2 = limite de clientes) e chave derivada do tenant da transação. */
	private static final String TRAVAR_LIMITE_CLIENTES =
			"select pg_advisory_xact_lock(2, hashtext(current_setting('app.tenant_id')))";

	private final SpringClienteRepositorio spring;

	private final JdbcClient jdbc;

	JpaClienteRepositorio(SpringClienteRepositorio spring, JdbcClient jdbc) {
		this.spring = spring;
		this.jdbc = jdbc;
	}

	@Override
	public Cliente adicionar(Cliente cliente) {
		return gravar(cliente);
	}

	@Override
	public Cliente atualizar(Cliente cliente) {
		return gravar(cliente);
	}

	@Override
	public Optional<Cliente> buscar(UUID id) {
		return spring.findById(id);
	}

	@Override
	public Optional<Cliente> buscarComTravaDeEscrita(UUID id) {
		return spring.buscarComTravaDeEscrita(id);
	}

	@Override
	public Optional<Cliente> buscarComTravaDeLeitura(UUID id) {
		return spring.buscarComTravaDeLeitura(id);
	}

	@Override
	public List<Cliente> buscarTodos(Collection<UUID> ids) {
		return spring.findAllById(ids);
	}

	@Override
	public List<UUID> idsPorNome(String trecho, int limite) {
		return spring.idsPorNome(contendo(trecho.toLowerCase(Locale.ROOT)), Limit.of(limite));
	}

	@Override
	public Page<Cliente> listar(FiltroClientes filtro, Pageable pagina) {
		return spring.findAll(especificacao(filtro), pagina);
	}

	@Override
	public void excluir(Cliente cliente) {
		spring.delete(cliente);
		spring.flush();
	}

	@Override
	public long contarAtivos() {
		return spring.countByAtivoTrue();
	}

	@Override
	public long contarComTrava() {
		jdbc.sql(TRAVAR_LIMITE_CLIENTES).query().listOfRows();
		// Comando separado: em READ COMMITTED ele enxerga o que foi confirmado enquanto esperava a trava.
		return spring.count();
	}

	/** Situação e busca por trecho do nome (sem caixa) ou do documento (sem pontuação). */
	private static Specification<Cliente> especificacao(FiltroClientes filtro) {
		return (raiz, consulta, cb) -> {
			List<Predicate> condicoes = new ArrayList<>();
			switch (filtro.situacao()) {
				case ATIVO -> condicoes.add(cb.isTrue(raiz.get("ativo")));
				case DESATIVADO -> condicoes.add(cb.isFalse(raiz.get("ativo")));
				case TODOS -> {
				}
			}
			if (filtro.busca() != null) {
				Predicate nome = cb.like(cb.lower(raiz.get("nome")),
						contendo(filtro.busca().toLowerCase(Locale.ROOT)), '\\');
				String documento = Documento.semPontuacao(filtro.busca());
				condicoes.add(documento.isEmpty() ? nome
						: cb.or(nome, cb.like(raiz.get("documento"), contendo(documento), '\\')));
			}
			return cb.and(condicoes.toArray(Predicate[]::new));
		};
	}

	/** Padrão LIKE que contém o texto, tratando {@code %}, {@code _} e {@code \} como caracteres comuns. */
	private static String contendo(String texto) {
		return "%" + texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
	}

	private Cliente gravar(Cliente cliente) {
		try {
			return spring.saveAndFlush(cliente);
		}
		catch (DataIntegrityViolationException excecao) {
			if (violouDocumentoUnico(excecao)) {
				throw new DocumentoJaCadastradoException();
			}
			throw excecao;
		}
	}

	private static boolean violouDocumentoUnico(Throwable excecao) {
		for (Throwable causa = excecao; causa != null; causa = causa.getCause()) {
			if (causa instanceof ConstraintViolationException violacao && violacao.getConstraintName() != null
					&& violacao.getConstraintName().toLowerCase(Locale.ROOT).contains(RESTRICAO_DOCUMENTO_UNICO)) {
				return true;
			}
		}
		return false;
	}

}
