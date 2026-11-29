-- Módulo processo: envolvidos do processo (HU15, RF12 a RF14, RN12). Um processo tem vários
-- clientes, advogados responsáveis e partes, e todos saem junto com ele (ON DELETE CASCADE).
-- cliente_id e usuario_id são de outros módulos: sem chave estrangeira (cada módulo é dono das
-- suas tabelas). Cliente vinculado não pode ser excluído (RN13); quem confere é a aplicação,
-- pela porta VinculosDoCliente.

-- Tabelas de coleção (@ElementCollection): o Hibernate não preenche @TenantId aqui, então
-- tenant_id vem do tenant da transação (DEFAULT), como em grupo_permissao. O RLS (WITH CHECK)
-- continua validando o valor.
CREATE TABLE processo_cliente (
    tenant_id   UUID NOT NULL DEFAULT NULLIF(current_setting('app.tenant_id', true), '')::uuid
                     REFERENCES escritorio (id),
    processo_id UUID NOT NULL REFERENCES processo (id) ON DELETE CASCADE,
    cliente_id  UUID NOT NULL,

    CONSTRAINT pk_processo_cliente PRIMARY KEY (processo_id, cliente_id)
);

-- RN13 (o cliente tem processo?) e, na HU17, os processos de um cliente.
CREATE INDEX idx_processo_cliente_tenant_cliente ON processo_cliente (tenant_id, cliente_id);

CREATE TABLE processo_advogado (
    tenant_id   UUID NOT NULL DEFAULT NULLIF(current_setting('app.tenant_id', true), '')::uuid
                     REFERENCES escritorio (id),
    processo_id UUID NOT NULL REFERENCES processo (id) ON DELETE CASCADE,
    usuario_id  UUID NOT NULL,

    CONSTRAINT pk_processo_advogado PRIMARY KEY (processo_id, usuario_id)
);

CREATE INDEX idx_processo_advogado_tenant_usuario ON processo_advogado (tenant_id, usuario_id);

-- Parte do processo (RF14): autor, réu ou terceiro, cliente do escritório ou não. O documento
-- (CPF ou CNPJ, sem pontuação) é opcional, porque nem sempre se conhece o da parte contrária;
-- quando informado, não se repete no mesmo processo.
CREATE TABLE parte (
    id          UUID         NOT NULL PRIMARY KEY,
    tenant_id   UUID         NOT NULL REFERENCES escritorio (id),
    processo_id UUID         NOT NULL REFERENCES processo (id) ON DELETE CASCADE,
    nome        VARCHAR(200) NOT NULL,
    tipo_pessoa VARCHAR(2)   NOT NULL,
    documento   VARCHAR(14),
    polo        VARCHAR(10)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL,
    updated_at  TIMESTAMPTZ  NOT NULL,
    created_by  UUID,

    CONSTRAINT uk_parte_documento UNIQUE (processo_id, documento),
    CONSTRAINT ck_parte_tipo_pessoa CHECK (tipo_pessoa IN ('PF', 'PJ')),
    CONSTRAINT ck_parte_documento CHECK (
        documento IS NULL
        OR (tipo_pessoa = 'PF' AND documento ~ '^[0-9]{11}$')
        OR (tipo_pessoa = 'PJ' AND documento ~ '^[0-9A-Z]{12}[0-9]{2}$')),
    CONSTRAINT ck_parte_polo CHECK (polo IN ('ATIVO', 'PASSIVO', 'TERCEIRO'))
);

CREATE INDEX idx_parte_tenant_processo ON parte (tenant_id, processo_id);

ALTER TABLE processo_cliente ENABLE ROW LEVEL SECURITY;
ALTER TABLE processo_cliente FORCE ROW LEVEL SECURITY;
ALTER TABLE processo_advogado ENABLE ROW LEVEL SECURITY;
ALTER TABLE processo_advogado FORCE ROW LEVEL SECURITY;
ALTER TABLE parte ENABLE ROW LEVEL SECURITY;
ALTER TABLE parte FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON processo_cliente
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

CREATE POLICY isolamento_tenant ON processo_advogado
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

CREATE POLICY isolamento_tenant ON parte
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
