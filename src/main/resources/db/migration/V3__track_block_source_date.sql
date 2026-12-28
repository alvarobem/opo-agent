-- The BOE index date the block was last stored for. It is written in the same transaction as the block's
-- versions, so a block with this date is complete and an interrupted ingestion can skip it. NULL for blocks
-- stored before this column existed or when the index gave no date: those are fetched again once.
ALTER TABLE block ADD COLUMN source_updated_on DATE;
