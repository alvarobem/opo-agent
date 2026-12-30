# Phase 0: Base

**Exit criterion:** a deployed app answers "hola" (`PRODUCT.md` §15).

Phase 0 covers no RF or CU; it enables all of them. Stories are in execution order. Question numbers (Q) refer to [roadmap.md](roadmap.md).

| Order | ID | Title | Depends on | Blocked by | Status |
|---|---|---|---|---|---|
| 1 | P0-01 | Walking skeleton with CI | - | Q2, Q3 | done |
| 2 | P0-02 | Spike: LLM provider | - | - | done |
| 3 | P0-03 | First model call: "hola" | P0-01, P0-02 | Q4, Q5 | done |
| 4 | P0-04 | PostgreSQL with pgvector in Compose | P0-01 | - | done |
| 5 | P0-05 | "Hola" through Docker Compose | P0-03, P0-04 | - | done |

P0-04 does not depend on any open decision: do it while Q4 or Q5 is pending.

## Open decisions from `PRODUCT.md` §18

| Decision | Blocks in phase 0 |
|---|---|
| LLM provider and model | P0-03, and P0-05 through it. P0-02 gathers the facts to decide |
| Deployment target | Nothing: deferred (Q6), phase 0 runs on Docker Compose locally |
| Exam and syllabus | Nothing |
| Web UI | Nothing, unless you want "hola" to be answered through the web (Q5) |

## P0-01: Walking skeleton with CI

- **Value:** you can build, test and run the app, and every push is checked.
- **Covers:** none (backlog §15.1 item 1)
- **Acceptance criteria:**
  - The folder is a git repository with a remote on GitHub.
  - JDK 25 is installed (the machine currently has Java 21) and the build requires it.
  - `./mvnw verify` passes with Spring Boot 4.2.x and the Spring AI 2.1.1+ BOM, with no per-dependency version pins.
  - The application starts locally without database or API key.
  - ArchUnit tests enforce the `AGENTS.md` dependency rules; a deliberate violation makes the build fail (rules must tolerate packages that are still empty).
  - A GitHub Actions workflow runs `./mvnw verify` on push and pull request, and one run is green.
- **AI concept:** plumbing
- **Who writes the key code:** AI
- **Depends on:** nothing
- **Status:** done

## P0-02: Spike: LLM provider

- **Question to answer:** which free-tier provider and model (starting with Groq and Mistral, per §10.1) should v1 use?
- **Time box:** one session.
- **Value:** you choose the provider with current facts.
- **Covers:** none (§13 cost and privacy, §16 quota risk)
- **Acceptance criteria:**
  - A short comparison in `docs/plan/spike-llm-provider.md` with source and date for each fact: quotas and rate limits, terms of use (including EEA users and use of submitted data), and support through Spring AI 2.1.1 for tool calling, structured output, finish reason and token usage.
  - Differences from how Claude does the same are noted.
  - The developer records the decision. Gemini's paid-service condition for EEA users (§10.1) is taken into account.
- **AI concept:** cost, quotas and rate limits of model calls (no direct CCAR-F task)
- **Who writes the key code:** no production code; AI gathers facts, developer decides
- **Depends on:** nothing
- **Status:** done (decision: Claude Haiku 5.5, recorded in `spike-llm-provider.md`)

## P0-03: First model call: "hola"

- **Value:** you run the app locally, see a real model reply, and know what a call returns and costs.
- **Covers:** none (§10 LLM provider, phase 0 "LLM connection")
- **Acceptance criteria:**
  - Running locally with the API key in an environment variable, the model's reply to "hola" is visible through the channel chosen in Q5.
  - Finish reason, input and output tokens, and latency of the call are visible.
  - Provider and model are changed by configuration only (another provider may also need its starter dependency; record what P0-02 found).
  - `./mvnw verify` passes with a stubbed model and no API key; CI never calls a real LLM.
  - No secret is in the repository and no personal data is sent.
  - Developer's note in `docs/learning/model-call.md`.
- **AI concept:** anatomy of a model call, with finish reason as the basis of loop control: CCAR-F 1.1
- **Who writes the key code:** developer (the model call and reading its metadata); AI does wiring and the failing test
- **Depends on:** P0-01, P0-02
- **Status:** done. Q5 decided: a startup smoke call logs the reply (`opo.smoke.hola.enabled=true`). Verified on 2026-12-23 against `claude-haiku-5-5`: `END_TURN` and `MAX_TOKENS` (with `max-tokens=5`) map to known reasons; `TOOL_USE` and `REFUSAL` are not yet observed. To switch provider: replace the `spring-ai-starter-model-anthropic` dependency with the provider's starter and set its `spring.ai.<provider>.*` properties; the port and the use case do not change, only the adapter's finish reason mapping may need new values. The smoke runner, its use case and the model-call port were removed in the architecture cleanup (2026-12-30); the chat console replaces them.

## P0-04: PostgreSQL with pgvector in Compose

- **Value:** you start the app and its database with one command.
- **Covers:** none (backlog §15.1 item 2; prepares RF01)
- **Acceptance criteria:**
  - `docker compose up -d` starts two services, `app` and `postgres` (§14), and the app log shows a successful connection.
  - Flyway applies a first migration that enables pgvector; restarting does not re-apply it.
  - A Testcontainers test against real pgvector passes locally and in CI.
  - Database data survives a container restart.
  - Credentials come from the environment, not from the repository.
- **AI concept:** plumbing
- **Who writes the key code:** AI
- **Depends on:** P0-01
- **Status:** done

## P0-05: "Hola" through Docker Compose

- **Value:** the whole stack runs from containers with one command; phase 0 is closed.
- **Covers:** none (§14)
- **Scope decision (2026-12-23):** there is no remote target yet. "Deployed" means `docker compose` on the developer's machine. The remote target (Q6) is deferred and no remote deploy work belongs to phase 0.
- **Acceptance criteria:**
  - `docker compose --profile deploy up -d` runs `app` and `postgres` from a clean state.
  - The containerized app answers "hola" from the real model through the channel chosen in Q5 (the app log).
  - Secrets come from `.env`, not from the repository or the image.
  - The services come back after the container runtime restarts.
  - The steps are written down and have been followed once from a clean state.
- **AI concept:** plumbing
- **Who writes the key code:** AI (developer provides access to the target and the secrets)
- **Depends on:** P0-03, P0-04
- **Status:** done (closed 2026-12-23 with local Compose; remote target deferred, see Q6)
