-- =============================================================================
-- V3 — Safras (uma por ano)
--
-- A produção (colheitas e registros) entra numa migration própria, ligada a esta tabela.
-- Ano único só entre as safras NÃO excluídas (dá para recriar uma excluída).
-- =============================================================================

CREATE TABLE safras (
    id                 UUID            PRIMARY KEY,
    ano                INTEGER         NOT NULL,
    meta_sacas         INTEGER         NOT NULL,
    variedade_id       UUID            REFERENCES variedades (id),
    area_ha            NUMERIC(10, 2),
    inicio             DATE            NOT NULL,
    previsao_termino   DATE,
    observacoes        VARCHAR(500),
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_safras_ano CHECK (ano BETWEEN 2000 AND 2100),
    CONSTRAINT ck_safras_meta CHECK (meta_sacas > 0),
    CONSTRAINT ck_safras_area CHECK (area_ha IS NULL OR area_ha > 0),
    CONSTRAINT ck_safras_periodo CHECK (previsao_termino IS NULL OR previsao_termino >= inicio)
);

CREATE UNIQUE INDEX ux_safras_ano_ativo ON safras (ano) WHERE excluido = FALSE;
CREATE INDEX ix_safras_variedade ON safras (variedade_id);
