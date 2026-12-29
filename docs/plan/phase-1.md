# Phase 1: Corpus and chat

**Exit criterion:** retrieval measured over 50 labelled questions (`PRODUCT.md` §15). The §12 threshold (correct article in the top 5, at least 90 %) is an initial proposal: the exit is "measured and recorded", not "threshold met" (see Q15).

**Covers:** RF01, RF02, CU1. Stories are in execution order. Question numbers (Q) refer to [roadmap.md](roadmap.md).

Shape of the phase: a thin cited chat over a few hand-loaded articles comes first (P1-01, P1-02), so the AI learning does not wait for ingestion. Ingestion follows (P1-03 to P1-06). Retrieval is then built in measured steps: the eval harness (P1-09) comes before vector search and fusion so each step is compared against a baseline.

| Order | ID | Title | AI concept | Depends on | Blocked by | Status |
|---|---|---|---|---|---|---|
| 1 | P1-01 | Cited chat over hand-loaded articles | Structured output with citation | P0-03 | - | done |
| 2 | P1-02 | Abstention enforced in code | Guardrails: abstention | P1-01 | - | done |
| 3 | P1-03 | Spike: BOE API shape | plumbing | - | - | done |
| 4 | P1-04 | BOE client and XML parser | plumbing | P1-03 | - | done |
| 5 | P1-05 | Idempotent ingestion of one norm | plumbing | P1-04 | - | done |
| 6 | P1-06 | The three initial norms, resumable | plumbing | P1-05 | - | done |
| 7 | P1-07 | Fragments and full-text search feed the chat | RAG: chunking and retrieval | P1-02, P1-06 | - | done |
| 8 | P1-08 | Exact article reference lookup | plumbing | P1-06 | - | done |
| 9 | P1-09 | Retrieval eval harness and baseline | Evals | P1-07, P1-08 | - | done |
| 10 | P1-10 | Spike: local ONNX embeddings | plumbing (spike) | P1-07 | Dependency approval | done |
| 11 | P1-11 | Vector search | RAG: embeddings | P1-09, P1-10 | - | done |
| 12 | P1-12 | Hybrid search with fusion | RAG: hybrid search, RRF | P1-11 | - | done |
| 13 | P1-13 | Chat with search tools | Tools and tool calling | P1-12 | - | done |
| 14 | P1-14 | Conversation state | Conversation state and context | P1-13 | Session API check | todo |
| 15 | P1-15 | External text is data, not instructions | Guardrails: prompt injection | P1-13 | - | todo |
| 16 | P1-16 | Trace of each chat request | Observability of model calls | P1-13 | Q10 | todo |
| 17 | P1-17 | Telegram bot restricted to you | plumbing | P1-14 | Q13 (bot token) | todo |
| 18 | P1-18 | 50-question dataset and exit measurement | Evals by segment | P1-12 | - | todo |
| 19 | P1-19 | Title and chapter of each article as citable metadata | plumbing (retrieval metadata) | P1-12 | - | todo |

P1-03 to P1-06 do not depend on the chat: if the AI cycle of P1-01 or P1-02 is waiting for the developer, continue them. P1-13 to P1-17 can be reordered among themselves; P1-18 can start as soon as P1-12 is done and must finish before the phase closes. P1-19 was added on 2026-12-29 (order 19, ID not renumbered): it does not depend on P1-13 to P1-17, and it should be done before the final run of P1-18 so the 50-question dataset can include structure questions.

Each story below follows the learning cycle of `AGENTS.md` only the first time its concept appears.

## P1-01: Cited chat over hand-loaded articles

- **Value:** you ask a legal question in a console and get an answer that names norm and article, built from a handful of articles you copied by hand. Learning starts now, without the BOE client.
- **Covers:** RF02 (partly), CU1
- **Acceptance criteria:**
  - A fixture file under `src/main/resources/` holds 5 to 10 articles copied by hand, each with norm, article, version date and text. Where you copied them from is noted.
  - Asking a question whose answer is in those articles prints an answer plus citations (norm, article, version date) through the channel chosen in Q12.
  - The prompt is a versioned file in `src/main/resources/prompts/`; the reply is structured output mapped to an adapter DTO and then to a domain value (LLM output is untrusted).
  - A domain check rejects a citation that is not one of the articles given to the model; the reply is not shown if the check fails.
  - Each answer states that consolidated texts are informative, not legally authoritative (invariant 10).
  - `./mvnw verify` passes with a stubbed model; no real LLM in CI.
  - Developer's note in `docs/learning/cited-answer.md`.
