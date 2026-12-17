package br.com.juridora.banco;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.sql.SQLException;
import java.util.UUID;
import java.util.function.Supplier;

import br.com.juridora.TestcontainersConfiguration;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * V31 – a integridade entre escritórios fica no banco, não só na aplicação:
 * <ul>
 *   <li>a chave estrangeira inclui o {@code tenant_id}: a verificação de chave estrangeira ignora o
 *       RLS, então só a chave composta impede uma linha de apontar para a de outro escritório;</li>
 *   <li>a tabela {@code escritorio} tem RLS: cada escritório só enxerga e altera a própria linha, e o
 *       {@code app_user} não a exclui.</li>
 * </ul>
 * Tudo roda como {@code app_user}.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class IntegridadePorTenantIT {

	/** {@code foreign_key_violation}. */
	private static final String CHAVE_ESTRANGEIRA = "23503";

	/** {@code insufficient_privilege}. */
	private static final String SEM_PERMISSAO = "42501";

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	TransactionTemplate transacao;

	@Autowired
	TenantContext tenantContext;

	UUID escritorioA;

	UUID escritorioB;

	@BeforeEach
	void criarEscritorios() {
		escritorioA = criarEscritorio("Escritório A");
		escritorioB = criarEscritorio("Escritório B");
	}

	@Test
	void linhaNaoApontaParaOPaiDeOutroEscritorio() {
		UUID processoDeA = UUID.randomUUID();
		noTenant(escritorioA, () -> jdbc.update("""
				INSERT INTO processo (id, tenant_id, numero_cnj, tribunal, created_at, updated_at)
				VALUES (?, ?, '00000000000000000001', 'TJBA', now(), now())""", processoDeA, escritorioA));

		String sqlState = sqlStateAoExecutar(escritorioB, () -> jdbc.update("""
				INSERT INTO movimentacao (id, tenant_id, processo_id, data, descricao, origem, created_at, updated_at)
				VALUES (?, ?, ?, current_date, 'Andamento forjado', 'MANUAL', now(), now())""",
				UUID.randomUUID(), escritorioB, processoDeA));

		assertThat(sqlState).isEqualTo(CHAVE_ESTRANGEIRA);
	}

	@Test
	void escritorioSoEnxergaEAlteraAPropriaLinha() {
		Long visiveis = noTenant(escritorioA, () -> jdbc.queryForObject(
				"SELECT count(*) FROM escritorio WHERE id IN (?, ?)", Long.class, escritorioA, escritorioB));
		Integer alterados = noTenant(escritorioA,
				() -> jdbc.update("UPDATE escritorio SET nome = 'Adulterado' WHERE id = ?", escritorioB));

		assertThat(visiveis).isEqualTo(1);
		assertThat(alterados).isZero();
	}

	@Test
	void appUserNaoExcluiEscritorio() {
		assertThat(sqlStateAoExecutar(escritorioA,
				() -> jdbc.update("DELETE FROM escritorio WHERE id = ?", escritorioA))).isEqualTo(SEM_PERMISSAO);
	}

	@Test
	void escritorioNaoECriadoEmNomeDeOutroTenant() {
		assertThat(sqlStateAoExecutar(escritorioA, () -> jdbc.update(
				"INSERT INTO escritorio (id, nome) VALUES (?, 'Forjado')", UUID.randomUUID()))).isEqualTo(SEM_PERMISSAO);
	}

	// ----------------------------------------------------------------- apoio

	private UUID criarEscritorio(String nome) {
		UUID id = UUID.randomUUID();
		noTenant(id, () -> jdbc.update("INSERT INTO escritorio (id, nome) VALUES (?, ?)", id, nome));
		return id;
	}

	private <T> T noTenant(UUID tenant, Supplier<T> acao) {
		return tenantContext.executarComo(tenant, null, () -> transacao.execute(status -> acao.get()));
	}

	/** Executa o comando, que deve falhar, e devolve o SQLSTATE do erro do PostgreSQL. */
	private String sqlStateAoExecutar(UUID tenant, Supplier<?> acao) {
		Throwable erro = catchThrowable(() -> noTenant(tenant, acao));

		assertThat(erro).isInstanceOf(DataAccessException.class);
		for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
			if (causa instanceof SQLException excecaoSql) {
				return excecaoSql.getSQLState();
			}
		}
		throw new AssertionError("erro sem SQLException na causa: " + erro);
	}

}
