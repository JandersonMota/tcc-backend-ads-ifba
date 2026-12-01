-- Módulo financeiro: honorários combinados com os clientes nos processos (HU22, RF25). Cliente e
-- processo são de outros módulos: sem chave estrangeira. Os dois são obrigatórios. Cliente e
-- processo com honorário não são excluídos (a aplicação confere pelas portas
-- VinculosFinanceirosDoCliente e VinculosFinanceirosDoProcesso). Valor em NUMERIC, nunca em ponto
-- flutuante (RN22). Quem registrou e quando ficam em created_by e created_at.
CREATE TABLE honorario (
    id          UUID           NOT NULL PRIMARY KEY,
    tenant_id   UUID           NOT NULL REFERENCES escritorio (id),
    cliente_id  UUID           NOT NULL,
    processo_id UUID           NOT NULL,
    tipo        VARCHAR(20)    NOT NULL,
    valor       NUMERIC(15, 2) NOT NULL,
    descricao   VARCHAR(500)   NOT NULL,
    created_at  TIMESTAMPTZ    NOT NULL,
    updated_at  TIMESTAMPTZ    NOT NULL,
    created_by  UUID,

    CONSTRAINT ck_honorario_tipo CHECK (tipo IN ('FIXO', 'PARCELADO', 'POR_ETAPA')),
    CONSTRAINT ck_honorario_valor CHECK (valor > 0),
    CONSTRAINT ck_honorario_descricao CHECK (btrim(descricao) <> '')
);

-- Lista padrão (mais recente primeiro) e os filtros por vínculo (abas do cliente e do processo e a
-- conferência antes de excluir um cliente ou um processo).
CREATE INDEX idx_honorario_tenant_criacao ON honorario (tenant_id, created_at DESC);
CREATE INDEX idx_honorario_tenant_cliente ON honorario (tenant_id, cliente_id);
CREATE INDEX idx_honorario_tenant_processo ON honorario (tenant_id, processo_id);

ALTER TABLE honorario ENABLE ROW LEVEL SECURITY;
ALTER TABLE honorario FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON honorario
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