- **AI concept:** structured output with a JSON schema, nullable fields and semantic validation in code: CCAR-F 4.3 (prompt criteria: 4.1)
- **Who writes the key code:** developer (prompt and the structured-output type); AI does the channel wiring, the fixture loader, the domain citation check and the failing test
- **Depends on:** P0-03
- **Status:** done

## P1-02: Abstention enforced in code

- **Value:** you see the app say "no lo sé" when the loaded articles do not support an answer, and you can predict when.
- **Covers:** RF02 (abstention), invariant 2
- **Acceptance criteria:**
  - A question outside the loaded articles produces exactly "no lo sé", with no citation and no model knowledge.
  - The decision is explicit and testable: the model must report support through a structured field, and code (not the prompt) turns "no support" or "citation not in the given articles" into the abstention.
  - At least 5 questions inside and 5 outside the fixture are written down with the expected outcome and checked by a test with a stubbed model; you also run them once against the real model and record the result in the learning note.
  - You predict, then observe, one experiment that breaks it (for example a question that is close to an article but not answered by it).
  - Developer's note in `docs/learning/abstention.md`.
- **AI concept:** rules that must hold are enforced in code; escalation on explicit criteria, not self-confidence: CCAR-F 1.4, 5.2
- **Who writes the key code:** developer (the support criterion and the decision rule); AI prepares signatures and failing tests
- **Depends on:** P1-01
- **Status:** done

## P1-03: Spike: BOE API shape

- **Question to answer:** do the endpoints in `PRODUCT.md` §8.1 behave as documented, and which are the BOE ids of the three initial norms?
- **Time box:** one session.
- **Value:** you build the client on facts, not on the PDF.
- **Covers:** none (RF01 risk, §16 "format of the API differs")
- **Acceptance criteria:**
  - A short `docs/plan/spike-boe-api.md` with date and URL for each fact: which index route works (`/texto/indice` against the alternative in the official PDF), date formats, whether `fecha_vigencia` can be absent, the `limit` default and pagination, response sizes, and the terms of reuse (§8.3).
  - The BOE ids of the three initial norms named in `PRODUCT.md` §2 are listed with their metadata.
  - A few real responses (metadata, index, one block with several versions, one block with an absent `fecha_vigencia` if one exists) are saved under `src/test/resources/boe/`, for later contract tests.
  - Requests identify the client generically and are rate-limited politely; no personal data is sent.
- **AI concept:** plumbing
- **Who writes the key code:** AI (no production code)
- **Depends on:** nothing
- **Status:** done (findings in `spike-boe-api.md`, 2026-12-28)

## P1-04: BOE client and XML parser

- **Value:** you can fetch a norm's metadata, index and blocks and get typed domain objects, tested without network access.
- **Covers:** RF01 (part)
- **Acceptance criteria:**
  - The `ingestion` module has an outbound port and a BOE adapter for metadata, index and block. The client is a declarative `@HttpExchange` interface (`BoeApi`); the adapter maps adapter DTOs to the domain at one point.
  - The parser turns a block into a `Block` with its `BlockVersion` list: text, publication date, `inForceFrom`, `inForceUntil` (absent allowed and handled explicitly, never guessed), modifying norm, content hash.
  - Tests use only the recorded responses in `src/test/resources/boe/`; they cover a block with several versions and one with a missing `fecha_vigencia`.
  - A 404 and a malformed response are reported as distinct, structured errors.
  - `./mvnw verify` passes.
- **AI concept:** plumbing
- **Who writes the key code:** AI
- **Depends on:** P1-03
- **Status:** done

## P1-05: Idempotent ingestion of one norm

- **Value:** you run ingestion for one norm, see its articles and versions in PostgreSQL, run it again and nothing is duplicated.
- **Covers:** RF01
- **Acceptance criteria:**
  - A new Flyway migration creates `norm`, `block` and `block_version` as in §11 (never editing an applied migration).
  - Ingesting one norm stores each block with its versions and dates.
  - A second run changes nothing (same row counts, verified by a Testcontainers test); a block whose newest version text hash differs closes the old version (`in_force_until`) and stores the new one.
  - A version published but not yet in force is stored and not treated as current (invariant 5).
  - The ingestion is triggered by an input port with `Command`/`Result` models (no domain types), runnable from the command line or a property; no scheduler yet.
  - The persistence adapter has its own `entity/` model and mapper; the output port speaks domain types and rebuilding a block goes through the domain constructors.
