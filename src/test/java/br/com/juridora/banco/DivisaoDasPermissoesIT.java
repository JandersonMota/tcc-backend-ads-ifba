package br.com.juridora.banco;

import static org.assertj.core.api.Assertions.assertThat;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

/**
 * V29 e V30: EQUIPE_GERENCIAR e USUARIO_GERENCIAR viram uma permissão por ação (V29), e definir os
 * membros, trocar o grupo e desativar saem de editar (V30), nos grupos e nas exceções individuais, sem ninguém
 * perder acesso, e o RLS volta a ser forçado. O banco é
 * migrado até a V28, recebe dados no formato antigo e só então vai até a última versão, como
 * aconteceria num ambiente já em uso. Flyway como {@code app_owner}, igual ao da aplicação.
 */
class DivisaoDasPermissoesIT {

	private static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer(DockerImageName.parse("postgres:18"))
			.withEnv("APP_OWNER_SENHA", "app_owner")
			.withEnv("APP_USER_SENHA", "app_user")
			.withCopyFileToContainer(MountableFile.forHostPath("docker/postgres/01-criar-usuarios.sh"),
					"/docker-entrypoint-initdb.d/01-criar-usuarios.sh");

	private static final UUID ESCRITORIO = UUID.randomUUID();

	private static final UUID GERENTES = UUID.randomUUID();

	private static final UUID LEITORES = UUID.randomUUID();

	private static final UUID CONCEDIDO = UUID.randomUUID();

	private static final UUID REVOGADO = UUID.randomUUID();

	@BeforeAll
	static void migrarComDadosAntigos() throws SQLException {
		POSTGRES.start();
		flyway("28").migrate();
		executar("INSERT INTO escritorio (id, nome) VALUES ('%s', 'Escritório')".formatted(ESCRITORIO),
				grupo(GERENTES, "Gerentes"), grupo(LEITORES, "Leitores"),
				permissaoDoGrupo(GERENTES, "EQUIPE_GERENCIAR"), permissaoDoGrupo(GERENTES, "USUARIO_GERENCIAR"),
				permissaoDoGrupo(GERENTES, "USUARIO_VISUALIZAR"), permissaoDoGrupo(LEITORES, "USUARIO_VISUALIZAR"),
				individual(CONCEDIDO, "USUARIO_GERENCIAR", "CONCEDIDA"),
				individual(REVOGADO, "EQUIPE_GERENCIAR", "REVOGADA"));
		flyway(null).migrate();
	}

	@AfterAll
	static void parar() {
		POSTGRES.stop();
	}

	@Test
	void grupoComAPermissaoAntigaGanhaTodasAsNovas() throws SQLException {
		assertThat(consultar("SELECT permissao FROM grupo_permissao WHERE grupo_id = '%s'".formatted(GERENTES)))
				.containsExactlyInAnyOrder("EQUIPE_CRIAR", "EQUIPE_EDITAR", "EQUIPE_EXCLUIR", "EQUIPE_MEMBROS_DEFINIR",
						"USUARIO_CRIAR", "USUARIO_EDITAR", "USUARIO_GRUPO_TROCAR", "USUARIO_DESATIVAR", "USUARIO_VISUALIZAR");
		assertThat(consultar("SELECT permissao FROM grupo_permissao WHERE grupo_id = '%s'".formatted(LEITORES)))
				.containsExactly("USUARIO_VISUALIZAR");
	}

	@Test
	void excecaoIndividualPassaParaCadaPermissaoNovaComOMesmoTipo() throws SQLException {
		assertThat(consultar("SELECT permissao || ':' || tipo FROM permissao_individual WHERE usuario_id = '%s'"
				.formatted(CONCEDIDO))).containsExactlyInAnyOrder("USUARIO_CRIAR:CONCEDIDA", "USUARIO_EDITAR:CONCEDIDA",
						"USUARIO_GRUPO_TROCAR:CONCEDIDA", "USUARIO_DESATIVAR:CONCEDIDA");
		assertThat(consultar("SELECT permissao || ':' || tipo FROM permissao_individual WHERE usuario_id = '%s'"
				.formatted(REVOGADO))).containsExactlyInAnyOrder("EQUIPE_CRIAR:REVOGADA", "EQUIPE_EDITAR:REVOGADA",
						"EQUIPE_EXCLUIR:REVOGADA", "EQUIPE_MEMBROS_DEFINIR:REVOGADA");
	}

	@Test
	void naoSobraPermissaoAntigaEORlsVoltaASerForcado() throws SQLException {
		assertThat(consultar("""
				SELECT permissao FROM grupo_permissao WHERE permissao LIKE '%GERENCIAR'
				UNION ALL SELECT permissao FROM permissao_individual WHERE permissao LIKE '%GERENCIAR'""")).isEmpty();
		assertThat(consultar("""
				SELECT relname FROM pg_class
				 WHERE relname IN ('grupo_permissao', 'permissao_individual') AND relforcerowsecurity"""))
				.containsExactlyInAnyOrder("grupo_permissao", "permissao_individual");
	}

	private static Flyway flyway(String alvo) {
		var configuracao = Flyway.configure()
				.dataSource(POSTGRES.getJdbcUrl(), "app_owner", "app_owner")
				.locations("classpath:db/migration");
		if (alvo != null) {
			configuracao.target(alvo);
		}
		return configuracao.load();
	}

	private static String grupo(UUID id, String nome) {
		return "INSERT INTO grupo (id, tenant_id, nome, created_at, updated_at) VALUES ('%s', '%s', '%s', now(), now())"
				.formatted(id, ESCRITORIO, nome);
	}

	private static String permissaoDoGrupo(UUID grupo, String permissao) {
		return "INSERT INTO grupo_permissao (tenant_id, grupo_id, permissao) VALUES ('%s', '%s', '%s')"
				.formatted(ESCRITORIO, grupo, permissao);
	}

	private static String individual(UUID usuario, String permissao, String tipo) {
		return """
				INSERT INTO permissao_individual (id, tenant_id, usuario_id, permissao, tipo, created_at, updated_at)
				VALUES ('%s', '%s', '%s', '%s', '%s', now(), now())""".formatted(UUID.randomUUID(), ESCRITORIO,
				usuario, permissao, tipo);
	}

	/** Como superusuário do contêiner, que passa pelo RLS: só para preparar e conferir os dados. */
	private static Connection conexao() throws SQLException {
		return DriverManager.getConnection(POSTGRES.getJdbcUrl(), POSTGRES.getUsername(), POSTGRES.getPassword());
	}

	private static void executar(String... comandos) throws SQLException {
		try (Connection conexao = conexao(); Statement sql = conexao.createStatement()) {
			for (String comando : comandos) {
				sql.execute(comando);
			}
		}
	}

	private static List<String> consultar(String consulta) throws SQLException {
		List<String> valores = new ArrayList<>();
		try (Connection conexao = conexao(); var resultado = conexao.createStatement().executeQuery(consulta)) {
			while (resultado.next()) {
				valores.add(resultado.getString(1));
			}
		}
		return valores;
	}

}
