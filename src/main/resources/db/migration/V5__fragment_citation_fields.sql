-- A fragment must carry what a citation needs, so the chat never has to look anywhere else: the short norm name, the
-- article and the BOE document the version was published in. Fragments are derived data that indexing rebuilds from
-- the corpus, so the table is emptied instead of backfilled: run the indexer again after migrating.
TRUNCATE TABLE fragment;

ALTER TABLE fragment ADD COLUMN norm_name TEXT NOT NULL;
ALTER TABLE fragment ADD COLUMN article TEXT NOT NULL;
ALTER TABLE fragment ADD COLUMN amending_norm_id TEXT NOT NULL;