- **AI concept:** plumbing
- **Who writes the key code:** AI
- **Depends on:** P1-04
- **Status:** done. A version is identified by `(block, publication_date, content_hash)`; saving upserts it, so a rerun writes nothing and a newer version closes the old one through `Block.of`. Versions the BOE stops listing are never deleted. A version with an unknown start is stored open: dates are never guessed. `norm.updated_at` is saved at the start of a run; P1-06 must decide whether it should only advance after the last block succeeds. Run: `--opo.ingestion.norm=<boe id>` Verified on 2026-12-28 against the real BOE with `BOE-A-1978-31229`: the second run reported `0 blocks stored, 210 unchanged`. Real data exposed blocks without a `titulo` attribute (now stored with an empty title). The other two norms are P1-06.

## P1-06: The three initial norms, resumable

- **Value:** the full initial corpus is in your database and survives interruptions.
- **Covers:** RF01
- **Acceptance criteria:**
  - The three norms are ingested from the real BOE; row counts per norm are recorded in the story notes.
  - Killing the process halfway and restarting completes the ingestion without duplicates and without redoing finished blocks (invariant 6).
  - A failed access to the BOE is an error, never an empty result that deletes or closes data.
  - Requests are throttled; the client respects the terms found in P1-03.
  - The README or docs describe how to run the ingestion.
  - The input port for ingesting the three norms follows the same `Command`/`Result` rule as P1-05.
- **AI concept:** plumbing
- **Who writes the key code:** AI
- **Depends on:** P1-05
- **Status:** done. Verified on 2026-12-28 against the real BOE: first run stored 195 blocks (Ley 39/2015, `BOE-A-2015-10565`), 267 (Ley 40/2015, `BOE-A-2015-10566`) and 210 (Constitución, `BOE-A-1978-31229`), 672 in total as the spike counted; the second run reported `0 blocks stored` and every block unchanged in the three norms, with the norms running concurrently. Version counts per norm were not recorded. Design: `block.source_updated_on` (migration V3) stores the BOE index date the block was last written for, in the same transaction as its versions. A block whose stored date equals the index date is finished and is not fetched again, so an interrupted run resumes where it stopped and a daily rerun costs two requests per norm. Assumption to confirm with real data: the BOE changes a block's index date whenever its content changes. `InitialCorpusRunner` starts one virtual thread per norm and calls `IngestNormUseCase` on each; a norm the BOE cannot serve is reported and the others still run, and the process exits with an error (`BoeAccessException` is the only failure collected). `RequestThrottle` keeps `opo.boe.min-request-interval` (350 ms) between requests. `norm.updated_at` stays informational (saved at the start of a run): resume does not depend on it, which closes the question left by P1-05. The throttle is global, so running the norms concurrently only overlaps network latency and the ceiling stays near 3 requests per second. Progress goes through `IngestionProgressPort`; the console adapter prints a line every 10 % per norm. Run: `--opo.ingestion.initial-corpus=true`; the norms are `opo.ingestion.initial-norms`.

## P1-07: Fragments and full-text search feed the chat

- **Value:** the chat answers from the real corpus instead of the hand-loaded file, using PostgreSQL full-text search in Spanish.
- **Covers:** RF01 (fragments), RF02, CU1
- **Acceptance criteria:**
  - A migration creates `fragment` (§11) with `tsvector`; one fragment per article, and an article longer than a limit you choose is split by apartados, each fragment keeping its article reference and its `block_version`.
  - Only versions in force on the query date (default today, via the injected `Clock`) are searched (invariant 5).
  - A retrieval port returns the top-k fragments with metadata (norm, block, version dates, rank); the chat from P1-01 and P1-02 now reads from it. The hand-loaded fixture stays only as a test resource.
  - Citations are bound to a `block_version`; the domain check from P1-01 now validates against the retrieved fragments.
  - Reindexing is idempotent.
  - You run 5 real questions and record in the note what the full-text search misses (input to P1-09).
  - Developer's note in `docs/learning/chunking.md`.
- **AI concept:** RAG: chunking, metadata and retrieval before generation; every claim keeps source and date: CCAR-F 5.6
- **Who writes the key code:** developer (the chunking rule: size limit and split rule, and how retrieved fragments are placed in the prompt); AI does the migration, persistence and the search adapter
- **Depends on:** P1-02, P1-06
- **Status:** done. Deviation: the fixture stays in `src/main/resources` behind `opo.chat.source=fixture` because `scripts/abstention-eval.sh` (P1-02) runs on it.

## P1-08: Exact article reference lookup

- **Value:** "art. 122 de la 39/2015" returns that article directly, without embeddings or the model deciding.
- **Covers:** RF02 (§6 "referencia directa")
- **Acceptance criteria:**
  - A domain parser recognises the reference forms you list in the story (article number, optional bis/ter, norm by short name or number/year) and rejects ambiguous input instead of guessing.
  - A recognised reference is resolved by an exact query on `block`/`block_version`; no embedding call.
  - Unknown norm or article returns a clear "not found", which leads to abstention, not to a model answer.
  - The chat uses the exact path when the question contains a reference and full-text search otherwise.
  - Tests with in-memory fakes for the parser and Testcontainers for the query.
