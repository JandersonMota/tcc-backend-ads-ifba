-- Módulo notificacao: central de notificações no sistema (HU34, RF37, RN17, desejável). Cada linha
-- é uma notificação para um usuário (destinatario_id), gerada a partir de um evento de domínio de
-- outro módulo (atividade delegada, comentada, prazo ou audiência atribuídos). Quem causou fica em
-- created_by. O que ela aponta fica só pelo ID (entidade + entidade_id e, para um prazo, audiência
-- ou comentário, item_id), sem FK: cada módulo é dono das suas tabelas, e as notificações saem
-- junto pelos eventos de exclusão.
CREATE TABLE notificacao (
    id              UUID         NOT NULL PRIMARY KEY,
    tenant_id       UUID         NOT NULL REFERENCES escritorio (id),
    destinatario_id UUID         NOT NULL,
    tipo            VARCHAR(40)  NOT NULL,
    mensagem        VARCHAR(500) NOT NULL,
    entidade        VARCHAR(20)  NOT NULL,
    entidade_id     UUID         NOT NULL,
    item_id         UUID,
    ocorrida_em     TIMESTAMPTZ  NOT NULL,
    lida_em         TIMESTAMPTZ,
    created_at      TIMESTAMPTZ  NOT NULL,
    updated_at      TIMESTAMPTZ  NOT NULL,
    created_by      UUID,

    CONSTRAINT ck_notificacao_tipo CHECK (tipo IN ('ATIVIDADE_DELEGADA', 'ATIVIDADE_NA_FILA_DA_EQUIPE',
        'ATIVIDADE_COMENTADA', 'PRAZO_ATRIBUIDO', 'AUDIENCIA_ATRIBUIDA', 'AUDIENCIA_REDESIGNADA')),
    CONSTRAINT ck_notificacao_entidade CHECK (entidade IN ('ATIVIDADE', 'PROCESSO')),
    CONSTRAINT ck_notificacao_mensagem CHECK (btrim(mensagem) <> ''),
    -- O mesmo evento entregue de novo (Event Publication Registry) não gera outra notificação.
    CONSTRAINT uk_notificacao_evento UNIQUE NULLS NOT DISTINCT
        (tenant_id, destinatario_id, tipo, entidade_id, item_id, ocorrida_em)
);

-- Central do usuário, da mais recente para a mais antiga, e o contador das não lidas.
CREATE INDEX idx_notificacao_tenant_destinatario
    ON notificacao (tenant_id, destinatario_id, ocorrida_em DESC, id DESC);
CREATE INDEX idx_notificacao_nao_lidas
    ON notificacao (tenant_id, destinatario_id) WHERE lida_em IS NULL;
-- Exclusão junto com a atividade, o processo, o prazo ou a audiência.
CREATE INDEX idx_notificacao_tenant_entidade
    ON notificacao (tenant_id, entidade, entidade_id);
CREATE INDEX idx_notificacao_tenant_item
    ON notificacao (tenant_id, item_id) WHERE item_id IS NOT NULL;
-- Limpeza das lidas antigas, em todos os escritórios.
CREATE INDEX idx_notificacao_lida_em
    ON notificacao (lida_em) WHERE lida_em IS NOT NULL;

ALTER TABLE notificacao ENABLE ROW LEVEL SECURITY;
ALTER TABLE notificacao FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON notificacao
    USING      (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (tenant_id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

-- Limpeza das notificações lidas há mais de N dias, de todos os escritórios, por uma tarefa
-- agendada (sem tenant). Mesmo padrão da limpeza dos tokens revogados (V6): as políticas abaixo
-- valem só para o app_owner, e o app_user só chega nesse papel executando a função SECURITY
-- DEFINER. O mínimo de 30 dias impede que a chamada apague as lidas recentes dos escritórios.
-- DELETE com WHERE também passa pelas políticas de SELECT, por isso são duas políticas.

CREATE POLICY leitura_notificacoes_lidas ON notificacao
    FOR SELECT
    TO app_owner
    USING (lida_em IS NOT NULL);

CREATE POLICY limpeza_notificacoes_lidas ON notificacao
    FOR DELETE
    TO app_owner
    USING (lida_em IS NOT NULL);

CREATE FUNCTION remover_notificacoes_lidas(dias INTEGER)
    RETURNS INTEGER
    LANGUAGE sql
    VOLATILE
    SECURITY DEFINER
    SET search_path = public, pg_temp
AS $$
    WITH removidas AS (
        DELETE FROM notificacao
         WHERE lida_em < now() - make_interval(days => greatest(dias, 30))
        RETURNING 1
    )
    SELECT count(*)::integer FROM removidas
$$;

REVOKE ALL ON FUNCTION remover_notificacoes_lidas(INTEGER) FROM PUBLIC;
GRANT EXECUTE ON FUNCTION remover_notificacoes_lidas(INTEGER) TO app_user;
