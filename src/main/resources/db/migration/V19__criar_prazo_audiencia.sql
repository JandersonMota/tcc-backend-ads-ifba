-- Módulo processo: prazos e audiências do processo (HU27, RF16, RF17). Entidades do agregado
-- processo, como as partes: saem junto com ele (ON DELETE CASCADE). O responsável é um usuário do
-- escritório, guardado só pelo ID (outro módulo). "Vencido" é calculado na leitura: prazo pendente
-- com data final antes de hoje.
CREATE TABLE prazo (
    id             UUID         NOT NULL PRIMARY KEY,
    tenant_id      UUID         NOT NULL REFERENCES escritorio (id),
    processo_id    UUID         NOT NULL REFERENCES processo (id) ON DELETE CASCADE,
    descricao      VARCHAR(500) NOT NULL,
    responsavel_id UUID         NOT NULL,
    data_inicio    DATE,
    data_fim       DATE         NOT NULL,
    prioridade     VARCHAR(10)  NOT NULL,
    status         VARCHAR(10)  NOT NULL,
    created_at     TIMESTAMPTZ  NOT NULL,
    updated_at     TIMESTAMPTZ  NOT NULL,
    created_by     UUID,

    CONSTRAINT ck_prazo_descricao CHECK (btrim(descricao) <> ''),
    CONSTRAINT ck_prazo_datas CHECK (data_inicio IS NULL OR data_inicio <= data_fim),
    CONSTRAINT ck_prazo_prioridade CHECK (prioridade IN ('BAIXA', 'MEDIA', 'ALTA')),
    CONSTRAINT ck_prazo_status CHECK (status IN ('PENDENTE', 'CUMPRIDO', 'CANCELADO'))
);

-- Prazos do processo e indicadores do dashboard (pendentes por data final).
CREATE INDEX idx_prazo_processo ON prazo (tenant_id, processo_id, data_fim);
CREATE INDEX idx_prazo_status_data ON prazo (tenant_id, status, data_fim);

ALTER TABLE prazo ENABLE ROW LEVEL SECURITY;
ALTER TABLE prazo FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON prazo
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

CREATE TABLE audiencia (
    id             UUID          NOT NULL PRIMARY KEY,
    tenant_id      UUID          NOT NULL REFERENCES escritorio (id),
    processo_id    UUID          NOT NULL REFERENCES processo (id) ON DELETE CASCADE,
    tipo           VARCHAR(25)   NOT NULL,
    data_hora      TIMESTAMPTZ   NOT NULL,
    local          VARCHAR(300),
    responsavel_id UUID          NOT NULL,
    observacoes    VARCHAR(2000),
    status         VARCHAR(10)   NOT NULL,
    created_at     TIMESTAMPTZ   NOT NULL,
    updated_at     TIMESTAMPTZ   NOT NULL,
    created_by     UUID,

    CONSTRAINT ck_audiencia_tipo CHECK (tipo IN ('CONCILIACAO', 'MEDIACAO', 'INSTRUCAO', 'JULGAMENTO',
        'INSTRUCAO_E_JULGAMENTO', 'UNA', 'JUSTIFICACAO', 'OUTRA')),
    CONSTRAINT ck_audiencia_status CHECK (status IN ('AGENDADA', 'REALIZADA', 'CANCELADA'))
);

-- Audiências do processo e próximas audiências do dashboard.
CREATE INDEX idx_audiencia_processo ON audiencia (tenant_id, processo_id, data_hora);
CREATE INDEX idx_audiencia_status_data ON audiencia (tenant_id, status, data_hora);

ALTER TABLE audiencia ENABLE ROW LEVEL SECURITY;
ALTER TABLE audiencia FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON audiencia
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
