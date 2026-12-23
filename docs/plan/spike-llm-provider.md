# Spike: LLM provider (P0-02)

Gathered on 2026-12-23. Every fact lists its source. "Unverified" means I could not read it on an official page; do not decide on it without checking.

## Findings that change the plan

1. **Mistral "Free mode" no longer includes API usage.** Keys created on Free mode fail model requests with HTTP 402 (code 2314) until pay-as-you-go prepaid credits or a paid plan is enabled. This contradicts `PRODUCT.md` §10.1 ("start with a free tier, Groq or Mistral") and the v1 budget of 0 EUR. Source: https://docs.mistral.ai/deployment/ai-studio/tier (2026-12-23; page shows only "© 2026 Mistral AI").
2. **Groq's free-plan table is not clearly labelled.** The page requested with `?tab=free` says the limits shown are "the base limits for the Developer plan". Treat the numbers below as possibly Developer-plan limits and confirm in the console at `/settings/limits`. Source: https://console.groq.com/docs/rate-limits?tab=free (no date on the page).

## Quotas and rate limits

| | Groq | Mistral |
|---|---|---|
| Free API access | Yes (see caveat above) | No: Free mode has no API usage; needs prepaid credits |
| Limits as listed | `openai/gpt-oss-120b` and `-20b`, `qwen/qwen3.8-27b`: 10 RPM, 100 RPD, 8K TPM, 200K TPD | No numbers published; "see the Admin Panel" |
| Scope | Per model, per organization | Per organization |

Sources: Groq rate limits page above; Mistral tier page above. Third-party sites quote other numbers for both; I did not use them.

Implication for this app: 100 requests per day on Groq is the binding limit. Generating, verifying and retrying questions (generator + verifier + up to 2 retries) can use 3 to 4 calls per question, so a nightly batch is limited to a few dozen questions. This is an estimate from the listed limits, not a measurement.

## Terms and data

| | Groq | Mistral |
|---|---|---|
| Training on submitted data | Not permitted by default: "Groq is not permitted to use Inputs or Outputs for training or fine-tuning" (Services Agreement 4.2) | Free mode: "we may use your data (input and output) to train" the models; opt-out is available per the help article |
| Retention | No retention for inference by default; if logs are kept, up to 30 days; Zero Data Retention is opt-in | Not read |
| EEA/EU users | No restriction found. Contracting entity for EEA customers is Groq UK Limited. Customer data stored in the US | Not retrieved: the Experiment-plan article returned 404 |
| Offering an app to third parties | Allowed through "Customer Applications" (3.1); no resale of the services (6.3(c)) | Not read |

Sources: https://console.groq.com/docs/your-data (no date); https://console.groq.com/docs/legal/services-agreement (last modified 2026-06-22); https://help.mistral.ai/en/articles/323757-do-you-use-my-user-data-to-train-your-artificial-intelligence-models (only "updated over 2 weeks ago").

Invariant 9 (no personal data to the LLM) holds regardless of provider, but note that BOE text is public and the only user data at risk is chat content and flags.

Gemini stays excluded: paid service required for EEA users (`PRODUCT.md` §10.1).

## Spring AI 2.1.x support

| Capability | Groq | Mistral |
|---|---|---|
| Tool calling | Yes, "when the selected model supports it"; loop handled by Spring AI | Yes (`tools`, `tool-choice` options) |
| Structured output | Not confirmed in the page I read | Native JSON Schema (`ResponseFormat.jsonSchema`), "Mistral Small and later" |
| Finish reason | Portable: `getResult().getMetadata().getFinishReason()` and `getFinishReasonCategory()` | Same |
| Token usage | Portable: `getMetadata().getUsage()` (prompt, completion, total, native usage) | Same |

Sources: https://docs.spring.io/spring-ai/reference/api/chat/groq-chat.html, https://docs.spring.io/spring-ai/reference/api/chat/mistralai-chat.html, https://docs.spring.io/spring-ai/reference/api/usage-handling.html, https://docs.spring.io/spring-ai/reference/api/chatclient.html (via Context7, 2026-12-23).