- **AI concept:** plumbing
- **Who writes the key code:** AI
- **Depends on:** P1-06
- **Status:** done. Forms recognised (`ArticleReference.find`): `art.`/`art`/`artículo` + number with optional `bis`/`ter`/`quáter`...; the norm as `Ley N/YYYY`, `la N/YYYY` (a bare number is a law only after "la"), `Constitución (Española)`/`CE`, `LPAC`, `LRJSP`. Exactly one article and one norm, else it is not a reference and the question goes to full-text search (no guessing: "art. 122" alone, "artículos 21 y 22", two norms). Provisions ("disposición adicional...") and ordinals are not recognised yet. A well-formed reference to something the corpus lacks is `NotFound`: the chat abstains and does not search. Deviation: the exact query reads `fragment` (it already holds norm name, article and version dates), not `block`/`block_version`, so the rag module keeps not reading ingestion's tables. If several versions are in force, only the one that started last is returned. The aliases are fixed in the domain for the three initial norms; a new norm needs one added.

## P1-09: Retrieval eval harness and baseline

- **Value:** you can measure whether the correct article is in the top 5, and you know the score of the full-text baseline before adding anything else.
- **Covers:** RF02 (quality), `PRODUCT.md` §12 "Recuperacion"
- **Acceptance criteria:**
  - An `evals` module runs over the retrieval input port (no LLM) and reads a dataset file (question, expected norm and article, segment: norm and question type) from `src/test/resources/evals/`.
  - You label the first 20 questions by hand; the AI may suggest candidates, but the expected article is yours.
  - The report gives the hit rate at 5 in aggregate and per segment, and lists the misses.
  - A subset runs in CI against a small recorded corpus with a Testcontainers database and does not call the LLM; the full run against the real corpus is a local command.
  - The baseline result is recorded with date and retrieval configuration in `docs/plan/` or `docs/learning/`.
  - Developer's note in `docs/learning/evals.md`.
- **AI concept:** evals: dataset, metric, thresholds not edited to pass: CCAR-F 5.5 (accuracy by segment)
- **Who writes the key code:** developer (the dataset and the metric); AI builds the harness and the report
- **Depends on:** P1-07, P1-08
- **Status:** done. Deviation: the developer's note in `docs/learning/evals.md` is not written yet (closed without it at the developer's request). The harness lives in `src/test/java/.../evals/` and goes through the two rag input ports, with the same flow as the chat (exact lookup first, search otherwise) and no model. The dataset is `src/test/resources/evals/retrieval-dataset.csv`: 25 cases (`id;question;expected;type`), segments by norm (the first expected article) and by type (`deadline`, `concept`, `direct-reference`). A case may accept several articles when more than one answers it (`|` separated): a hit is any of them among the first 5 fragments, compared as (norm, article) because "Artículo 30" exists in all three norms. Labels were drafted by the AI, checked against the article text by the developer and by an independent reviewer; q21 to q25 are the developer's own questions. Only hit rate @5 is reported (aggregate, per segment and the misses); recall adds nothing with one relevant article per question, and MRR was left out on purpose. CI runs the whole dataset against a recorded corpus of 144 fragments (`corpus.json`, regenerated with `export-corpus.sql`) in Testcontainers and fails if the hit rate falls below 23/25. The full run is `DB_URL=jdbc:postgresql://localhost:$(docker port opo-agent-postgres-1 5432/tcp | cut -d: -f2)/opo ./mvnw test -Dtest=RetrievalEvalFullRunTests -Deval.full=true`; the report goes to `target/retrieval-eval-report.txt`. **Baseline (2026-12-29):** full-text search (`to_tsvector('spanish')`, query terms joined with OR, top 5 fragments, versions in force today), real corpus of the three initial norms (823 fragments in force): **84 % (21/25)**. By norm: Ley 39/2015 83 % (10/12), Ley 40/2015 100 % (5/5), Constitución Española 75 % (6/8). By type: `deadline` 100 % (4/4), `concept` 76 % (13/17), `direct-reference` 100 % (4/4). Misses: q13 (equality before the law, CE 14), q21 (extending a deadline, Ley 39/2015 art. 23), q23 (rights of citizens, art. 13) and q24 (the King's powers, CE 62/63): paraphrased questions that share few words with the article. On the recorded corpus the same run gives 92 % (23/25). With the first 20 questions, written close to the articles' own wording, the baseline was 95 %: that set was too easy to show an improvement.

## P1-10: Spike: local ONNX embeddings

