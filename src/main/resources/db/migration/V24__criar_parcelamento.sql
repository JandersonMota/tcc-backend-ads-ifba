-- Módulo financeiro: parcelamento de contas (HU31, RF35, desejável). Um parcelamento divide um valor
-- total em N contas a receber ou a pagar com vencimentos mensais; cada parcela é uma conta comum, com
-- vencimento, status e pagamentos próprios. Guarda o que foi informado ao parcelar (as parcelas
-- podem ser ajustadas depois, uma a uma). A parcela não é excluída sozinha: sai com o parcelamento.

CREATE TABLE parcelamento (
    id                  UUID           NOT NULL PRIMARY KEY,
    tenant_id           UUID           NOT NULL REFERENCES escritorio (id),
    tipo                VARCHAR(10)    NOT NULL,
    descricao           VARCHAR(490)   NOT NULL,
    valor_total         NUMERIC(15, 2) NOT NULL,
    quantidade          SMALLINT       NOT NULL,
    primeiro_vencimento DATE           NOT NULL,
    created_at          TIMESTAMPTZ    NOT NULL,
    updated_at          TIMESTAMPTZ    NOT NULL,
    created_by          UUID,

    CONSTRAINT ck_parcelamento_tipo CHECK (tipo IN ('RECEBER', 'PAGAR')),
    CONSTRAINT ck_parcelamento_descricao CHECK (btrim(descricao) <> ''),
    CONSTRAINT ck_parcelamento_valor CHECK (valor_total > 0),
    CONSTRAINT ck_parcelamento_quantidade CHECK (quantidade BETWEEN 2 AND 120)
);

CREATE INDEX idx_parcelamento_tenant ON parcelamento (tenant_id, tipo);

-- A parcela aponta para o parcelamento (mesmo módulo: chave estrangeira sem cascata; a aplicação
-- exclui as parcelas antes) e guarda o número dela (1 a N), único no parcelamento.
ALTER TABLE conta_receber ADD COLUMN parcelamento_id UUID REFERENCES parcelamento (id),
                          ADD COLUMN parcela SMALLINT,
                          ADD CONSTRAINT ck_conta_receber_parcela
                              CHECK ((parcelamento_id IS NULL) = (parcela IS NULL) AND (parcela IS NULL OR parcela >= 1));
ALTER TABLE conta_pagar ADD COLUMN parcelamento_id UUID REFERENCES parcelamento (id),
                        ADD COLUMN parcela SMALLINT,
                        ADD CONSTRAINT ck_conta_pagar_parcela
                            CHECK ((parcelamento_id IS NULL) = (parcela IS NULL) AND (parcela IS NULL OR parcela >= 1));

CREATE UNIQUE INDEX ux_conta_receber_parcela ON conta_receber (tenant_id, parcelamento_id, parcela)
    WHERE parcelamento_id IS NOT NULL;
CREATE UNIQUE INDEX ux_conta_pagar_parcela ON conta_pagar (tenant_id, parcelamento_id, parcela)
    WHERE parcelamento_id IS NOT NULL;

ALTER TABLE parcelamento ENABLE ROW LEVEL SECURITY;
ALTER TABLE parcelamento FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON parcelamento
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
