package br.com.juridora.banco;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.TestcontainersConfiguration;
import br.com.juridora.auditoria.aplicacao.ConsultarAuditoriaServico;
import br.com.juridora.auditoria.aplicacao.RegistrarAuditoriaServico;
import br.com.juridora.auditoria.dominio.AcaoAuditoria;
import br.com.juridora.auditoria.dominio.FiltroAuditoria;
import br.com.juridora.auditoria.dominio.NovoRegistroAuditoria;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import br.com.juridora.escritorio.EscritorioApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionOperations;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * HU12 – {@code registro_auditoria} no banco (V9): somente inserção (RN23, CT45) para o
 * {@code app_user} e também para o {@code app_owner}, e gravação idempotente (o mesmo evento
 * reentregue não duplica o registro).
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class RegistroAuditoriaIT {

	/** {@code insufficient_privilege}: falta de permissão (REVOKE) ou recusa do gatilho. */
	private static final String SEM_PERMISSAO = "42501";

	@Autowired
	JdbcTemplate jdbc;

	@Autowired
	PostgreSQLContainer postgres;

	@Autowired
	TenantContext tenantContext;

	@Autowired
	TransactionOperations transacao;

	@Autowired
	EscritorioApi escritorioApi;

	@Autowired
	RegistrarAuditoriaServico registrar;

	@Autowired
	ConsultarAuditoriaServico consultar;

	UUID tenant;

	@BeforeEach
	void preparar() {
		tenant = UUID.randomUUID();
		tenantContext.executarComo(tenant, null, () -> transacao.executeWithoutResult(
				status -> escritorioApi.cadastrar(tenant, "Escritório " + tenant)));
		gravar(Instant.now());
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"UPDATE registro_auditoria SET acao = 'ADULTERADO'",
			"DELETE FROM registro_auditoria",
			"TRUNCATE registro_auditoria"
	})
	void appUserNaoAlteraNemApagaRegistros(String sql) {
		assertThat(sqlStateAoExecutar(sql)).isEqualTo(SEM_PERMISSAO);
	}

	@ParameterizedTest
	@ValueSource(strings = {
			"UPDATE registro_auditoria SET acao = 'ADULTERADO'",
			"DELETE FROM registro_auditoria",
			"TRUNCATE registro_auditoria"
	})
	void nemODonoDasTabelasAlteraOuApagaRegistros(String sql) throws SQLException {
		try (Connection dono = DriverManager.getConnection(postgres.getJdbcUrl(), "app_owner", "app_owner");
				Statement comando = dono.createStatement()) {
			// Com o tenant definido, o RLS mostra as linhas e o gatilho por linha é acionado.
			comando.execute("SELECT set_config('app.tenant_id', '" + tenant + "', false)");

			assertThatThrownBy(() -> comando.execute(sql))
					.isInstanceOfSatisfying(SQLException.class,
							erro -> assertThat(erro.getSQLState()).isEqualTo(SEM_PERMISSAO))
					.hasMessageContaining("somente inserção");
		}
	}

	@Test
	void mesmoFatoGravadoDuasVezesViraUmRegistro() {
		Instant quando = Instant.now().truncatedTo(ChronoUnit.MICROS);
		UUID grupo = UUID.randomUUID();

		gravar(quando, grupo);
		gravar(quando, grupo);

		long total = tenantContext.executarComo(tenant, null, () -> consultar
				.consultar(new FiltroAuditoria(null, grupo, null, null, null, null), PageRequest.of(0, 10))
				.getTotalElements());
		assertThat(total).isEqualTo(1);
	}

	@Test
	void semTenantNaoGravaNemLe() {
		// Fora de um escritório, o DEFAULT do tenant_id é nulo e o RLS não mostra nada.
		assertThat(jdbc.queryForObject("SELECT count(*) FROM registro_auditoria", Long.class)).isZero();
		assertThat(catchThrowable(() -> jdbc.update("""
				INSERT INTO registro_auditoria (acao, entidade, entidade_id, ocorrido_em, dados_alterados)
				VALUES ('GRUPO_CRIADO', 'GRUPO', gen_random_uuid(), now(), '{}')""")))
				.isInstanceOf(DataAccessException.class);
	}

	// ------------------------------------------------------------------ apoio

	private void gravar(Instant quando) {
		gravar(quando, UUID.randomUUID());
	}

	private void gravar(Instant quando, UUID grupo) {
		tenantContext.executarComo(tenant, null, () -> registrar.registrar(new NovoRegistroAuditoria(null,
				AcaoAuditoria.GRUPO_CRIADO, grupo, quando, null, Map.of("nome", "Financeiro"))));
	}

	private String sqlStateAoExecutar(String sql) {
		Throwable erro = catchThrowable(() -> tenantContext.executarComo(tenant, null,
				() -> transacao.executeWithoutResult(status -> jdbc.execute(sql))));

		assertThat(erro).as("o app_user não deveria conseguir executar: %s", sql)
				.isInstanceOf(DataAccessException.class);
		for (Throwable causa = erro; causa != null; causa = causa.getCause()) {
			if (causa instanceof SQLException excecaoSql) {
				return excecaoSql.getSQLState();
			}
		}
		throw new AssertionError("erro sem SQLException na causa: " + erro);
	}

}
