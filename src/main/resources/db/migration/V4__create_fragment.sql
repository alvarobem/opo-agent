-- A fragment is a piece of one article version. The version is identified by what ingestion published (norm, block,
-- publication date and content hash), with no foreign key: the rag module never reads ingestion's tables.
-- Fragments of every version are kept; the date filter is applied when searching, never when indexing.
-- search_vector is generated, so it can never disagree with text.
CREATE TABLE fragment (
    id                BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    norm_boe_id       TEXT NOT NULL,
    block_id          TEXT NOT NULL,
    publication_date  DATE NOT NULL,
    content_hash      TEXT NOT NULL,
    position          INT  NOT NULL,
    reference         TEXT NOT NULL,
    text              TEXT NOT NULL,
    in_force_from     DATE,
    in_force_until    DATE,
    search_vector     TSVECTOR GENERATED ALWAYS AS (to_tsvector('spanish', text)) STORED,
    UNIQUE (norm_boe_id, block_id, publication_date, content_hash, position)
);

CREATE INDEX fragment_search_idx ON fragment USING GIN (search_vector);
