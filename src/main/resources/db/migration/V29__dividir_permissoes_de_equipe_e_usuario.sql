-- Módulo autorizacao: EQUIPE_GERENCIAR e USUARIO_GERENCIAR viram uma permissão por ação, para
-- caberem nas colunas Criar, Editar e Excluir da matriz de grupos. Quem tinha a antiga ganha todas
-- as novas, então ninguém perde nem ganha acesso:
--   EQUIPE_GERENCIAR  -> EQUIPE_CRIAR, EQUIPE_EDITAR (inclui os membros), EQUIPE_EXCLUIR
--   USUARIO_GERENCIAR -> USUARIO_CRIAR, USUARIO_EDITAR (inclui trocar o grupo, desativar e reativar)
--
-- As duas tabelas têm FORCE ROW LEVEL SECURITY e a migração não tem tenant: sem tirar o FORCE, o
-- RLS esconderia todas as linhas. Sem ele, o dono (app_owner, que roda o Flyway) não passa pelas
-- políticas. O FORCE volta no fim, na mesma transação.

ALTER TABLE grupo_permissao NO FORCE ROW LEVEL SECURITY;
ALTER TABLE permissao_individual NO FORCE ROW LEVEL SECURITY;

CREATE TEMPORARY TABLE troca_de_permissao (antiga VARCHAR(60), nova VARCHAR(60)) ON COMMIT DROP;
INSERT INTO troca_de_permissao VALUES
    ('EQUIPE_GERENCIAR', 'EQUIPE_CRIAR'),
    ('EQUIPE_GERENCIAR', 'EQUIPE_EDITAR'),
    ('EQUIPE_GERENCIAR', 'EQUIPE_EXCLUIR'),
    ('USUARIO_GERENCIAR', 'USUARIO_CRIAR'),
    ('USUARIO_GERENCIAR', 'USUARIO_EDITAR');

INSERT INTO grupo_permissao (tenant_id, grupo_id, permissao)
SELECT gp.tenant_id, gp.grupo_id, t.nova
  FROM grupo_permissao gp
  JOIN troca_de_permissao t ON t.antiga = gp.permissao
ON CONFLICT DO NOTHING;

-- A exceção individual (CONCEDIDA ou REVOGADA) passa para cada permissão nova, com o mesmo tipo.
INSERT INTO permissao_individual (id, tenant_id, usuario_id, permissao, tipo, created_at, updated_at, created_by)
SELECT gen_random_uuid(), pi.tenant_id, pi.usuario_id, t.nova, pi.tipo, pi.created_at, now(), pi.created_by
  FROM permissao_individual pi
  JOIN troca_de_permissao t ON t.antiga = pi.permissao
ON CONFLICT DO NOTHING;

DELETE FROM grupo_permissao WHERE permissao IN ('EQUIPE_GERENCIAR', 'USUARIO_GERENCIAR');
DELETE FROM permissao_individual WHERE permissao IN ('EQUIPE_GERENCIAR', 'USUARIO_GERENCIAR');

ALTER TABLE grupo_permissao FORCE ROW LEVEL SECURITY;
ALTER TABLE permissao_individual FORCE ROW LEVEL SECURITY;
