-- Módulo financeiro: contas a receber e a pagar com vencimento (HU23, RF28, RF29). O cliente é de
-- outro módulo: sem chave estrangeira. O honorário é do próprio módulo: chave estrangeira sem
-- exclusão em cascata (honorário com contas não é excluído). Valor em NUMERIC, nunca em ponto
-- flutuante (RN22). O status gravado é ABERTA, PAGA ou CANCELADA; ATRASADA é calculada na leitura
-- (ABERTA com vencimento passado, RN18). Quem registrou e quando ficam em created_by e created_at.
CREATE TABLE conta_receber (
    id           UUID           NOT NULL PRIMARY KEY,
    tenant_id    UUID           NOT NULL REFERENCES escritorio (id),
    cliente_id   UUID           NOT NULL,
    honorario_id UUID           REFERENCES honorario (id),
    descricao    VARCHAR(500)   NOT NULL,
    valor        NUMERIC(15, 2) NOT NULL,
    vencimento   DATE           NOT NULL,
    status       VARCHAR(10)    NOT NULL,
    created_at   TIMESTAMPTZ    NOT NULL,
    updated_at   TIMESTAMPTZ    NOT NULL,
    created_by   UUID,

    CONSTRAINT ck_conta_receber_status CHECK (status IN ('ABERTA', 'PAGA', 'CANCELADA')),
    CONSTRAINT ck_conta_receber_valor CHECK (valor > 0),
    CONSTRAINT ck_conta_receber_descricao CHECK (btrim(descricao) <> '')
);

CREATE TABLE conta_pagar (
    id          UUID           NOT NULL PRIMARY KEY,
    tenant_id   UUID           NOT NULL REFERENCES escritorio (id),
    fornecedor  VARCHAR(200)   NOT NULL,
    descricao   VARCHAR(500)   NOT NULL,
    valor       NUMERIC(15, 2) NOT NULL,
    vencimento  DATE           NOT NULL,
    status      VARCHAR(10)    NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL,
    updated_at  TIMESTAMPTZ    NOT NULL,
    created_by  UUID,

    CONSTRAINT ck_conta_pagar_status CHECK (status IN ('ABERTA', 'PAGA', 'CANCELADA')),
    CONSTRAINT ck_conta_pagar_valor CHECK (valor > 0),
    CONSTRAINT ck_conta_pagar_fornecedor CHECK (btrim(fornecedor) <> ''),
    CONSTRAINT ck_conta_pagar_descricao CHECK (btrim(descricao) <> '')
);

-- Lista padrão (vencimento mais próximo primeiro, com status) e os filtros por vínculo; o índice do
-- honorário também serve à soma das contas e à conferência antes de excluir o honorário.
CREATE INDEX idx_conta_receber_tenant_vencimento ON conta_receber (tenant_id, vencimento, status);
CREATE INDEX idx_conta_receber_tenant_cliente ON conta_receber (tenant_id, cliente_id);
CREATE INDEX idx_conta_receber_tenant_honorario ON conta_receber (tenant_id, honorario_id);
CREATE INDEX idx_conta_pagar_tenant_vencimento ON conta_pagar (tenant_id, vencimento, status);

ALTER TABLE conta_receber ENABLE ROW LEVEL SECURITY;
ALTER TABLE conta_receber FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON conta_receber
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

ALTER TABLE conta_pagar ENABLE ROW LEVEL SECURITY;
ALTER TABLE conta_pagar FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON conta_pagar
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