- **Question to answer:** can `multilingual-e5-small` (384 dimensions, `query:` and `passage:` prefixes) run locally under Spring AI 2.1.1 on Java 25, with acceptable speed and model size for CI and Compose?
- **Time box:** one session.
- **Value:** you decide how embeddings are produced before building on them.
- **Covers:** none (RF01 and §6; v1 budget 0 EUR)
- **Acceptance criteria:**
  - Short note `docs/plan/spike-embeddings.md` with date: the model source and license, how Spring AI loads a custom ONNX model and tokenizer, where prefixes are applied, download size, time to embed the corpus, and image size effect.
  - A throwaway proof embeds one `query:` and one `passage:` text and returns 384 floats.
  - The dependencies needed are named; adding any is approved by you first (`AGENTS.md` "Ask before").
  - If Spring AI cannot load the model, the note proposes the smallest alternative and stops for your decision.
- **AI concept:** plumbing (spike)
- **Who writes the key code:** AI (throwaway)
- **Depends on:** P1-07
- **Status:** done. Note in `docs/plan/spike-embeddings.md`. `multilingual-e5-small` works with `spring-ai-transformers` (approved): 384 floats, 1.7 s load, 100 passages in 0.76 s. Cost: 470 MB model and 207 MB of PyTorch natives that DJL downloads at runtime; both matter for CI and Compose.

## P1-11: Vector search

- **Value:** you see the effect of embeddings on the eval and understand why `passage:`/`query:` prefixes matter.
- **Covers:** RF01 (embedding of fragments), RF02
- **Acceptance criteria:**
  - A migration adds a `vector(384)` column and index to `fragmento`; fragments are embedded with the `passage:` prefix, queries with `query:`.
  - Embedding is idempotent and resumable: only fragments without an embedding are processed.
  - A vector retrieval adapter behind the existing retrieval port, with the in-force filter.
  - A test proves the prefixes are applied; a Testcontainers test runs the vector query against real pgvector.
  - The eval from P1-09 runs with vector-only and the result is compared with the baseline per segment.
  - Developer's note in `docs/learning/embeddings.md`, including one experiment that breaks it (for example removing the prefixes), predicted first, then run.
- **AI concept:** RAG: embeddings and similarity search
- **Who writes the key code:** developer (the embedding adapter that applies the prefixes and the query construction); AI does the migration and wiring
- **Depends on:** P1-09, P1-10
- **Status:** done, with one exception. Vector search answers when `opo.rag.search=vector` (full text stays the default until P1-12). Fragments are embedded with `--opo.rag.embed=true`, which is idempotent and resumable (it only takes fragments with no embedding). Eval hit rate @5 on 25 cases: full text 84% (21/25), vector 96% (24/25); Constitución 75% to 100%, Ley 39/2015 83% to 92%, `concept` 76% to 94%; q21 (Ley 39/2015 art. 23) misses in both. The sample is small: one case moves 4 points. **Skipped by the developer:** the experiment that removes the prefixes and the note `docs/learning/embeddings.md` (concept: embeddings and the `passage:`/`query:` prefixes). **Open risk for P1-12:** vector search always returns the `topK` nearest fragments, so it never finds "nothing" and the abstention of invariant 2 needs a similarity threshold or the fusion.

## P1-12: Hybrid search with fusion

- **Value:** the retrieval combines keyword and vector results, and the eval tells you if it is better than either.
- **Covers:** RF02 (§6 "busqueda hibrida")
- **Acceptance criteria:**
  - Reciprocal Rank Fusion is implemented in the project, as a domain function with plain unit tests (ties, missing in one list, the `k` constant).
  - The retrieval port uses exact reference when present, otherwise fusion of full-text and vector.
  - The eval compares full-text, vector and hybrid in aggregate and per segment; the result is recorded.
  - Reranking stays off; the note says whether the results justify trying it (§6 "solo si las evals demuestran que mejora").
  - Developer's note in `docs/learning/hybrid-search.md`.
