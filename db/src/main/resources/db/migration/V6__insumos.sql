-- =============================================================================
-- V6 — Insumos (cadastro, compras e usos), lançamentos financeiros e reposição
--
-- O saldo do insumo é CALCULADO: compras menos usos.
-- Cada compra pode gerar uma despesa em "transacoes" (a tela Financeiro vai usar essa tabela).
-- Produto que já estava na fazenda entra como compra SEM despesa.
-- =============================================================================

CREATE TABLE transacoes (
    id                 UUID            PRIMARY KEY,
    data               DATE            NOT NULL,
    tipo               VARCHAR(10)     NOT NULL,
    categoria          VARCHAR(40)     NOT NULL,
    descricao          VARCHAR(200)    NOT NULL,
    valor              NUMERIC(15, 2)  NOT NULL,
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_transacoes_tipo CHECK (tipo IN ('RECEITA', 'DESPESA')),
    CONSTRAINT ck_transacoes_valor CHECK (valor > 0)
);

CREATE INDEX ix_transacoes_data ON transacoes (data);

CREATE TABLE insumos (
    id                 UUID            PRIMARY KEY,
    nome               VARCHAR(60)     NOT NULL,
    categoria          VARCHAR(20)     NOT NULL,
    fornecedor         VARCHAR(60),
    unidade            VARCHAR(10)     NOT NULL,
    estoque_minimo     NUMERIC(12, 2)  NOT NULL,
    estoque_maximo     NUMERIC(12, 2)  NOT NULL,
    preco_unitario     NUMERIC(12, 2),
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_insumos_limites CHECK (estoque_minimo >= 0 AND estoque_maximo > estoque_minimo),
    CONSTRAINT ck_insumos_preco CHECK (preco_unitario IS NULL OR preco_unitario > 0)
);

CREATE UNIQUE INDEX ux_insumos_nome_ativo ON insumos (LOWER(nome)) WHERE excluido = FALSE;

CREATE TABLE compras_insumo (
    id                 UUID            PRIMARY KEY,
    insumo_id          UUID            NOT NULL REFERENCES insumos (id),
    transacao_id       UUID            REFERENCES transacoes (id),
    data               DATE            NOT NULL,
    quantidade         NUMERIC(12, 2)  NOT NULL,
    preco_unitario     NUMERIC(12, 2),
    fornecedor         VARCHAR(60),
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_compras_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_compras_preco CHECK (preco_unitario IS NULL OR preco_unitario > 0)
);

CREATE INDEX ix_compras_insumo ON compras_insumo (insumo_id);

CREATE TABLE usos_insumo (
    id                 UUID            PRIMARY KEY,
    insumo_id          UUID            NOT NULL REFERENCES insumos (id),
    terreno_id         UUID            REFERENCES terrenos (id),
    data               DATE            NOT NULL,
    quantidade         NUMERIC(12, 2)  NOT NULL,
    custo_unitario     NUMERIC(12, 2),
    observacao         VARCHAR(200),
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_usos_quantidade CHECK (quantidade > 0)
);

CREATE INDEX ix_usos_insumo ON usos_insumo (insumo_id);
CREATE INDEX ix_usos_terreno ON usos_insumo (terreno_id);

-- Pedido de reposição de UM café do estoque ou de UM insumo.
CREATE TABLE solicitacoes_reposicao (
    id                 UUID            PRIMARY KEY,
    item_estoque_id    UUID            REFERENCES itens_estoque (id),
    insumo_id          UUID            REFERENCES insumos (id),
    quantidade         NUMERIC(12, 2)  NOT NULL,
    observacao         VARCHAR(200),
    status             VARCHAR(10)     NOT NULL,
    pedida_em          DATE            NOT NULL,
    atendida_em        DATE,
    criado_em          TIMESTAMPTZ     NOT NULL,
    atualizado_em      TIMESTAMPTZ     NOT NULL,
    excluido           BOOLEAN         NOT NULL DEFAULT FALSE,
    versao             BIGINT          NOT NULL DEFAULT 0,
    CONSTRAINT ck_solicitacoes_alvo CHECK ((item_estoque_id IS NULL) <> (insumo_id IS NULL)),
    CONSTRAINT ck_solicitacoes_quantidade CHECK (quantidade > 0),
    CONSTRAINT ck_solicitacoes_status CHECK (
        (status = 'PENDENTE' AND atendida_em IS NULL) OR (status = 'ATENDIDA' AND atendida_em IS NOT NULL))
);

-- No máximo um pedido pendente para cada item.
CREATE UNIQUE INDEX ux_solicitacoes_item_pendente ON solicitacoes_reposicao (item_estoque_id)
    WHERE excluido = FALSE AND status = 'PENDENTE';
CREATE UNIQUE INDEX ux_solicitacoes_insumo_pendente ON solicitacoes_reposicao (insumo_id)
    WHERE excluido = FALSE AND status = 'PENDENTE';
