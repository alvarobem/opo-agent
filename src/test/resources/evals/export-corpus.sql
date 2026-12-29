-- Regenerates corpus.json from the local database: docker exec -i opo-agent-postgres-1 psql -U opo -d opo -At -f - < this file > corpus.json
-- The recorded corpus holds every article a case of retrieval-dataset.csv expects, plus the two articles on each
-- side of it (natural distractors), in force today. Add the articles of a new case to `expected`.
with expected(id, art) as (values
 ('BOE-A-2015-10565',21),('BOE-A-2015-10565',30),('BOE-A-2015-10565',122),('BOE-A-2015-10565',124),
 ('BOE-A-2015-10565',24),('BOE-A-2015-10565',14),('BOE-A-2015-10565',47),('BOE-A-2015-10565',48),
 ('BOE-A-2015-10565',23),('BOE-A-2015-10565',40),('BOE-A-2015-10565',41),('BOE-A-2015-10565',13),
 ('BOE-A-2015-10566',3),('BOE-A-2015-10566',34),('BOE-A-2015-10566',32),('BOE-A-2015-10566',47),
 ('BOE-A-2015-10566',17),('BOE-A-2015-10566',19),
 ('BOE-A-1978-31229',103),('BOE-A-1978-31229',14),('BOE-A-1978-31229',18),('BOE-A-1978-31229',27),
 ('BOE-A-1978-31229',56),('BOE-A-1978-31229',62),('BOE-A-1978-31229',63),('BOE-A-1978-31229',82),
 ('BOE-A-1978-31229',86)),
wanted as (select distinct id, art + d as art from expected, generate_series(-2, 2) d)
select json_agg(json_build_object(
    'norm_boe_id', f.norm_boe_id, 'block_id', f.block_id, 'publication_date', f.publication_date,
    'content_hash', f.content_hash, 'position', f.position, 'reference', f.reference, 'text', f.text,
    'in_force_from', f.in_force_from, 'in_force_until', f.in_force_until, 'norm_name', f.norm_name,
    'article', f.article, 'amending_norm_id', f.amending_norm_id)
  order by f.norm_boe_id, f.article::int, f.position)
from fragment f join wanted w on w.id = f.norm_boe_id and f.article ~ '^[0-9]+$' and f.article::int = w.art
where f.in_force_until is null;
