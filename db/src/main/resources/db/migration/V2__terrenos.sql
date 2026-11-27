-- =============================================================================
-- V2 — Terrenos (áreas de plantio) e Variedades de café
--
-- Mesmas colunas-base da V1 (id UUID, criado_em, atualizado_em, excluido, versao).
-- Nomes únicos só entre os registros NÃO excluídos (dá para recriar um excluído).
-- =============================================================================

CREATE TABLE variedades (
    id             UUID          PRIMARY KEY,
    nome           VARCHAR(80)   NOT NULL,
    criado_em      TIMESTAMPTZ   NOT NULL,
    atualizado_em  TIMESTAMPTZ   NOT NULL,
    excluido       BOOLEAN       NOT NULL DEFAULT FALSE,
    versao         BIGINT        NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX ux_variedades_nome_ativo ON variedades (LOWER(nome)) WHERE excluido = FALSE;


CREATE TABLE terrenos (
    id                      UUID           PRIMARY KEY,
    nome                    VARCHAR(120)   NOT NULL,
    area_ha                 NUMERIC(10, 2) NOT NULL,
    status                  VARCHAR(20)    NOT NULL,
    variedade_id            UUID           REFERENCES variedades (id),
    produtividade_sacas_ha  NUMERIC(6, 1),
    proxima_colheita        DATE,
    criado_em               TIMESTAMPTZ    NOT NULL,
    atualizado_em           TIMESTAMPTZ    NOT NULL,
    excluido                BOOLEAN        NOT NULL DEFAULT FALSE,
    versao                  BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT ck_terrenos_area CHECK (area_ha > 0),
    CONSTRAINT ck_terrenos_produtividade CHECK (produtividade_sacas_ha IS NULL OR produtividade_sacas_ha >= 0),
    CONSTRAINT ck_terrenos_status CHECK (status IN ('EM_PRODUCAO', 'PRE_COLHEITA', 'MANUTENCAO'))
);

CREATE UNIQUE INDEX ux_terrenos_nome_ativo ON terrenos (LOWER(nome)) WHERE excluido = FALSE;
CREATE INDEX ix_terrenos_variedade ON terrenos (variedade_id);
