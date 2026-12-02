-- Módulo atividade: comentários da atividade (HU29, RF22, desejável). O comentário é imutável:
-- não é editado nem excluído, e só sai junto com a atividade (ON DELETE CASCADE). O autor e o
-- momento ficam em created_by e created_at.
CREATE TABLE atividade_comentario (
    id           UUID          NOT NULL PRIMARY KEY,
    tenant_id    UUID          NOT NULL REFERENCES escritorio (id),
    atividade_id UUID          NOT NULL REFERENCES atividade (id) ON DELETE CASCADE,
    texto        VARCHAR(5000) NOT NULL,
    created_at   TIMESTAMPTZ   NOT NULL,
    updated_at   TIMESTAMPTZ   NOT NULL,
    created_by   UUID,

    CONSTRAINT ck_atividade_comentario_texto CHECK (btrim(texto) <> '')
);

-- Comentários da atividade, do mais antigo para o mais recente.
CREATE INDEX idx_atividade_comentario_tenant_atividade
    ON atividade_comentario (tenant_id, atividade_id, created_at, id);

ALTER TABLE atividade_comentario ENABLE ROW LEVEL SECURITY;
ALTER TABLE atividade_comentario FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON atividade_comentario
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
