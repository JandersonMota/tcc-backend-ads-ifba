-- Módulo processo: processos judiciais do escritório (HU14, RF12).
-- O número CNJ (Resolução CNJ 65/2008) fica só com os 20 dígitos e é único no escritório
-- (RN11): a chave inclui o tenant_id, então o mesmo número pode existir em outro escritório.
-- O dígito verificador e o tribunal (sigla derivada de J.TR) são conferidos pela aplicação.
-- Todo processo conta no limite do plano, qualquer que seja o status (RN09): só a exclusão
-- libera vaga.

CREATE TABLE processo (
    id                UUID          NOT NULL PRIMARY KEY,
    tenant_id         UUID          NOT NULL REFERENCES escritorio (id),
    numero_cnj        VARCHAR(20)   NOT NULL,
    tribunal          VARCHAR(10)   NOT NULL,
    comarca           VARCHAR(100),
    vara              VARCHAR(150),
    classe            VARCHAR(150),
    assunto           VARCHAR(200),
    valor_causa       NUMERIC(15, 2),
    data_distribuicao DATE,
    status            VARCHAR(10)   NOT NULL DEFAULT 'ATIVO',
    created_at        TIMESTAMPTZ   NOT NULL,
    updated_at        TIMESTAMPTZ   NOT NULL,
    created_by        UUID,

    CONSTRAINT uk_processo_numero_cnj UNIQUE (tenant_id, numero_cnj),
    CONSTRAINT ck_processo_numero_cnj CHECK (numero_cnj ~ '^[0-9]{20}$'),
    CONSTRAINT ck_processo_status CHECK (status IN ('ATIVO', 'SUSPENSO', 'DESATIVADO')),
    CONSTRAINT ck_processo_valor_causa CHECK (valor_causa >= 0)
);

-- Lista padrão: processos do escritório do mais recente ao mais antigo, com filtro de status.
-- A busca por trecho do número usa a chave única (tenant_id, numero_cnj).
CREATE INDEX idx_processo_tenant_status ON processo (tenant_id, status, created_at DESC);

ALTER TABLE processo ENABLE ROW LEVEL SECURITY;
ALTER TABLE processo FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON processo
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