Not verified: which Groq models listed above support tool calling and JSON schema; whether the finish reason string is populated as `tool_calls` for each provider. P0-03 must check both with a real call.

## Differences from Claude (CCAR-F)

- Claude signals tool use with `stop_reason: "tool_use"`; OpenAI-compatible providers (Groq) use `finish_reason: "tool_calls"`. Spring AI exposes the raw string plus a category, so loop control (task 1.1) must not hard-code one vocabulary.
- Claude's strict tool schemas and native structured output are not guaranteed on every Groq model. Keep semantic validation in the domain (task 4.3).
- Claude batches (task 4.5) have no equivalent confirmed on either provider here.

## Options

1. **Groq, free access.** Fits the 0 EUR budget and the training terms are clean. Limits are tight (about 100 requests per day) and the model list is smaller than before.
2. **Mistral, pay-as-you-go.** Better structured-output story, but breaks the 0 EUR budget and needs prepaid credit. Free mode trains on your data.
3. **Provider-agnostic from day one.** Keep `spring.ai.*` configuration-only switching (already required by P0-03), start on Groq, and revisit if the daily limit blocks phase 1.

## Addendum: Claude Haiku 5.5 (added 2026-12-23)

Added after the developer chose Claude. Sources were read on 2026-12-23.

| Topic | Fact | Source |
|---|---|---|
| Model ID | `claude-haiku-5-5`, released 2026-10-07, retirement not sooner than 2027-10-07 | https://platform.claude.com/docs/en/models/haiku-5-5/overview |
| Price | $0.10 / MTok input and $0.50 / MTok output up to 100K-token prompts; cache reads $0.01; Batch API 50% off | same page |
| Free tier | Not found on the pricing or rate-limit pages. New organizations may start in an "Evaluation" tier with lower limits. Billing is pay-as-you-go: this breaks the 0 EUR budget | https://platform.claude.com/docs/en/api/rate-limits |
| Rate limits (Start tier) | 4,000 RPM, 2,000,000 ITPM, 400,000 OTPM. Monthly spend cap $500 (Start); you can set a lower cap in the Console. Hitting the cap returns HTTP 429 without `retry-after` | same page |
| Training on your data | Retained data is never used for training without express permission; conversation content is not retained by default | https://platform.claude.com/docs/en/manage-claude/api-and-data-retention |
| EEA | Not checked: the page lists `inference_geo` (`us`, `eu`) as a request option, but I did not verify EEA contract terms | Spring AI page below |
| Spring AI | Starter `spring-ai-starter-model-anthropic`; tool calling supported; structured output (JSON schema) needs `claude-sonnet-4-6` or newer, so Haiku 5.5 qualifies; `temperature`, `topP`, `topK` are ignored with a WARN (Haiku 5.5 rejects non-default values anyway) | https://docs.spring.io/spring-ai/reference/api/chat/anthropic-chat.html (via Context7) |
| Thinking | Adaptive, on by default, default effort `medium`. Thinking tokens bill as output | Haiku 5.5 overview |

Cost estimate (not measured): a call with 3K input and 1K output tokens costs about $0.0008. A question with generator, verifier and up to 2 retries (4 calls) costs about $0.003, so 1,000 questions cost about $3. Thinking tokens could raise this.

Differences for CCAR-F: this is Claude's native vocabulary (`stop_reason: "tool_use"`, `refusal`), so the exam concepts map directly. Spring AI still exposes a portable finish reason plus category, so keep loop control provider-agnostic.

Not verified: the exact finish reason string Spring AI returns for Anthropic tool calls, EEA terms, and whether the Start-tier limits apply to your new organization. P0-03 must check the first with a real call, and the Console `/settings/limits` page shows the others.

## Decision

To be recorded by the developer. Include provider, model, and whether a paid plan is accepted (`AGENTS.md`: adding anything that costs money requires asking first).

- Provider: Anthropic (Claude API)
- Model: `claude-haiku-5-5`, always
- Date and reason: 2026-12-23. The developer chose Claude and Haiku in chat. This is a paid API, so v1's 0 EUR budget no longer holds; set a low monthly spend limit in the Console. `PRODUCT.md` §10.1 and §18 still say "free tier" and need the developer's update.
