-- Módulo autorizacao: permissões individuais (HU30, RF07, RN06, desejável). Exceções por usuário
-- em relação ao grupo: CONCEDIDA acrescenta a permissão, REVOGADA a retira. Efetivas = grupo +
-- concedidas − revogadas. usuario_id é da identidade: sem chave estrangeira (os usuários não são
-- excluídos, só desativados). Uma permissão aparece no máximo uma vez por usuário.
CREATE TABLE permissao_individual (
    id         UUID        NOT NULL PRIMARY KEY,
    tenant_id  UUID        NOT NULL REFERENCES escritorio (id),
    usuario_id UUID        NOT NULL,
    permissao  VARCHAR(60) NOT NULL,
    tipo       VARCHAR(10) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    created_by UUID,

    CONSTRAINT uk_permissao_individual UNIQUE (tenant_id, usuario_id, permissao),
    CONSTRAINT ck_permissao_individual_tipo CHECK (tipo IN ('CONCEDIDA', 'REVOGADA'))
);

ALTER TABLE permissao_individual ENABLE ROW LEVEL SECURITY;
ALTER TABLE permissao_individual FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON permissao_individual
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
