-- Módulo financeiro: categorias de receitas e despesas e centros de custo (HU31, RF32, RF33,
-- desejável). A categoria é de receita ou de despesa (o tipo não muda); o centro de custo é a área
-- onde o dinheiro se concentra (ex.: Trabalhista). Os dois são opcionais nas contas e nas receitas e
-- despesas; a receita ou despesa gerada por um pagamento herda os da conta.

CREATE TABLE categoria (
    id         UUID         NOT NULL PRIMARY KEY,
    tenant_id  UUID         NOT NULL REFERENCES escritorio (id),
    nome       VARCHAR(100) NOT NULL,
    tipo       VARCHAR(10)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    created_by UUID,

    CONSTRAINT ck_categoria_nome CHECK (btrim(nome) <> ''),
    CONSTRAINT ck_categoria_tipo CHECK (tipo IN ('RECEITA', 'DESPESA'))
);

-- Nome único por tipo no escritório, sem diferenciar maiúsculas (como o do grupo, V8).
CREATE UNIQUE INDEX ux_categoria_tenant_tipo_nome ON categoria (tenant_id, tipo, lower(nome));

CREATE TABLE centro_custo (
    id         UUID         NOT NULL PRIMARY KEY,
    tenant_id  UUID         NOT NULL REFERENCES escritorio (id),
    nome       VARCHAR(100) NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    created_by UUID,

    CONSTRAINT ck_centro_custo_nome CHECK (btrim(nome) <> '')
);

CREATE UNIQUE INDEX ux_centro_custo_tenant_nome ON centro_custo (tenant_id, lower(nome));

-- Classificação nas contas e nos lançamentos: tabelas do mesmo módulo, chave estrangeira sem
-- cascata (a aplicação recusa excluir categoria ou centro de custo em uso). Os índices atendem aos
-- filtros das listas, à conferência de uso e aos relatórios (HU32).
ALTER TABLE conta_receber ADD COLUMN categoria_id UUID REFERENCES categoria (id),
                          ADD COLUMN centro_custo_id UUID REFERENCES centro_custo (id);
ALTER TABLE conta_pagar ADD COLUMN categoria_id UUID REFERENCES categoria (id),
                        ADD COLUMN centro_custo_id UUID REFERENCES centro_custo (id);
ALTER TABLE receita ADD COLUMN categoria_id UUID REFERENCES categoria (id),
                    ADD COLUMN centro_custo_id UUID REFERENCES centro_custo (id);
ALTER TABLE despesa ADD COLUMN categoria_id UUID REFERENCES categoria (id),
                    ADD COLUMN centro_custo_id UUID REFERENCES centro_custo (id);

CREATE INDEX idx_conta_receber_tenant_categoria ON conta_receber (tenant_id, categoria_id);
CREATE INDEX idx_conta_receber_tenant_centro_custo ON conta_receber (tenant_id, centro_custo_id);
CREATE INDEX idx_conta_pagar_tenant_categoria ON conta_pagar (tenant_id, categoria_id);
CREATE INDEX idx_conta_pagar_tenant_centro_custo ON conta_pagar (tenant_id, centro_custo_id);
CREATE INDEX idx_receita_tenant_categoria ON receita (tenant_id, categoria_id);
CREATE INDEX idx_receita_tenant_centro_custo ON receita (tenant_id, centro_custo_id);
CREATE INDEX idx_despesa_tenant_categoria ON despesa (tenant_id, categoria_id);
CREATE INDEX idx_despesa_tenant_centro_custo ON despesa (tenant_id, centro_custo_id);

ALTER TABLE categoria ENABLE ROW LEVEL SECURITY;
ALTER TABLE categoria FORCE ROW LEVEL SECURITY;
ALTER TABLE centro_custo ENABLE ROW LEVEL SECURITY;
ALTER TABLE centro_custo FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON categoria
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

CREATE POLICY isolamento_tenant ON centro_custo
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
