-- Módulo financeiro: contratos com clientes (HU31, RF31, desejável). O contrato registra o objeto, o
-- valor combinado e a vigência; os honorários podem apontar para ele e somam até o valor dele.
-- Cliente e processo são de outros módulos: sem chave estrangeira (cliente e processo com contrato
-- não são excluídos; a aplicação confere pelas portas VinculosFinanceirosDo*). O status gravado é
-- VIGENTE, ENCERRADO ou CANCELADO; "vencido" (vigente com o fim já passado) é calculado na leitura.
-- O arquivo assinado fica para a HU33 (documentos).

CREATE TABLE contrato (
    id          UUID           NOT NULL PRIMARY KEY,
    tenant_id   UUID           NOT NULL REFERENCES escritorio (id),
    cliente_id  UUID           NOT NULL,
    processo_id UUID,
    objeto      VARCHAR(500)   NOT NULL,
    valor       NUMERIC(15, 2) NOT NULL,
    inicio      DATE           NOT NULL,
    fim         DATE,
    status      VARCHAR(10)    NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL,
    updated_at  TIMESTAMPTZ    NOT NULL,
    created_by  UUID,

    CONSTRAINT ck_contrato_objeto CHECK (btrim(objeto) <> ''),
    CONSTRAINT ck_contrato_valor CHECK (valor > 0),
    CONSTRAINT ck_contrato_vigencia CHECK (fim IS NULL OR fim >= inicio),
    CONSTRAINT ck_contrato_status CHECK (status IN ('VIGENTE', 'ENCERRADO', 'CANCELADO'))
);

-- Lista padrão (início mais recente primeiro) e os filtros por vínculo e status, que também servem
-- à conferência antes de excluir um cliente ou um processo.
CREATE INDEX idx_contrato_tenant_inicio ON contrato (tenant_id, inicio DESC);
CREATE INDEX idx_contrato_tenant_cliente ON contrato (tenant_id, cliente_id);
CREATE INDEX idx_contrato_tenant_processo ON contrato (tenant_id, processo_id);
CREATE INDEX idx_contrato_tenant_status ON contrato (tenant_id, status, fim);

-- O honorário pode apontar para um contrato do mesmo módulo: chave estrangeira sem cascata
-- (contrato com honorários não é excluído). O índice atende à soma e à conferência.
ALTER TABLE honorario ADD COLUMN contrato_id UUID REFERENCES contrato (id);
CREATE INDEX idx_honorario_tenant_contrato ON honorario (tenant_id, contrato_id);

ALTER TABLE contrato ENABLE ROW LEVEL SECURITY;
ALTER TABLE contrato FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON contrato
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
