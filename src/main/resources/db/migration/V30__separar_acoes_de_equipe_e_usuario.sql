-- Módulo autorizacao: definir os membros da equipe, trocar o grupo e desativar o usuário ganham
-- permissão própria, saindo de EQUIPE_EDITAR e USUARIO_EDITAR. Quem tinha a de editar ganha a nova, então ninguém perde
-- nem ganha acesso:
--   EQUIPE_EDITAR  -> EQUIPE_MEMBROS_DEFINIR
--   USUARIO_EDITAR -> USUARIO_GRUPO_TROCAR, USUARIO_DESATIVAR (desativar e reativar)
--
-- RLS: igual à V29, o FORCE sai durante a migração e volta no fim, na mesma transação.

ALTER TABLE grupo_permissao NO FORCE ROW LEVEL SECURITY;
ALTER TABLE permissao_individual NO FORCE ROW LEVEL SECURITY;

CREATE TEMPORARY TABLE nova_permissao (origem VARCHAR(60), nova VARCHAR(60)) ON COMMIT DROP;
INSERT INTO nova_permissao VALUES
    ('EQUIPE_EDITAR', 'EQUIPE_MEMBROS_DEFINIR'),
    ('USUARIO_EDITAR', 'USUARIO_GRUPO_TROCAR'),
    ('USUARIO_EDITAR', 'USUARIO_DESATIVAR');

INSERT INTO grupo_permissao (tenant_id, grupo_id, permissao)
SELECT gp.tenant_id, gp.grupo_id, n.nova
  FROM grupo_permissao gp
  JOIN nova_permissao n ON n.origem = gp.permissao
ON CONFLICT DO NOTHING;

-- A exceção individual (CONCEDIDA ou REVOGADA) vale também para a nova, com o mesmo tipo.
INSERT INTO permissao_individual (id, tenant_id, usuario_id, permissao, tipo, created_at, updated_at, created_by)
SELECT gen_random_uuid(), pi.tenant_id, pi.usuario_id, n.nova, pi.tipo, pi.created_at, now(), pi.created_by
  FROM permissao_individual pi
  JOIN nova_permissao n ON n.origem = pi.permissao
ON CONFLICT DO NOTHING;

ALTER TABLE grupo_permissao FORCE ROW LEVEL SECURITY;
ALTER TABLE permissao_individual FORCE ROW LEVEL SECURITY;
