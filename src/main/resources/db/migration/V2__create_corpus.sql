CREATE TABLE norm (
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    boe_id      TEXT        NOT NULL UNIQUE,
    title       TEXT        NOT NULL,
    rank        TEXT        NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL
);

CREATE TABLE block (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    norm_id       BIGINT NOT NULL REFERENCES norm (id),
    boe_block_id  TEXT   NOT NULL,
    type          TEXT   NOT NULL,
    title         TEXT   NOT NULL,
    UNIQUE (norm_id, boe_block_id)
);

-- A version is identified by what the BOE published: the same text published on the same date.
-- in_force_from and in_force_until stay NULL when the source does not say; in_force_until is exclusive.
CREATE TABLE block_version (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    block_id          BIGINT NOT NULL REFERENCES block (id),
    text              TEXT   NOT NULL,
    publication_date  DATE   NOT NULL,
    in_force_from     DATE,
    in_force_until    DATE,
    amending_norm_id  TEXT   NOT NULL,
    content_hash      TEXT   NOT NULL,
    UNIQUE (block_id, publication_date, content_hash)
);
