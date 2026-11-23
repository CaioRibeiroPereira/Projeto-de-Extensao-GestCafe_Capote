-- =============================================================================
-- V1 — Fundação: usuários, configuração da propriedade e auditoria
--
-- Regras que valem para TODA tabela de negócio (ver EntidadeBase no core):
--   id UUID gerado pelo aplicativo (nunca serial), criado_em/atualizado_em em
--   timestamptz, excluido = exclusão lógica (nada é apagado de verdade) e
--   versao = controle de edição simultânea (optimistic locking).
-- =============================================================================

CREATE TABLE usuarios (
    id                       UUID          PRIMARY KEY,
    nome                     VARCHAR(120)  NOT NULL,
    email                    VARCHAR(160)  NOT NULL,
    senha_hash               VARCHAR(100)  NOT NULL,
    papel                    VARCHAR(20)   NOT NULL,
    codigo_recuperacao_hash  VARCHAR(100),
    criado_em                TIMESTAMPTZ   NOT NULL,
    atualizado_em            TIMESTAMPTZ   NOT NULL,
    excluido                 BOOLEAN       NOT NULL DEFAULT FALSE,
    versao                   BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT ck_usuarios_papel CHECK (papel IN ('ADMIN', 'COMUM'))
);

-- E-mail único só entre os usuários NÃO excluídos (permite recriar alguém excluído).
CREATE UNIQUE INDEX ux_usuarios_email_ativo ON usuarios (LOWER(email)) WHERE excluido = FALSE;


CREATE TABLE configuracao (
    id                 UUID          PRIMARY KEY,
    nome_propriedade   VARCHAR(120),
    proprietario       VARCHAR(120),
    area_total_ha      NUMERIC(10, 2),
    cidade             VARCHAR(80),
    uf                 CHAR(2),
    endereco           VARCHAR(200),
    telefone           VARCHAR(20),
    email              VARCHAR(160),
    documento          VARCHAR(20),
    latitude           NUMERIC(9, 6),
    longitude          NUMERIC(9, 6),
    notif_estoque      BOOLEAN       NOT NULL DEFAULT TRUE,
    notif_colheita     BOOLEAN       NOT NULL DEFAULT TRUE,
    notif_clima        BOOLEAN       NOT NULL DEFAULT TRUE,
    criado_em          TIMESTAMPTZ   NOT NULL,
    atualizado_em      TIMESTAMPTZ   NOT NULL,
    excluido           BOOLEAN       NOT NULL DEFAULT FALSE,
    versao             BIGINT        NOT NULL DEFAULT 0
);


-- Quem fez o quê e quando. Alimenta "Atividades Recentes" no Dashboard.
CREATE TABLE auditoria (
    id             UUID          PRIMARY KEY,
    usuario_id     UUID          REFERENCES usuarios (id),
    acao           VARCHAR(20)   NOT NULL,
    entidade       VARCHAR(60)   NOT NULL,
    entidade_id    UUID,
    descricao      VARCHAR(255)  NOT NULL,
    ocorrido_em    TIMESTAMPTZ   NOT NULL,
    criado_em      TIMESTAMPTZ   NOT NULL,
    atualizado_em  TIMESTAMPTZ   NOT NULL,
    excluido       BOOLEAN       NOT NULL DEFAULT FALSE,
    versao         BIGINT        NOT NULL DEFAULT 0
);

CREATE INDEX ix_auditoria_ocorrido_em ON auditoria (ocorrido_em DESC);
