-- =============================================================================
-- V4 — Produção: colheitas (terreno × safra) e registros de produção
--
-- Colheita: o trabalho de colher UM terreno dentro de UMA safra (meta, equipe, período).
-- Registro de produção: um lote colhido numa data, com sacas, qualidade SCA e etapa
-- (colhido → secagem → beneficiamento → armazenado).
-- Totais, % da meta, qualidade média e "última colheita" são CALCULADOS a partir daqui.
-- =============================================================================

CREATE TABLE colheitas (
    id                 UUID            PRIMARY KEY,
    safra_id           UUID            NOT NULL REFERENCES safras (id),
    terreno_id         UUID            NOT NULL REFERENCES terrenos (id),
    meta_sacas         INTEGER         NOT NULL,
    equipe             INTEGER,
    inicio             DATE            NOT NULL,
    previsao_termino   DATE,
    status             VARCHAR(20)     NOT NULL,
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_colheitas_meta CHECK (meta_sacas > 0),
    CONSTRAINT ck_colheitas_equipe CHECK (equipe IS NULL OR equipe >= 0),
    CONSTRAINT ck_colheitas_periodo CHECK (previsao_termino IS NULL OR previsao_termino >= inicio),
    CONSTRAINT ck_colheitas_status CHECK (status IN ('EM_ANDAMENTO', 'FINALIZANDO', 'CONCLUIDA'))
);

-- Um terreno é colhido uma vez por safra (entre as colheitas não excluídas).
CREATE UNIQUE INDEX ux_colheitas_safra_terreno_ativa ON colheitas (safra_id, terreno_id) WHERE excluido = FALSE;
CREATE INDEX ix_colheitas_terreno ON colheitas (terreno_id);

CREATE TABLE registros_producao (
    id                 UUID            PRIMARY KEY,
    colheita_id        UUID            NOT NULL REFERENCES colheitas (id),
    data               DATE            NOT NULL,
    sacas              NUMERIC(10, 1)  NOT NULL,
    qualidade_sca      NUMERIC(4, 1),
    etapa              VARCHAR(20)     NOT NULL,
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_registros_sacas CHECK (sacas > 0),
    CONSTRAINT ck_registros_qualidade CHECK (qualidade_sca IS NULL OR qualidade_sca BETWEEN 0 AND 100),
    CONSTRAINT ck_registros_etapa CHECK (etapa IN ('COLHIDO', 'SECAGEM', 'BENEFICIAMENTO', 'ARMAZENADO'))
);

CREATE INDEX ix_registros_colheita ON registros_producao (colheita_id);
CREATE INDEX ix_registros_data ON registros_producao (data);
