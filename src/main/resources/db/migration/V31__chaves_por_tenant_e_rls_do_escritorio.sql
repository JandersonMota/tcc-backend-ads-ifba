-- Integridade entre escritórios (revisão do banco).
--
-- 1. Chaves estrangeiras com o tenant. A verificação de chave estrangeira ignora o RLS, então uma
--    chave só por (id) aceitava que a linha de um escritório apontasse para a de outro (um pagamento
--    do escritório A na conta do escritório B, por exemplo), se a aplicação deixasse passar o UUID.
--    Com (tenant_id, x) -> (tenant_id, id), o banco recusa a referência cruzada, e as tabelas de
--    coleção (tenant_id do DEFAULT) ficam presas ao tenant do pai. De quebra, as chaves passam a
--    usar os índices (tenant_id, x) que já existem, inclusive no ON DELETE CASCADE.
--    O pai ganha a chave única (tenant_id, id), alvo da chave composta. O ON DELETE é o mesmo de antes.
--
-- 2. RLS no escritório. Sem ele, o app_user lia e alterava todos os escritórios. O escritório é o
--    próprio tenant: a política compara o id com app.tenant_id (o cadastro público já define o tenant
--    do escritório novo antes do INSERT). Escritório não é excluído pela aplicação.

-- 1. Chave única (tenant_id, id) nos pais ------------------------------------------------------

ALTER TABLE grupo         ADD CONSTRAINT uk_grupo_tenant_id         UNIQUE (tenant_id, id);
ALTER TABLE processo      ADD CONSTRAINT uk_processo_tenant_id      UNIQUE (tenant_id, id);
ALTER TABLE equipe        ADD CONSTRAINT uk_equipe_tenant_id        UNIQUE (tenant_id, id);
ALTER TABLE atividade     ADD CONSTRAINT uk_atividade_tenant_id     UNIQUE (tenant_id, id);
ALTER TABLE contrato      ADD CONSTRAINT uk_contrato_tenant_id      UNIQUE (tenant_id, id);
ALTER TABLE honorario     ADD CONSTRAINT uk_honorario_tenant_id     UNIQUE (tenant_id, id);
ALTER TABLE categoria     ADD CONSTRAINT uk_categoria_tenant_id     UNIQUE (tenant_id, id);
ALTER TABLE centro_custo  ADD CONSTRAINT uk_centro_custo_tenant_id  UNIQUE (tenant_id, id);
ALTER TABLE parcelamento  ADD CONSTRAINT uk_parcelamento_tenant_id  UNIQUE (tenant_id, id);
ALTER TABLE conta_receber ADD CONSTRAINT uk_conta_receber_tenant_id UNIQUE (tenant_id, id);
ALTER TABLE conta_pagar   ADD CONSTRAINT uk_conta_pagar_tenant_id   UNIQUE (tenant_id, id);
ALTER TABLE pagamento     ADD CONSTRAINT uk_pagamento_tenant_id     UNIQUE (tenant_id, id);

-- Troca das chaves estrangeiras ---------------------------------------------------------------

-- autorizacao
ALTER TABLE grupo_permissao DROP CONSTRAINT grupo_permissao_grupo_id_fkey,
    ADD CONSTRAINT fk_grupo_permissao_grupo FOREIGN KEY (tenant_id, grupo_id)
        REFERENCES grupo (tenant_id, id) ON DELETE CASCADE;

-- processo
ALTER TABLE processo_cliente DROP CONSTRAINT processo_cliente_processo_id_fkey,
    ADD CONSTRAINT fk_processo_cliente_processo FOREIGN KEY (tenant_id, processo_id)
        REFERENCES processo (tenant_id, id) ON DELETE CASCADE;
ALTER TABLE processo_advogado DROP CONSTRAINT processo_advogado_processo_id_fkey,
    ADD CONSTRAINT fk_processo_advogado_processo FOREIGN KEY (tenant_id, processo_id)
        REFERENCES processo (tenant_id, id) ON DELETE CASCADE;
ALTER TABLE parte DROP CONSTRAINT parte_processo_id_fkey,
    ADD CONSTRAINT fk_parte_processo FOREIGN KEY (tenant_id, processo_id)
        REFERENCES processo (tenant_id, id) ON DELETE CASCADE;
ALTER TABLE movimentacao DROP CONSTRAINT movimentacao_processo_id_fkey,
    ADD CONSTRAINT fk_movimentacao_processo FOREIGN KEY (tenant_id, processo_id)
        REFERENCES processo (tenant_id, id) ON DELETE CASCADE;
ALTER TABLE prazo DROP CONSTRAINT prazo_processo_id_fkey,
    ADD CONSTRAINT fk_prazo_processo FOREIGN KEY (tenant_id, processo_id)
        REFERENCES processo (tenant_id, id) ON DELETE CASCADE;
ALTER TABLE audiencia DROP CONSTRAINT audiencia_processo_id_fkey,
    ADD CONSTRAINT fk_audiencia_processo FOREIGN KEY (tenant_id, processo_id)
        REFERENCES processo (tenant_id, id) ON DELETE CASCADE;

-- atividade
ALTER TABLE equipe_membro DROP CONSTRAINT equipe_membro_equipe_id_fkey,
    ADD CONSTRAINT fk_equipe_membro_equipe FOREIGN KEY (tenant_id, equipe_id)
        REFERENCES equipe (tenant_id, id) ON DELETE CASCADE;
