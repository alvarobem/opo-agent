-- Embedding of a fragment, 384 dims (multilingual-e5-small), computed from "passage: " + text.
-- Null means "not embedded yet": the embedding job processes only those rows, so it is safe to repeat and resumes
-- after a crash. Replacing the fragments of a version inserts new rows, which start without embedding.
ALTER TABLE fragment ADD COLUMN embedding vector(384);

-- Cosine distance, the metric the e5 models are trained for.
CREATE INDEX fragment_embedding_idx ON fragment USING hnsw (embedding vector_cosine_ops);
