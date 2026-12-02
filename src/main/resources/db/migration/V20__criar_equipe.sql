-- Módulo atividade: equipes e delegação de atividades a equipes (HU28, RF21, desejável).
-- Uma equipe é um conjunto de usuários do escritório (ex.: Equipe Trabalhista). A atividade
-- delegada a uma equipe fica na fila dela, sem responsável, até um membro assumi-la.

CREATE TABLE equipe (
    id         UUID         NOT NULL PRIMARY KEY,
    tenant_id  UUID         NOT NULL REFERENCES escritorio (id),
    nome       VARCHAR(100) NOT NULL,
    descricao  VARCHAR(500),
    created_at TIMESTAMPTZ  NOT NULL,
    updated_at TIMESTAMPTZ  NOT NULL,
    created_by UUID,

    CONSTRAINT ck_equipe_nome CHECK (btrim(nome) <> '')
);

-- Nome único no escritório sem diferenciar maiúsculas, como o do grupo (V8).
CREATE UNIQUE INDEX ux_equipe_tenant_nome ON equipe (tenant_id, lower(nome));

-- Membros (@ElementCollection): usuario_id é da identidade, sem chave estrangeira. O tenant_id
-- vem do tenant da transação (DEFAULT), como em grupo_permissao e processo_advogado.
CREATE TABLE equipe_membro (
    tenant_id  UUID NOT NULL DEFAULT NULLIF(current_setting('app.tenant_id', true), '')::uuid
                    REFERENCES escritorio (id),
    equipe_id  UUID NOT NULL REFERENCES equipe (id) ON DELETE CASCADE,
    usuario_id UUID NOT NULL,

    CONSTRAINT pk_equipe_membro PRIMARY KEY (equipe_id, usuario_id)
);

-- "As equipes de que sou membro" (fila das minhas equipes).
CREATE INDEX idx_equipe_membro_tenant_usuario ON equipe_membro (tenant_id, usuario_id);

-- A atividade ganha a equipe e pode ficar sem responsável enquanto está na fila da equipe.
-- A equipe é do mesmo módulo: chave estrangeira sem cascata (a aplicação tira a equipe das
-- atividades antes de excluí-la e recusa a exclusão se houver atividade na fila).
ALTER TABLE atividade ADD COLUMN equipe_id UUID REFERENCES equipe (id);
ALTER TABLE atividade ALTER COLUMN responsavel_id DROP NOT NULL;
ALTER TABLE atividade ADD CONSTRAINT ck_atividade_responsavel_ou_equipe
    CHECK (responsavel_id IS NOT NULL OR equipe_id IS NOT NULL);

CREATE INDEX idx_atividade_tenant_equipe ON atividade (tenant_id, equipe_id);

ALTER TABLE equipe ENABLE ROW LEVEL SECURITY;
ALTER TABLE equipe FORCE ROW LEVEL SECURITY;
ALTER TABLE equipe_membro ENABLE ROW LEVEL SECURITY;
ALTER TABLE equipe_membro FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON equipe
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

CREATE POLICY isolamento_tenant ON equipe_membro
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);
