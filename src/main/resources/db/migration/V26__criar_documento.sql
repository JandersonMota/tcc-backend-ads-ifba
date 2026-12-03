-- Módulo documento: arquivos anexados a cliente, processo, atividade ou contrato (HU33, RF36,
-- desejável). O conteúdo fica no armazenamento de arquivos (disco ou S3, ADR-017); aqui ficam só
-- os metadados. O vínculo é pelo ID, sem FK: cada módulo é dono das suas tabelas, e os documentos
-- saem junto com o dono pelos eventos de exclusão. Quem anexou e quando ficam em created_by e
-- created_at.
CREATE TABLE documento (
    id                  UUID         NOT NULL PRIMARY KEY,
    tenant_id           UUID         NOT NULL REFERENCES escritorio (id),
    vinculo             VARCHAR(20)  NOT NULL,
    vinculo_id          UUID         NOT NULL,
    nome_arquivo        VARCHAR(255) NOT NULL,
    tipo_conteudo       VARCHAR(100) NOT NULL,
    tamanho             BIGINT       NOT NULL,
    sha256              VARCHAR(64)  NOT NULL,
    chave_armazenamento VARCHAR(200) NOT NULL,
    descricao           VARCHAR(500),
    created_at          TIMESTAMPTZ  NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL,
    created_by          UUID,

    CONSTRAINT ck_documento_vinculo CHECK (vinculo IN ('CLIENTE', 'PROCESSO', 'ATIVIDADE', 'CONTRATO')),
    CONSTRAINT ck_documento_nome CHECK (btrim(nome_arquivo) <> ''),
    CONSTRAINT ck_documento_tamanho CHECK (tamanho > 0),
    CONSTRAINT ck_documento_sha256 CHECK (sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT uk_documento_chave UNIQUE (chave_armazenamento)
);

-- Documentos do dono, do mais recente para o mais antigo.
CREATE INDEX idx_documento_tenant_vinculo
    ON documento (tenant_id, vinculo, vinculo_id, created_at DESC, id DESC);

ALTER TABLE documento ENABLE ROW LEVEL SECURITY;
ALTER TABLE documento FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON documento
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
