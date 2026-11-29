-- Módulo processo: movimentações do processo (HU16, RF15). Andamento com data e descrição,
-- exibido na linha do tempo; no MVP sempre manual (RN14). Sai junto com o processo
-- (ON DELETE CASCADE). Quem registrou e quando ficam em created_by e created_at.
CREATE TABLE movimentacao (
    id          UUID          NOT NULL PRIMARY KEY,
    tenant_id   UUID          NOT NULL REFERENCES escritorio (id),
    processo_id UUID          NOT NULL REFERENCES processo (id) ON DELETE CASCADE,
    data        DATE          NOT NULL,
    descricao   VARCHAR(2000) NOT NULL,
    origem      VARCHAR(10)   NOT NULL,
    created_at  TIMESTAMPTZ   NOT NULL,
    updated_at  TIMESTAMPTZ   NOT NULL,
    created_by  UUID,

    CONSTRAINT ck_movimentacao_descricao CHECK (btrim(descricao) <> ''),
    CONSTRAINT ck_movimentacao_origem CHECK (origem IN ('MANUAL'))
);

-- Linha do tempo: as movimentações do processo da mais recente para a mais antiga.
CREATE INDEX idx_movimentacao_linha_do_tempo
    ON movimentacao (tenant_id, processo_id, data DESC, created_at DESC, id DESC);

ALTER TABLE movimentacao ENABLE ROW LEVEL SECURITY;
ALTER TABLE movimentacao FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON movimentacao
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
