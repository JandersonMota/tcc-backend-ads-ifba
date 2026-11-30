-- Módulo atividade: atividades do escritório (HU18, RF18). Cliente e processo são de outros
-- módulos: sem chave estrangeira, os dois opcionais. Quando um deles é excluído, a aplicação tira
-- o vínculo (evento de exclusão). Quem criou e quando ficam em created_by e created_at.
CREATE TABLE atividade (
    id              UUID          NOT NULL PRIMARY KEY,
    tenant_id       UUID          NOT NULL REFERENCES escritorio (id),
    titulo          VARCHAR(200)  NOT NULL,
    descricao       VARCHAR(5000),
    tipo            VARCHAR(60),
    status          VARCHAR(20)   NOT NULL,
    status_anterior VARCHAR(20),
    prioridade      VARCHAR(10)   NOT NULL,
    responsavel_id  UUID          NOT NULL,
    cliente_id      UUID,
    processo_id     UUID,
    prazo           DATE,
    created_at      TIMESTAMPTZ   NOT NULL,
    updated_at      TIMESTAMPTZ   NOT NULL,
    created_by      UUID,

    CONSTRAINT ck_atividade_titulo CHECK (btrim(titulo) <> ''),
    CONSTRAINT ck_atividade_status CHECK (
        status IN ('A_FAZER', 'EM_ANDAMENTO', 'CONCLUIDA', 'REFAZER', 'BLOQUEADA', 'CANCELADA')),
    -- RN15: o status anterior só existe no bloqueio, e é um status não final de onde se bloqueia.
    CONSTRAINT ck_atividade_status_anterior CHECK (
        (status = 'BLOQUEADA') = (status_anterior IS NOT NULL)
        AND (status_anterior IS NULL OR status_anterior IN ('A_FAZER', 'EM_ANDAMENTO', 'REFAZER'))),
    CONSTRAINT ck_atividade_prioridade CHECK (prioridade IN ('ALTA', 'MEDIA', 'BAIXA'))
);

-- Lista padrão (mais recente primeiro) e os filtros por vínculo (abas do cliente e do processo).
CREATE INDEX idx_atividade_tenant_criacao ON atividade (tenant_id, created_at DESC);
CREATE INDEX idx_atividade_tenant_cliente ON atividade (tenant_id, cliente_id);
CREATE INDEX idx_atividade_tenant_processo ON atividade (tenant_id, processo_id);

ALTER TABLE atividade ENABLE ROW LEVEL SECURITY;
ALTER TABLE atividade FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON atividade
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
