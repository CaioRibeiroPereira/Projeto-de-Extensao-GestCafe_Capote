-- =============================================================================
-- V5 — Estoque: armazéns, itens e movimentações
--
-- Tudo em sacas de 60 kg. O saldo NÃO é uma coluna: é a soma das movimentações
-- (o que entrou menos o que saiu, por item e armazém). Assim ele nunca "desencontra"
-- do histórico e ninguém digita o total.
--   ENTRADA        só destino
--   SAIDA          só origem
--   TRANSFERENCIA  origem e destino (diferentes)
-- =============================================================================

CREATE TABLE armazens (
    id                 UUID            PRIMARY KEY,
    nome               VARCHAR(60)     NOT NULL,
    capacidade_sacas   NUMERIC(10, 1)  NOT NULL,
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_armazens_capacidade CHECK (capacidade_sacas > 0)
);

CREATE UNIQUE INDEX ux_armazens_nome_ativo ON armazens (LOWER(nome)) WHERE excluido = FALSE;

CREATE TABLE itens_estoque (
    id                 UUID            PRIMARY KEY,
    nome               VARCHAR(60)     NOT NULL,
    estoque_ideal      NUMERIC(10, 1)  NOT NULL,
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_itens_estoque_ideal CHECK (estoque_ideal > 0)
);

CREATE UNIQUE INDEX ux_itens_estoque_nome_ativo ON itens_estoque (LOWER(nome)) WHERE excluido = FALSE;

CREATE TABLE movimentacoes_estoque (
    id                 UUID            PRIMARY KEY,
    item_id            UUID            NOT NULL REFERENCES itens_estoque (id),
    tipo               VARCHAR(20)     NOT NULL,
    origem_id          UUID            REFERENCES armazens (id),
    destino_id         UUID            REFERENCES armazens (id),
    sacas              NUMERIC(10, 1)  NOT NULL,
    data               DATE            NOT NULL,
    observacao         VARCHAR(200),
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_movimentacoes_sacas CHECK (sacas > 0),
    CONSTRAINT ck_movimentacoes_armazens CHECK (
        (tipo = 'ENTRADA' AND origem_id IS NULL AND destino_id IS NOT NULL)
        OR (tipo = 'SAIDA' AND origem_id IS NOT NULL AND destino_id IS NULL)
        OR (tipo = 'TRANSFERENCIA' AND origem_id IS NOT NULL AND destino_id IS NOT NULL
            AND origem_id <> destino_id)
    )
);

CREATE INDEX ix_movimentacoes_item ON movimentacoes_estoque (item_id);
CREATE INDEX ix_movimentacoes_origem ON movimentacoes_estoque (origem_id);
CREATE INDEX ix_movimentacoes_destino ON movimentacoes_estoque (destino_id);
CREATE INDEX ix_movimentacoes_data ON movimentacoes_estoque (data);