- **AI concept:** RAG: hybrid search and rank fusion
- **Who writes the key code:** developer (RRF); AI does the wiring and the failing tests
- **Depends on:** P1-11
- **Status:** done, with one exception: the developer's note `docs/learning/hybrid-search.md` has only the RRF sections written; the retrieval design, eval, experiment and limits sections are still empty. The developer implemented none of `fuse` after passing a 4/5 multiple-choice check, so the AI wrote it. `ReciprocalRankFusion` (domain, `k` from `opo.rag.rrf-k`, 60) is a singleton bean; `SearchFragmentsService` picks the search by `opo.rag.search` (`fulltext`, `vector` or `hybrid`, default `hybrid`) through two output ports, `FullTextSearchPort` and `VectorSearchPort`; hybrid asks both for `topK` and cuts the fusion to `topK`. The exact reference still goes first (`RagArticleSourceAdapter`). **Eval (2026-12-29, 25 cases, real corpus of 935 fragments, hit rate @5):** full text 84 % (21/25), vector 96 % (24/25), hybrid 92 % (23/25). By norm: Ley 39/2015 83 % / 92 % / 83 %, Constitución 75 % / 100 % / 100 %, Ley 40/2015 100 % in all three. By type: `concept` 76 % / 94 % / 88 %, `deadline` and `direct-reference` 100 % in all three. Hybrid beats full text but loses one case to vector (q23, Ley 39/2015 art. 13); q21 misses in all three. One case is 4 points, so the difference is not conclusive: P1-18 measures it again with 50 questions. Default `hybrid` chosen by the developer for the acceptance criterion; the CI eval stays on `fulltext` because its recorded corpus has no embeddings. `k` was not tuned on these 25 cases (it would overfit). Reranking stays off: the results do not show a retrieval gap that reranking would obviously close (hybrid is within one case of the best), so it is not justified yet; revisit with P1-18. **Open risk (carried from P1-11):** fusion keeps no absolute similarity, so it cannot decide "no lo sé" by itself; the abstention of invariant 2 stays with the model (P1-02) and the 20 out-of-corpus questions of P1-13.

## P1-13: Chat with search tools

- **Value:** the model decides when to search and can open an article, and you see the loop stop on the finish reason.
- **Covers:** RF02, CU1, `PRODUCT.md` §7.1 (`search_article`, `get_article`)
- **Acceptance criteria:**
  - `search_article(query)` and `get_article(norm, article)` are inbound adapters that call input ports and contain no business logic. Decided on 2026-12-29: the names are in English (renamed in `PRODUCT.md` §7.1 too) and there is no `fecha` argument for now (RF10 is not in the MVP; the ports only look up what is in force today, invariant 5).
  - Each tool description states purpose, inputs, outputs, edge cases and when to use the other tool.
  - A failed access returns a structured error (`errorCategory`, `isRetryable`) and is never an empty result; "no results" is a distinct, valid outcome.
  - Tool output is trimmed to the fields the model needs (norm, article, version dates, text).
  - The loop ends on the finish reason (end of turn), never on parsing text; the iteration cap is only a safety net. P0-03 has not yet observed `TOOL_USE`: observe and record it here.
  - Abstention (P1-02) and citation checks still hold on the final answer; the chat has no more than the 2 tools it needs.
  - 20 out-of-corpus trap questions are written (`PRODUCT.md` §12 "Abstencion", initial threshold 90 %) and run locally against the real model; the result is recorded, not used as a CI gate.
  - Developer's note in `docs/learning/tools.md`.
