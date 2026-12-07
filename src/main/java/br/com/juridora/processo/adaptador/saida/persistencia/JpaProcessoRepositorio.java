package br.com.juridora.processo.adaptador.saida.persistencia;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import br.com.juridora.processo.dominio.modelo.Audiencia;
import br.com.juridora.processo.dominio.modelo.ContagemDePrazos;
import br.com.juridora.processo.dominio.modelo.FiltroProcessos;
import br.com.juridora.processo.dominio.modelo.NumeroCnj;
import br.com.juridora.processo.dominio.modelo.NumeroCnjJaCadastradoException;
import br.com.juridora.processo.dominio.modelo.Processo;
import br.com.juridora.processo.dominio.modelo.StatusProcesso;
import br.com.juridora.processo.dominio.repositorio.ProcessoRepositorio;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Implementação JPA da porta {@link ProcessoRepositorio}.
 * <p>
 * Grava com {@code flush} para que a violação de {@code uk_processo_numero_cnj} apareça aqui e
 * vire {@link NumeroCnjJaCadastradoException}, sem consulta prévia e sem condição de corrida.
 * A chave inclui o {@code tenant_id}: o mesmo número pode existir em outro escritório (RN11).
 * <p>
 * A contagem usa uma trava consultiva da transação ({@code pg_advisory_xact_lock}) com a chave do
 * tenant, como as de usuários (classe 1) e clientes (classe 2): classe 3 aqui. Só serializa quem
 * conta processos do mesmo escritório e é liberada sozinha no commit ou rollback.
 */
@Repository
class JpaProcessoRepositorio implements ProcessoRepositorio {

	static final String RESTRICAO_NUMERO_UNICO = "uk_processo_numero_cnj";

	/** Classe da trava (3 = limite de processos) e chave derivada do tenant da transação. */
	private static final String TRAVAR_LIMITE_PROCESSOS =
			"select pg_advisory_xact_lock(3, hashtext(current_setting('app.tenant_id')))";

	private final SpringProcessoRepositorio spring;

	private final JdbcClient jdbc;

	private final EntityManager entityManager;

	JpaProcessoRepositorio(SpringProcessoRepositorio spring, JdbcClient jdbc, EntityManager entityManager) {
		this.spring = spring;
		this.jdbc = jdbc;
		this.entityManager = entityManager;
	}

	@Override
	public Processo adicionar(Processo processo) {
		return gravar(processo);
	}

	@Override
	public Processo atualizar(Processo processo) {
		return gravar(processo);
	}

	@Override
	public Optional<Processo> buscar(UUID id) {
		return spring.findById(id);
	}

	@Override
	public Optional<Processo> buscarParaAlterar(UUID id) {
		return spring.buscarComTravaDeEscrita(id);
	}

	@Override
	public Optional<Processo> buscarParaVincular(UUID id) {
		return spring.buscarComTravaDeLeitura(id);
	}

	@Override
	public Page<Processo> listar(FiltroProcessos filtro, Pageable pagina) {
		return spring.findAll(especificacao(filtro), pagina);
	}

	@Override
	public void excluir(Processo processo) {
		spring.delete(processo);
		spring.flush();
	}

	@Override
	public long contarComTrava() {
		jdbc.sql(TRAVAR_LIMITE_PROCESSOS).query().listOfRows();
		// Comando separado: em READ COMMITTED ele enxerga o que foi confirmado enquanto esperava a trava.
		return spring.count();
	}

	@Override
	public Map<StatusProcesso, Long> contarPorStatus() {
		Map<StatusProcesso, Long> contagem = new EnumMap<>(StatusProcesso.class);
		for (Object[] linha : spring.contarPorStatus()) {
			contagem.put((StatusProcesso) linha[0], ((Number) linha[1]).longValue());
		}
		return contagem;
	}

