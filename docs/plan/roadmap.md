# Roadmap

Source: `PRODUCT.md` §15. MVP = phases 0, 1, 2. A phase does not start until the previous one is in use.

No calendar dates: weekly hours are not known yet (see open questions).

| Phase | Goal | Covers | Exit criterion | Status |
|---|---|---|---|---|
| 0. Base | Repo, CI, Compose, LLM connection | Enabling work | A deployed app answers "hola" | done ([phase-0.md](phase-0.md)) |
| 1. Corpus and chat | Ask questions and get cited answers | RF01, RF02, CU1 | Retrieval measured over 50 questions | todo (detailed in [phase-1.md](phase-1.md)) |
| 2. Questions | Take verified tests | RF03-RF06, CU2 | Full test from Telegram | todo |
| 3. Memory | Review failed questions | RF07, CU4 | Daily review session | todo |
| 4. Watch | React to BOE changes | RF08-RF10, CU5, CU6 | A simulated change retires the right questions | todo |
| 5. MCP | Use it from other clients | RF12, RF13, CU8 | Usable from an external client | todo |
| 6. Extras | Optional | RF11, RF14, CU7, Spring AI Agent | As desired | todo |

## Epics for later phases

- Phase 1: thin cited chat over a few hand-loaded articles (first, so learning does not wait for ingestion)
- Phase 1: BOE client and XML parser, idempotent ingestion of the three initial norms
- Phase 1: local embeddings, exact, vector and text search with fusion
- Phase 1: chat with citations and abstention, restricted Telegram bot
- Phase 1: 50-question dataset and retrieval eval
- Phase 1: title and chapter of each article as citable metadata (P1-19, added 2026-12-29)
- Phase 2: question generation and code checks
- Phase 2: independent verifier and retries
- Phase 2: tests, grading and question flagging
- Phase 3: spaced repetition
- Phase 4: change audit, BOE watcher, query on a date
- Phase 5: MCP server, MCP calendar client with confirmation
- Phase 6: study plan, oral mock exam, Spring AI Agent experiment
  - Input for the Spring AI Agent experiment (from P1-13): the chat loop is written by hand (`AnthropicAnswerResearcherAdapter`) instead of using the automatic `ToolCallingAdvisor`. Reasons: P1-13 asked to see the loop stop on the finish reason and to observe `TOOL_USE`; the advisor decides with `hasToolCalls()` and hides each turn; its builder in Spring AI 2.1.1 exposes no iteration cap; and P1-16 needs every model call to pass through our code. Counterweight: it was not strictly necessary, since the advisor plus a check of the final finish reason would take almost the same decisions with less code, and the manual loop depends on `ToolCallingManager`, which changes between Spring AI versions. The experiment should replace the manual loop with the automatic one, keep `AnthropicAnswerResearcherAdapterTests` as the contract, and compare code size, failure messages and what each approach lets us observe.

`PRODUCT.md` §3 also lists CU3 (timed mock exam), which no phase or RF covers (see open questions).

## Open questions

| # | Question | Blocks |
|---|---|---|
| Q1 | How many hours per week will you dedicate? | No story; blocks any date estimate |
| Q2 | Is there a GitHub repository, or should one be created (public or private)? | P0-01 (CI) |
| Q3 | What base Java package? | P0-01 |
| Q4 | LLM provider and model (§18) | P0-03, P0-05 |
| Q5 | Which channel answers "hola" in phase 0? The Telegram bot is listed in the §15.1 backlog after the chat, and web UI is undecided. Proposal: a startup smoke call whose reply is read in the app log (no open ports, no new channel). **Decided 2026-12-23: accepted for now.** | P0-03, P0-05 |
| Q6 | Deployment target (§18): home mini PC with Tailscale, or Oracle Always Free. **Deferred 2026-12-23:** phase 0 runs on Docker Compose locally. Leaning to the home mini PC (0 €, long polling needs no open ports); Oracle Always Free limits were reported halved in 2026 and idle instances may be reclaimed, so re-check before choosing it. Needs: does a machine that can stay on 24/7 exist, and its CPU architecture. | Nothing in phase 0 |
| Q7 | Is a manual `docker compose` deploy enough, or does "CI/CD" (§10.1) require automated deployment in phase 0? **Decided 2026-12-23:** manual Compose is enough. | Nothing |
| Q8 | Exam and syllabus (§18). The three common laws (§2) are enough to start. | Nothing in phase 0 or phase 1 ingestion |
| Q9 | Web UI besides Telegram (§18). §2.2 already mentions "a minimal web". | Nothing in phase 0 |
| Q10 | §12, §13 and §17 require evals, traces and a daily database backup, but §15 assigns no phase to traces, the eval panel or backups. **Proposed 2026-12-23, pending your confirmation:** retrieval eval in phase 1 (P1-09, P1-18); a request trace log in phase 1 (P1-16); daily database backup as the first story of phase 2, because questions, answers and flags are the first data that cannot be rebuilt from the BOE; eval panel and OpenTelemetry dashboard in phase 6 unless you want them earlier for the demo. | P1-16 only (it can be dropped or moved) |
| Q12 | Which channel does the chat use before the Telegram bot (P1-17)? Proposal: a console adapter reading stdin, like the phase 0 smoke runner, with no open ports. A REST endpoint is the alternative but adds an inbound surface and may drift toward the undecided web UI (§18). **Decided 2026-12-23:** console adapter. | P1-01 |
| Q13 | Telegram bot token and your Telegram user id: do you have them (create the bot with BotFather)? | P1-17 only |
| Q14 | Module placement: phase 0 created a `tutor` module, which is not in the `AGENTS.md` module list. Proposal: the chat stays in `tutor`; ingestion goes in `ingestion`, retrieval in `rag`, the dataset harness in `evals`. A `rag` to `tutor` dependency goes through ports. Confirm or rename. | Nothing, but decide before P1-05 |
| Q15 | The 90 % retrieval threshold (§12) is a proposal. Is phase 1 closed when the measurement is recorded (planned), or only when the threshold is met? | P1-18 |
| Q16 | `PRODUCT.md` line 102 lists `título` and `capítulo` as fragment metadata, but §11 and the ingested corpus store no title or chapter. Resolved by P1-19 (story added 2026-12-29); confirm it belongs in phase 1 before P1-18's final run. | P1-19 placement only |
| Q11 | CU3 (timed mock exam with penalty) has no RF and no phase. | Nothing in phase 0; decide before detailing phase 2 |
