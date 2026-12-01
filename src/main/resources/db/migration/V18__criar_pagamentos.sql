-- Módulo financeiro: pagamentos das contas (HU24, RF30) e as receitas e despesas que eles geram
-- (RN19). O pagamento é parte da conta: aponta para a conta a receber ou para a conta a pagar,
-- nunca para as duas; sai junto com a conta (que só é excluída sem pagamentos). A receita ou a
-- despesa gerada sai junto com o pagamento (estorno). Valores em NUMERIC, nunca em ponto flutuante
-- (RN22). Quem registrou e quando ficam em created_by e created_at.
CREATE TABLE pagamento (
    id               UUID           NOT NULL PRIMARY KEY,
    tenant_id        UUID           NOT NULL REFERENCES escritorio (id),
    conta_receber_id UUID           REFERENCES conta_receber (id),
    conta_pagar_id   UUID           REFERENCES conta_pagar (id),
    data             DATE           NOT NULL,
    valor            NUMERIC(15, 2) NOT NULL,
    forma            VARCHAR(15)    NOT NULL,
    created_at       TIMESTAMPTZ    NOT NULL,
    updated_at       TIMESTAMPTZ    NOT NULL,
    created_by       UUID,

    CONSTRAINT ck_pagamento_uma_conta CHECK (num_nonnulls(conta_receber_id, conta_pagar_id) = 1),
    CONSTRAINT ck_pagamento_valor CHECK (valor > 0),
    CONSTRAINT ck_pagamento_forma CHECK (forma IN ('PIX', 'BOLETO', 'CARTAO', 'DINHEIRO', 'TRANSFERENCIA'))
);

CREATE INDEX idx_pagamento_tenant_conta_receber ON pagamento (tenant_id, conta_receber_id);
CREATE INDEX idx_pagamento_tenant_conta_pagar ON pagamento (tenant_id, conta_pagar_id);

-- Receitas e despesas: por enquanto, só as geradas pelos pagamentos (pagamento_id); as avulsas,
-- sem pagamento, vêm na HU25.
CREATE TABLE receita (
    id           UUID           NOT NULL PRIMARY KEY,
    tenant_id    UUID           NOT NULL REFERENCES escritorio (id),
    descricao    VARCHAR(500)   NOT NULL,
    valor        NUMERIC(15, 2) NOT NULL,
    data         DATE           NOT NULL,
    pagamento_id UUID           REFERENCES pagamento (id) ON DELETE CASCADE,
    created_at   TIMESTAMPTZ    NOT NULL,
    updated_at   TIMESTAMPTZ    NOT NULL,
    created_by   UUID,

    CONSTRAINT uk_receita_pagamento UNIQUE (pagamento_id),
    CONSTRAINT ck_receita_valor CHECK (valor > 0),
    CONSTRAINT ck_receita_descricao CHECK (btrim(descricao) <> '')
);

CREATE TABLE despesa (
    id           UUID           NOT NULL PRIMARY KEY,
    tenant_id    UUID           NOT NULL REFERENCES escritorio (id),
    descricao    VARCHAR(500)   NOT NULL,
    valor        NUMERIC(15, 2) NOT NULL,
    data         DATE           NOT NULL,
    pagamento_id UUID           REFERENCES pagamento (id) ON DELETE CASCADE,
    created_at   TIMESTAMPTZ    NOT NULL,
    updated_at   TIMESTAMPTZ    NOT NULL,
    created_by   UUID,

    CONSTRAINT uk_despesa_pagamento UNIQUE (pagamento_id),
    CONSTRAINT ck_despesa_valor CHECK (valor > 0),
    CONSTRAINT ck_despesa_descricao CHECK (btrim(descricao) <> '')
);

-- Caixa por período (HU25, HU26).
CREATE INDEX idx_receita_tenant_data ON receita (tenant_id, data);
CREATE INDEX idx_despesa_tenant_data ON despesa (tenant_id, data);

ALTER TABLE pagamento ENABLE ROW LEVEL SECURITY;
ALTER TABLE pagamento FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON pagamento
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

ALTER TABLE receita ENABLE ROW LEVEL SECURITY;
ALTER TABLE receita FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON receita
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

ALTER TABLE despesa ENABLE ROW LEVEL SECURITY;
ALTER TABLE despesa FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON despesa
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
