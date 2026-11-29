-- Módulo cliente: clientes PF e PJ do escritório (HU13, RF11).
-- O documento (CPF ou CNPJ, sem pontuação) é único no escritório (RN10): a chave inclui o
-- tenant_id, então o mesmo documento pode existir em outro escritório. O CNPJ pode ser
-- alfanumérico (IN RFB 2.229/2024): 12 caracteres [0-9A-Z] e 2 dígitos verificadores.
-- Desativado (ativo = false) sai da lista padrão, mas conta no limite do plano (RN09):
-- só a exclusão libera vaga.
-- Nacionalidade, estado civil e profissão (qualificação, CPC art. 319, II) são só de PF.
-- Telefones: até 5, só dígitos, em array na própria tabela (o primeiro é o principal).

CREATE TABLE cliente (
    id                   UUID         NOT NULL PRIMARY KEY,
    tenant_id            UUID         NOT NULL REFERENCES escritorio (id),
    tipo                 VARCHAR(2)   NOT NULL,
    nome                 VARCHAR(200) NOT NULL,
    documento            VARCHAR(14)  NOT NULL,
    nacionalidade        VARCHAR(60),
    estado_civil         VARCHAR(20),
    profissao            VARCHAR(100),
    email                VARCHAR(254),
    telefones            VARCHAR(13)[] NOT NULL DEFAULT '{}',
    endereco_cep         VARCHAR(8),
    endereco_logradouro  VARCHAR(200),
    endereco_numero      VARCHAR(20),
    endereco_complemento VARCHAR(100),
    endereco_bairro      VARCHAR(100),
    endereco_cidade      VARCHAR(100),
    endereco_uf          VARCHAR(2),
    ativo                BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ  NOT NULL,
    updated_at           TIMESTAMPTZ  NOT NULL,
    created_by           UUID,

    CONSTRAINT uk_cliente_documento UNIQUE (tenant_id, documento),
    CONSTRAINT ck_cliente_tipo CHECK (tipo IN ('PF', 'PJ')),
    CONSTRAINT ck_cliente_documento CHECK (
        (tipo = 'PF' AND documento ~ '^[0-9]{11}$')
        OR (tipo = 'PJ' AND documento ~ '^[0-9A-Z]{12}[0-9]{2}$')),
    CONSTRAINT ck_cliente_estado_civil CHECK (
        estado_civil IN ('SOLTEIRO', 'CASADO', 'SEPARADO', 'DIVORCIADO', 'VIUVO', 'UNIAO_ESTAVEL')),
    CONSTRAINT ck_cliente_qualificacao_so_pf CHECK (
        tipo = 'PF' OR (nacionalidade IS NULL AND estado_civil IS NULL AND profissao IS NULL)),
    CONSTRAINT ck_cliente_email_minusculo CHECK (email = lower(email)),
    CONSTRAINT ck_cliente_telefones CHECK (
        cardinality(telefones) <= 5
        AND array_position(telefones, NULL) IS NULL
        AND array_to_string(telefones, ',') ~ '^([0-9]{10,13}(,[0-9]{10,13})*)?$'),
    CONSTRAINT ck_cliente_cep CHECK (endereco_cep ~ '^[0-9]{8}$'),
    CONSTRAINT ck_cliente_uf CHECK (endereco_uf ~ '^[A-Z]{2}$')
);

-- Lista padrão: clientes ativos do escritório em ordem de nome; a busca por nome usa lower(nome).
CREATE INDEX idx_cliente_tenant_nome ON cliente (tenant_id, ativo, lower(nome));

ALTER TABLE cliente ENABLE ROW LEVEL SECURITY;
ALTER TABLE cliente FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON cliente
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