ALTER TABLE atividade DROP CONSTRAINT atividade_equipe_id_fkey,
    ADD CONSTRAINT fk_atividade_equipe FOREIGN KEY (tenant_id, equipe_id)
        REFERENCES equipe (tenant_id, id);
ALTER TABLE atividade_comentario DROP CONSTRAINT atividade_comentario_atividade_id_fkey,
    ADD CONSTRAINT fk_atividade_comentario_atividade FOREIGN KEY (tenant_id, atividade_id)
        REFERENCES atividade (tenant_id, id) ON DELETE CASCADE;

-- financeiro
ALTER TABLE honorario DROP CONSTRAINT honorario_contrato_id_fkey,
    ADD CONSTRAINT fk_honorario_contrato FOREIGN KEY (tenant_id, contrato_id)
        REFERENCES contrato (tenant_id, id);

ALTER TABLE conta_receber
    DROP CONSTRAINT conta_receber_honorario_id_fkey,
    DROP CONSTRAINT conta_receber_categoria_id_fkey,
    DROP CONSTRAINT conta_receber_centro_custo_id_fkey,
    DROP CONSTRAINT conta_receber_parcelamento_id_fkey,
    ADD CONSTRAINT fk_conta_receber_honorario FOREIGN KEY (tenant_id, honorario_id)
        REFERENCES honorario (tenant_id, id),
    ADD CONSTRAINT fk_conta_receber_categoria FOREIGN KEY (tenant_id, categoria_id)
        REFERENCES categoria (tenant_id, id),
    ADD CONSTRAINT fk_conta_receber_centro_custo FOREIGN KEY (tenant_id, centro_custo_id)
        REFERENCES centro_custo (tenant_id, id),
    ADD CONSTRAINT fk_conta_receber_parcelamento FOREIGN KEY (tenant_id, parcelamento_id)
        REFERENCES parcelamento (tenant_id, id);

ALTER TABLE conta_pagar
    DROP CONSTRAINT conta_pagar_categoria_id_fkey,
    DROP CONSTRAINT conta_pagar_centro_custo_id_fkey,
    DROP CONSTRAINT conta_pagar_parcelamento_id_fkey,
    ADD CONSTRAINT fk_conta_pagar_categoria FOREIGN KEY (tenant_id, categoria_id)
        REFERENCES categoria (tenant_id, id),
    ADD CONSTRAINT fk_conta_pagar_centro_custo FOREIGN KEY (tenant_id, centro_custo_id)
        REFERENCES centro_custo (tenant_id, id),
    ADD CONSTRAINT fk_conta_pagar_parcelamento FOREIGN KEY (tenant_id, parcelamento_id)
        REFERENCES parcelamento (tenant_id, id);

ALTER TABLE pagamento
    DROP CONSTRAINT pagamento_conta_receber_id_fkey,
    DROP CONSTRAINT pagamento_conta_pagar_id_fkey,
    ADD CONSTRAINT fk_pagamento_conta_receber FOREIGN KEY (tenant_id, conta_receber_id)
        REFERENCES conta_receber (tenant_id, id),
    ADD CONSTRAINT fk_pagamento_conta_pagar FOREIGN KEY (tenant_id, conta_pagar_id)
        REFERENCES conta_pagar (tenant_id, id);

ALTER TABLE receita
    DROP CONSTRAINT receita_pagamento_id_fkey,
    DROP CONSTRAINT receita_categoria_id_fkey,
    DROP CONSTRAINT receita_centro_custo_id_fkey,
    ADD CONSTRAINT fk_receita_pagamento FOREIGN KEY (tenant_id, pagamento_id)
        REFERENCES pagamento (tenant_id, id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_receita_categoria FOREIGN KEY (tenant_id, categoria_id)
        REFERENCES categoria (tenant_id, id),
    ADD CONSTRAINT fk_receita_centro_custo FOREIGN KEY (tenant_id, centro_custo_id)
        REFERENCES centro_custo (tenant_id, id);

ALTER TABLE despesa
    DROP CONSTRAINT despesa_pagamento_id_fkey,
    DROP CONSTRAINT despesa_categoria_id_fkey,
    DROP CONSTRAINT despesa_centro_custo_id_fkey,
    ADD CONSTRAINT fk_despesa_pagamento FOREIGN KEY (tenant_id, pagamento_id)
        REFERENCES pagamento (tenant_id, id) ON DELETE CASCADE,
    ADD CONSTRAINT fk_despesa_categoria FOREIGN KEY (tenant_id, categoria_id)
        REFERENCES categoria (tenant_id, id),
    ADD CONSTRAINT fk_despesa_centro_custo FOREIGN KEY (tenant_id, centro_custo_id)
        REFERENCES centro_custo (tenant_id, id);

-- 2. RLS no escritório -----------------------------------------------------------------------

ALTER TABLE escritorio ENABLE ROW LEVEL SECURITY;
ALTER TABLE escritorio FORCE ROW LEVEL SECURITY;

CREATE POLICY isolamento_tenant ON escritorio
    USING      (id = NULLIF(current_setting('app.tenant_id', true), '')::uuid)
    WITH CHECK (id = NULLIF(current_setting('app.tenant_id', true), '')::uuid);

REVOKE DELETE, TRUNCATE ON escritorio FROM app_user;