	@Override
	public ContagemDePrazos contarPrazosPendentes(LocalDate hoje, LocalDate ate) {
		Object[] linha = spring.contarPrazosPendentes(hoje, ate).getFirst();
		return new ContagemDePrazos(numero(linha[0]), numero(linha[1]));
	}

	@Override
	public long contarAudienciasAgendadas(Instant de, Instant ate) {
		return spring.contarAudienciasAgendadas(de, ate);
	}

	@Override
	public List<Audiencia> audienciasAgendadas(Instant de, Instant ate, int limite) {
		return spring.audienciasAgendadas(de, ate, Limit.of(limite));
	}

	private static long numero(Object valor) {
		return valor == null ? 0 : ((Number) valor).longValue();
	}

	/**
	 * Cliente vinculado (subconsulta em {@code processo_cliente}, sem repetir processos), status e
	 * busca por trecho do número (sem pontuação), da classe, do assunto (sem caixa) ou pelos clientes
	 * que o módulo cliente achou pelo nome.
	 */
	private static Specification<Processo> especificacao(FiltroProcessos filtro) {
		return (raiz, consulta, cb) -> {
			List<Predicate> condicoes = new ArrayList<>();
			if (filtro.clienteId() != null) {
				condicoes.add(cb.isMember(filtro.clienteId(), raiz.<java.util.Collection<UUID>>get("clienteIds")));
			}
			if (filtro.status() != null) {
				condicoes.add(cb.equal(raiz.get("status"), filtro.status()));
			}
			if (filtro.busca() != null) {
				String texto = contendo(filtro.busca().toLowerCase(Locale.ROOT));
				List<Predicate> alternativas = new ArrayList<>();
				alternativas.add(cb.like(cb.lower(raiz.get("classe")), texto, '\\'));
				alternativas.add(cb.like(cb.lower(raiz.get("assunto")), texto, '\\'));
				String digitos = NumeroCnj.semPontuacao(filtro.busca());
				if (!digitos.isEmpty() && digitos.chars().allMatch(Character::isDigit)) {
					alternativas.add(cb.like(raiz.get("numeroCnj"), contendo(digitos), '\\'));
				}
				if (!filtro.clientesDaBusca().isEmpty()) {
					// Subconsulta em processo_cliente: um processo com dois clientes do nome não se repete.
					Subquery<UUID> comOCliente = consulta.subquery(UUID.class);
					Root<Processo> vinculado = comOCliente.from(Processo.class);
					comOCliente.select(vinculado.get("id"))
							.where(vinculado.join("clienteIds").in(filtro.clientesDaBusca()));
					alternativas.add(raiz.get("id").in(comOCliente));
				}
				condicoes.add(cb.or(alternativas.toArray(Predicate[]::new)));
			}
			return cb.and(condicoes.toArray(Predicate[]::new));
		};
	}

	/** Padrão LIKE que contém o texto, tratando {@code %}, {@code _} e {@code \} como caracteres comuns. */
	private static String contendo(String texto) {
		return "%" + texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
	}

	private Processo gravar(Processo processo) {
		try {
			// Processo já carregado nesta transação: só o flush, para as partes novas ganharem o ID
			// na própria instância (um merge criaria cópias delas).
			Processo gravado = entityManager.contains(processo) ? processo : spring.save(processo);
			spring.flush();
			return gravado;
		}
		catch (DataIntegrityViolationException excecao) {
			if (violouNumeroUnico(excecao)) {
				throw new NumeroCnjJaCadastradoException();
			}
			throw excecao;
		}
	}

	private static boolean violouNumeroUnico(Throwable excecao) {
		for (Throwable causa = excecao; causa != null; causa = causa.getCause()) {
			if (causa instanceof ConstraintViolationException violacao && violacao.getConstraintName() != null
					&& violacao.getConstraintName().toLowerCase(Locale.ROOT).contains(RESTRICAO_NUMERO_UNICO)) {
				return true;
			}
		}
		return false;
	}

}
