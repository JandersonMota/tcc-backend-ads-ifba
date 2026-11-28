package br.com.juridora.auditoria.adaptador.saida.persistencia;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.juridora.auditoria.dominio.AcaoAuditoria;
import br.com.juridora.auditoria.dominio.EntidadeAuditada;
import br.com.juridora.auditoria.dominio.FiltroAuditoria;
import br.com.juridora.auditoria.dominio.NovoRegistroAuditoria;
import br.com.juridora.auditoria.dominio.RegistroAuditoria;
import br.com.juridora.auditoria.dominio.RegistroAuditoriaRepositorio;
import br.com.juridora.compartilhado.infraestrutura.tenant.TenantContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

/**
 * Tabela {@code registro_auditoria} (V9) via JDBC, como {@code token_revogado}: só há
 * inserção e leitura, sem estado a gerenciar, e os dados alterados ficam em JSONB.
 * <p>
 * {@code tenant_id} não é informado na gravação: vem do tenant da transação ({@code DEFAULT}
 * da coluna), e o RLS valida. Na leitura, além do RLS, a consulta filtra pelo tenant da
 * execução (consultas JDBC não recebem o filtro do Hibernate).
 */
@Repository
class JdbcRegistroAuditoriaRepositorio implements RegistroAuditoriaRepositorio {

	private static final String REGISTRAR = """
			insert into registro_auditoria (usuario_id, acao, entidade, entidade_id, ocorrido_em, dados_alterados)
			values (:usuarioId, :acao, :entidade, :entidadeId, :ocorridoEm, cast(:dados as jsonb))
			on conflict on constraint uk_registro_auditoria_evento do nothing""";

	private static final String COLUNAS = """
			select id, usuario_id, acao, entidade, entidade_id, ocorrido_em, dados_alterados::text as dados
			from registro_auditoria""";

	private static final TypeReference<Map<String, Map<String, Object>>> TIPO_DADOS = new TypeReference<>() {
	};

	private final JdbcClient jdbc;
	private final JsonMapper json;
	private final TenantContext tenantContext;

	JdbcRegistroAuditoriaRepositorio(JdbcClient jdbc, JsonMapper json, TenantContext tenantContext) {
		this.jdbc = jdbc;
		this.json = json;
		this.tenantContext = tenantContext;
	}

	@Override
	public void registrar(NovoRegistroAuditoria registro) {
		Map<String, Object> dados = new LinkedHashMap<>();
		dados.put("antes", registro.antes());
		dados.put("depois", registro.depois());
		jdbc.sql(REGISTRAR)
				.param("usuarioId", registro.usuarioId(), Types.OTHER)
				.param("acao", registro.acao().name())
				.param("entidade", registro.entidade().name())
				.param("entidadeId", registro.entidadeId())
				.param("ocorridoEm", Timestamp.from(registro.ocorridoEm()))
				.param("dados", json.writeValueAsString(dados))
				.update();
	}

	@Override
	public Page<RegistroAuditoria> consultar(FiltroAuditoria filtro, Pageable pagina) {
		Consulta consulta = new Consulta(tenantContext.tenantAtual(), filtro);
		long total = consulta.aplicar(jdbc.sql("select count(*) from registro_auditoria" + consulta.where()))
				.query(Long.class).single();
		List<RegistroAuditoria> registros = consulta
				.aplicar(jdbc.sql(COLUNAS + consulta.where()
						+ " order by ocorrido_em desc, id desc limit :limite offset :deslocamento"))
				.param("limite", pagina.getPageSize())
				.param("deslocamento", pagina.getOffset())
				.query(this::registro)
				.list();
		return new PageImpl<>(registros, pagina, total);
	}

	private RegistroAuditoria registro(ResultSet linha, int numero) throws SQLException {
		Map<String, Map<String, Object>> dados = json.readValue(linha.getString("dados"), TIPO_DADOS);
		return new RegistroAuditoria(
				linha.getObject("id", UUID.class),
				linha.getObject("usuario_id", UUID.class),
				AcaoAuditoria.valueOf(linha.getString("acao")),
				EntidadeAuditada.valueOf(linha.getString("entidade")),
				linha.getObject("entidade_id", UUID.class),
				linha.getTimestamp("ocorrido_em").toInstant(),
				dados.getOrDefault("antes", Map.of()),
				dados.getOrDefault("depois", Map.of()));
	}

	/** Cláusula {@code where} com os filtros informados, sempre começando pelo tenant. */
	private record Consulta(UUID tenantId, FiltroAuditoria filtro) {

		String where() {
			StringBuilder where = new StringBuilder(" where tenant_id = :tenantId");
			if (filtro.entidade() != null) {
				where.append(" and entidade = :entidade");
			}
			if (filtro.entidadeId() != null) {
				where.append(" and entidade_id = :entidadeId");
			}
			if (filtro.usuarioId() != null) {
				where.append(" and usuario_id = :usuarioId");
			}
			if (filtro.acao() != null) {
				where.append(" and acao = :acao");
			}
			if (filtro.de() != null) {
				where.append(" and ocorrido_em >= :de");
			}
			if (filtro.ate() != null) {
				where.append(" and ocorrido_em <= :ate");
			}
			return where.toString();
		}

		JdbcClient.StatementSpec aplicar(JdbcClient.StatementSpec sql) {
			sql.param("tenantId", tenantId);
			if (filtro.entidade() != null) {
				sql.param("entidade", filtro.entidade().name());
			}
			if (filtro.entidadeId() != null) {
				sql.param("entidadeId", filtro.entidadeId());
			}
			if (filtro.usuarioId() != null) {
				sql.param("usuarioId", filtro.usuarioId());
			}
			if (filtro.acao() != null) {
				sql.param("acao", filtro.acao().name());
			}
			if (filtro.de() != null) {
				sql.param("de", Timestamp.from(filtro.de()));
			}
			if (filtro.ate() != null) {
				sql.param("ate", Timestamp.from(filtro.ate()));
			}
			return sql;
		}

	}

}