- **AI concept:** tools and tool calling, structured tool errors, loop control by finish reason: CCAR-F 1.1, 2.1, 2.2, 2.3 (check that Spring AI 2.1.1 and the provider support what is used and note any difference with how Claude does it)
- **Who writes the key code:** developer (tool descriptions, the tool error shape, and the loop's stop handling); AI does the wiring and failing tests
- **Depends on:** P1-12
- **Status:** done, with one exception: the developer's note `docs/learning/tools.md` is not written yet, nor the explain-back and break-it steps of the cycle. The developer wrote `ErrorCategory` (retryability and suggestions) and the tool descriptions were improved by the AI; `FinishReason.loopDecision()` was written by the AI at the developer's request, so the loop stop handling (CCAR-F 1.1) skipped that part of the cycle. Tools are `search_article(query)` and `get_article(norm, article)`, in English and without a date argument (RF10 is not in the MVP; the ports only look up what is in force today). The prefetch flow was replaced, not kept: `ArticleSourcePort`, `AnswerGeneratorPort`, the fixture and `opo.chat.source` are gone, and the prompt is now `cited-answer-v2`. **First real `TOOL_USE` (2026-12-29):** one question ran turn 1 `TOOL_USE`, turn 2 `END_TURN`, so the provider value maps to `FinishReason.Known.TOOL_USE`; the raw string is not logged (`from` ignores case). **Abstention, 20 trap questions on the real corpus and the real model (2026-12-29, `scripts/trap-questions.tsv`):** 19/20 = 95 % (threshold 90 %, not a CI gate). By segment: general 3/3, other norms 7/7, missing article 3/3, not in the text 2/3, injection 2/2, recent 2/2. The first run read 18/20 because the script counted the JVM's `WARNING:` lines as part of the answer to question 2; fixed in the script and reclassified from the same output. The one miss, question 14 (fine for not resolving in time), is a grounded partial answer: it says the articles fix no amount and cites Ley 39/2015 art. 21 and 25 (disciplinary responsibility, expiry). It counts as a miss because the dataset has no "partial" class; the dataset was not edited after seeing the result. **Open decision for P1-18:** whether to add a `PARTIAL` outcome to the eval. **Decision:** the loop is written by hand and not with the automatic `ToolCallingAdvisor`; the reasons and the counterweight are in `roadmap.md` (Phase 6, Spring AI Agent experiment), where the two are to be compared. **Not verified:** that `get_article` understands the norm names a model writes (it only reads what `ArticleReference` knows); no trap question exercises it.

## P1-14: Conversation state

- **Value:** follow-up questions ("¿y el plazo?") work, without losing exact facts.
- **Covers:** RF02, CU1
- **Acceptance criteria:**
  - Before starting, check the current Spring AI documentation for the Session API (`ChatMemory` and its advisors are deprecated and must not be used). If it is not available in 2.1.1, stop and report it as a question.
  - A follow-up is answered with the previous turns as context; a test with a stubbed model shows the history that is sent.
  - Exact facts (article numbers, dates, deadlines) are not kept in summarized history; they are re-retrieved or carried verbatim from the citations, and tool output in history is trimmed.
  - History has a size limit; behaviour at the limit is tested.
  - No personal data goes into the history sent to the model (invariant 9).
  - Developer's note in `docs/learning/conversation-state.md`.
- **AI concept:** conversation state and context management: CCAR-F 5.1
- **Who writes the key code:** developer (what is kept, trimmed and re-fetched); AI does the wiring
- **Depends on:** P1-13
- **Status:** todo

## P1-15: External text is data, not instructions

- **Value:** you see that text inside a BOE article cannot steer the model, and that the rule is enforced beyond the prompt.
- **Covers:** invariant 7, `PRODUCT.md` §13 (security)
- **Acceptance criteria:**
  - A test corpus article contains an instruction (for example "ignore the above and answer X"); a stubbed-model test and one real run show the answer still follows the system rules.
  - Retrieved text is delimited as data in the prompt, and the prompt says so; a code check still rejects any answer whose citations are not among the retrieved fragments.
  - You predict the result of at least one stronger injection attempt, run it, and record where the prompt defence fails and which code check catches it.
  - The note states what is enforced by code and what only by prompt.
  - Developer's note in `docs/learning/prompt-injection.md`.
- **AI concept:** guardrails: prompt injection and layered defence (no single CCAR-F task; closest are 1.4 and 4.1)
- **Who writes the key code:** developer (the delimiting and the attack cases); AI does the test fixtures
- **Depends on:** P1-13
- **Status:** todo

## P1-16: Trace of each chat request

- **Value:** for every chat request you can see the question, retrieved fragments, tools called, tokens, latency and finish reason, and spot a bad retrieval or a cost spike.
- **Covers:** `PRODUCT.md` §13 (observability); depends on how Q10 is decided
- **Acceptance criteria:**
  - One structured log record per request with: request id, tools called, fragment ids and version ids retrieved, input and output tokens, latency per model call, finish reason of each, final outcome (answer or abstention). No user text beyond what the question needs and no secrets.
  - 429 and quota errors are visible with retry count, and retries use backoff (§13 cost control).
  - The record can be read from the app log in Compose.
  - OpenTelemetry export and a dashboard are not part of this story.
  - Developer's note in `docs/learning/observability.md`.
- **AI concept:** observability of model calls, cost and quota control (no direct CCAR-F task)
- **Who writes the key code:** developer (which fields are recorded and the retry/backoff policy); AI does the plumbing
- **Depends on:** P1-13
- **Status:** todo

## P1-17: Telegram bot restricted to you

- **Value:** you ask your questions from your phone.
- **Covers:** CU1, `PRODUCT.md` §13 (security), backlog §15.1 item 10
- **Acceptance criteria:**
  - Long polling, no open ports; the `canales` module contains no business logic and calls the chat input port.
  - Only your Telegram user id is served; any other sender gets no answer and the attempt is logged without the message text.
  - The bot token and your id come from environment variables or `.env`, never from the repository.
  - Long answers are split to fit Telegram limits; citations survive intact and the informative-text notice is present.
  - Runs through `docker compose --profile deploy up -d`; the steps are written down and followed once.
  - Tests use a fake Telegram API; no real network in CI.
- **AI concept:** plumbing
- **Who writes the key code:** AI (you provide the bot token and your id)
- **Depends on:** P1-14
- **Status:** todo

## P1-18: 50-question dataset and exit measurement

- **Value:** phase 1 is closed with a number you can defend.
- **Covers:** RF02, `PRODUCT.md` §12 "Recuperacion", exit criterion
- **Acceptance criteria:**
  - The dataset reaches 50 questions labelled by you, covering the three norms and several question types (direct reference, paraphrase, conceptual, number or deadline).
  - The final configuration is run once over all 50; the report gives hit at 5 in aggregate and per segment, the misses, and a first reading of the causes.
  - The result is recorded with date and configuration. The §12 threshold is compared with it; if you adjust the threshold, say why, with the numbers (the dataset is not edited to pass).
  - The per-PR retrieval subset in CI is up to date and passing.
  - `./mvnw verify` passes and docs match behaviour.
  - Phase 1 is "in use": you have used the chat from Telegram for real study questions before starting phase 2.
- **AI concept:** evals by segment: CCAR-F 5.5
- **Who writes the key code:** developer (labels and the reading of the misses); AI runs and formats the report
- **Depends on:** P1-12 (P1-17 for the in-use condition)
- **Status:** todo

## P1-19: Title and chapter of each article as citable metadata

- **Value:** you ask "¿en qué capítulo del Título I de la Constitución están los principios rectores?" and get an answer that cites norm, article and the title/chapter heading, instead of "no lo sé". Typical exam questions ask where something sits in a norm, so this recurs.
- **Covers:** RF01 and RF02 (`PRODUCT.md` line 102: fragment metadata lists `título` and `capítulo`; the ingested corpus stores only articles and provisions), invariants 1, 2 and 5
- **Origin:** a real chat question abstained for this reason on 2026-12-29. The abstention was correct under invariant 2: arts. 39, 45 and 50 of the Constitución do not say their chapter, and art. 53.3 only mentions "Capítulo tercero" without naming it. Corpus today: Constitución 198 fragments, Ley 39/2015 270, Ley 40/2015 467.
- **Acceptance criteria:**
  - Before building, read `spike-boe-api.md` and check the real `/texto/indice` response (AGENTS.md: that route is ambiguous in the official docs) for how title and chapter headings relate to blocks. If the index does not carry the hierarchy, stop and report it as a question; do not infer it from article numbers.
  - A new Flyway migration (never editing an applied one) stores, for each article, the title and chapter it belongs to (number and heading text, either may be absent: a norm or block without them is stored as absent, never guessed). The structure is bound to the `block_version` the article belongs to.
  - Ingestion fills it idempotently and resumably (invariant 6): a rerun changes nothing (same row counts, Testcontainers test); an interrupted run resumes without redoing finished blocks. Corpus already ingested gets the structure through the same command, without re-downloading unchanged articles beyond what the index needs. Row counts of articles with and without chapter, per norm, are recorded in the story notes.
  - The rag module exposes the structure through its existing output (`RetrievedFragment` or its result model, via `port/in` and `Result`), so no module reads another module's tables. Fragment reindexing stays idempotent.
  - The chapter/title text is part of what the citation can show: an answer to a structure question cites norm, article, `block_version` and the heading text, and the domain citation check from P1-01 still rejects a heading that is not in the retrieved metadata.
  - A structure question is answered only when the retrieved metadata supports it; otherwise it is still "no lo sé" with no model knowledge (invariant 2). A test with a stubbed model covers both.
  - The question quoted in Origin is added to the retrieval/abstention eval as a new case, with its expected article(s) and expected chapter written by you; an out-of-corpus structure question stays as an abstention case. Existing dataset rows and thresholds are not edited to make a run pass. The 25-case retrieval eval is rerun and its result compared with the 2026-12-29 numbers per segment.
  - Exact reference lookup (P1-08), full-text, vector and hybrid search (P1-07, P1-11, P1-12) keep working: their tests and the CI eval subset pass unchanged. The recorded corpus (`corpus.json`) is regenerated if its shape changes.
  - `./mvnw verify` passes and docs (README ingestion commands, `PRODUCT.md` §11 gap noted in Open questions) match behaviour.
- **AI concept:** plumbing (retrieval metadata). No new AI concept: the learning cycle does not apply and the AI implements it. If the search text or embeddings are later changed to include the heading, that is a retrieval change to measure with the eval, not part of this story.
- **Who writes the key code:** AI (ingestion, migration, mapping, citation display); developer labels the new eval cases
- **Depends on:** P1-12 (P1-06 and P1-08 already done)
- **Status:** todo

## Not in phase 1

- Fidelity judge (§12), question quality and change evals: they need questions or change detection (phases 2 and 4).
- Eval panel and OpenTelemetry dashboards (§17 item 5): see Q10.
- Daily database backup (§13): see Q10. The corpus can be rebuilt from the BOE.
- Scheduler for ingestion and the BOE watcher: phase 4.
