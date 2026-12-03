-- Módulo portabilidade: backup e exportação dos dados do escritório (HU35, RF38, RF39, RN25,
-- RN26, ADR-006, desejável). Cada linha é um pedido do proprietário; uma tarefa em segundo plano
-- monta o pacote ZIP e o guarda no armazenamento de arquivos (disco ou S3, ADR-017), na chave
-- chave_armazenamento, até expira_em. Quem pediu e quando ficam em created_by e created_at.
CREATE TABLE solicitacao_portabilidade (
    id                  UUID         NOT NULL PRIMARY KEY,
    tenant_id           UUID         NOT NULL REFERENCES escritorio (id),
    tipo                VARCHAR(20)  NOT NULL,
    formato             VARCHAR(10)  NOT NULL,
    conjuntos           VARCHAR(20)[] NOT NULL,
    status              VARCHAR(20)  NOT NULL,
    chave_armazenamento VARCHAR(200),
    tamanho             BIGINT,
    sha256              VARCHAR(64),
    erro                VARCHAR(200),
    iniciada_em         TIMESTAMPTZ,
    concluida_em        TIMESTAMPTZ,
    expira_em           TIMESTAMPTZ,
    created_at          TIMESTAMPTZ  NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL,
    created_by          UUID,

    CONSTRAINT ck_solicitacao_portabilidade_tipo CHECK (tipo IN ('BACKUP', 'EXPORTACAO')),
    CONSTRAINT ck_solicitacao_portabilidade_formato CHECK (formato IN ('JSON', 'CSV')),
    CONSTRAINT ck_solicitacao_portabilidade_conjuntos CHECK (cardinality(conjuntos) > 0),
    CONSTRAINT ck_solicitacao_portabilidade_status
        CHECK (status IN ('PENDENTE', 'EM_ANDAMENTO', 'CONCLUIDA', 'FALHOU', 'EXPIRADA')),
    -- Concluída tem o arquivo; as outras, não.
    CONSTRAINT ck_solicitacao_portabilidade_arquivo CHECK ((status = 'CONCLUIDA') =
        (chave_armazenamento IS NOT NULL AND tamanho IS NOT NULL AND sha256 IS NOT NULL
         AND expira_em IS NOT NULL)),
    CONSTRAINT ck_solicitacao_portabilidade_sha256 CHECK (sha256 ~ '^[0-9a-f]{64}$'),
    CONSTRAINT uk_solicitacao_portabilidade_chave UNIQUE (chave_armazenamento)
);

-- Uma solicitação em andamento por escritório: a segunda, ao mesmo tempo, é recusada (409).
CREATE UNIQUE INDEX ux_solicitacao_portabilidade_em_andamento
    ON solicitacao_portabilidade (tenant_id) WHERE status IN ('PENDENTE', 'EM_ANDAMENTO');

-- Lista do escritório, da mais recente para a mais antiga.
CREATE INDEX idx_solicitacao_portabilidade_tenant
    ON solicitacao_portabilidade (tenant_id, created_at DESC, id DESC);

-- Manutenção: as concluídas que expiram e as que pararam no meio.
CREATE INDEX idx_solicitacao_portabilidade_manutencao
    ON solicitacao_portabilidade (status, expira_em, updated_at)
    WHERE status IN ('PENDENTE', 'EM_ANDAMENTO', 'CONCLUIDA');

ALTER TABLE solicitacao_portabilidade ENABLE ROW LEVEL SECURITY;
ALTER TABLE solicitacao_portabilidade FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON solicitacao_portabilidade
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

-- Manutenção de todos os escritórios por uma tarefa agendada (sem tenant), como a limpeza dos
-- tokens revogados (V6) e das notificações (V27): as políticas abaixo valem só para o app_owner, e
-- o app_user só chega nesse papel executando a função SECURITY DEFINER. Ela marca como EXPIRADA a
-- concluída cujo prazo passou (devolvendo a chave, para a aplicação apagar o arquivo) e como FALHOU
-- a que ficou parada por mais de 2 horas (a aplicação reiniciou no meio, por exemplo).

-- O UPDATE que lê (WHERE) exige que a linha nova também passe na política de leitura: por isso
-- ela aceita os status de destino.
CREATE POLICY leitura_manutencao_portabilidade ON solicitacao_portabilidade
    FOR SELECT
    TO app_owner
    USING (status IN ('PENDENTE', 'EM_ANDAMENTO', 'CONCLUIDA', 'EXPIRADA', 'FALHOU'));

CREATE POLICY manutencao_portabilidade ON solicitacao_portabilidade
    FOR UPDATE
    TO app_owner
    USING (status IN ('PENDENTE', 'EM_ANDAMENTO', 'CONCLUIDA'))
    WITH CHECK (status IN ('EXPIRADA', 'FALHOU'));

CREATE FUNCTION encerrar_solicitacoes_portabilidade()
    RETURNS TABLE (chave VARCHAR)
    LANGUAGE sql
    VOLATILE
    SECURITY DEFINER
    SET search_path = public, pg_temp
AS $$
    WITH expiradas AS (
        SELECT id, chave_armazenamento
          FROM solicitacao_portabilidade
         WHERE status = 'CONCLUIDA' AND expira_em < now()
           FOR UPDATE
    ), marcar_expiradas AS (
        UPDATE solicitacao_portabilidade s
           SET status = 'EXPIRADA', chave_armazenamento = NULL, tamanho = NULL, sha256 = NULL,
               updated_at = now()
          FROM expiradas e
         WHERE s.id = e.id
    ), paradas AS (
        UPDATE solicitacao_portabilidade
           SET status = 'FALHOU', erro = 'A geração foi interrompida.', updated_at = now()
         WHERE status IN ('PENDENTE', 'EM_ANDAMENTO') AND updated_at < now() - interval '2 hours'
    )
    SELECT chave_armazenamento FROM expiradas
$$;

REVOKE ALL ON FUNCTION encerrar_solicitacoes_portabilidade() FROM PUBLIC;
GRANT EXECUTE ON FUNCTION encerrar_solicitacoes_portabilidade() TO app_user;
