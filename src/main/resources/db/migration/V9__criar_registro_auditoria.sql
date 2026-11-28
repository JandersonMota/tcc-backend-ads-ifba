-- Módulo auditoria: registro das alterações do escritório (HU12, RF10, RN23, RN24, ADR-007).
-- Preenchido pelo listener de eventos de domínio, depois do commit da operação auditada.
--
-- tenant_id vem do tenant da transação (DEFAULT), como em token_revogado (V6): a aplicação não o
-- informa, e o RLS (WITH CHECK) valida o valor. id é UUIDv7 (ordenado no tempo, PostgreSQL 18).
-- usuario_id é nulo só no cadastro público do escritório, que acontece antes de existir usuário.

CREATE TABLE registro_auditoria (
    id              UUID        NOT NULL DEFAULT uuidv7() PRIMARY KEY,
    tenant_id       UUID        NOT NULL DEFAULT NULLIF(current_setting('app.tenant_id', true), '')::uuid
                                REFERENCES escritorio (id),
    usuario_id      UUID,
    acao            VARCHAR(30) NOT NULL,
    entidade        VARCHAR(60) NOT NULL,
    entidade_id     UUID        NOT NULL,
    ocorrido_em     TIMESTAMPTZ NOT NULL,
    dados_alterados JSONB       NOT NULL,
    -- O mesmo evento entregue de novo (republicação do Event Publication Registry) não duplica.
    CONSTRAINT uk_registro_auditoria_evento UNIQUE (tenant_id, acao, entidade_id, ocorrido_em)
);

-- Consulta mais comum: as mais recentes do escritório, com filtros por entidade e por usuário.
CREATE INDEX idx_registro_auditoria_tenant_ocorrido ON registro_auditoria (tenant_id, ocorrido_em DESC);
CREATE INDEX idx_registro_auditoria_tenant_entidade ON registro_auditoria (tenant_id, entidade, entidade_id);
CREATE INDEX idx_registro_auditoria_tenant_usuario ON registro_auditoria (tenant_id, usuario_id);

ALTER TABLE registro_auditoria ENABLE ROW LEVEL SECURITY;
ALTER TABLE registro_auditoria FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON registro_auditoria
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

-- Somente inserção (RN23), em duas camadas:
-- 1. o app_user não tem UPDATE, DELETE nem TRUNCATE (os privilégios padrão concedem DML completo);
-- 2. um gatilho recusa UPDATE, DELETE e TRUNCATE de qualquer papel, inclusive do app_owner.
REVOKE UPDATE, DELETE, TRUNCATE ON registro_auditoria FROM app_user;

CREATE FUNCTION recusar_alteracao_auditoria()
    RETURNS TRIGGER
    LANGUAGE plpgsql
AS $$
BEGIN
    RAISE EXCEPTION 'registro_auditoria é somente inserção (RN23): % recusado', TG_OP
        USING ERRCODE = 'insufficient_privilege';
END
$$;

CREATE TRIGGER registro_auditoria_somente_insercao
    BEFORE UPDATE OR DELETE ON registro_auditoria
    FOR EACH ROW EXECUTE FUNCTION recusar_alteracao_auditoria();

CREATE TRIGGER registro_auditoria_sem_truncate
    BEFORE TRUNCATE ON registro_auditoria
    FOR EACH STATEMENT EXECUTE FUNCTION recusar_alteracao_auditoria();
