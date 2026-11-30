-- Módulo atividade: "minhas atividades" (HU21). A lista filtra pelo responsável e pelos status
-- (por padrão, os pendentes) e ordena pelo prazo; o índice começa pelo tenant, como os demais.
CREATE INDEX idx_atividade_tenant_responsavel ON atividade (tenant_id, responsavel_id, status, prazo);
