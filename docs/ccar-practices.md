# Agent practices (CCAR-F)

The developer is preparing the Claude Certified Architect – Foundations exam (guide v1.1, November 2026). Apply these to every AI design and review. When a design breaks one, say so and cite the task number. In learning mode, name the task each concept maps to.

**Loops and orchestration**
- Control the loop by the finish reason (tool call vs end of turn), never by parsing text. Iteration caps are a safety net, not the stop condition (1.1).
- Rules that must always hold are enforced in code, not in prompts (1.4, 1.5).
- Pass subagents their context explicitly (1.3).

**Tools and MCP**
- Each tool description states purpose, inputs, outputs, edge cases and when to use a similar tool instead (2.1).
- Errors are structured: MCP `isError`, `errorCategory`, `isRetryable`. A failed access is not an empty result (2.2, 5.3).
- Each agent gets only the tools its role needs, about 4-5 (2.3).
- Expose catalogs (norms, topics) as MCP resources. Secrets come from environment variables (2.4).

**Prompts and structured output**
- Explicit criteria, not "be careful". Use 2-4 few-shot examples for ambiguous cases (4.1, 4.2).
- Structured output through a JSON schema. Fields the source may lack are nullable. A valid schema does not mean a correct answer: validate semantics in code (4.3).
- Retry with the specific validation error. Do not retry when the information is not in the source (4.4).
- Batch only latency-tolerant work (4.5).
- The reviewer is an independent instance without the generator's reasoning (4.6).

**Context and reliability**
- Keep exact facts (dates, deadlines, article numbers) out of summarized history. Trim tool output to the relevant fields (5.1).
- Escalate or ask on explicit criteria, not on model self-confidence (5.2).
- Check accuracy by segment (norm, topic, question type), not only in aggregate (5.5).
- Every claim keeps its source and date through every step (5.6).

**Developing this repo with Claude Code** (3.1-3.6): path-specific conventions in `.claude/rules/`, shared MCP servers in `.mcp.json`, plan mode for multi-file or architectural changes.

The exam targets the Claude API and Agent SDK; this app uses Spring AI with a configurable provider. Before relying on a feature (`tool_choice`, strict schemas, batches), check that Spring AI and the provider support it, and tell the developer how Claude does it when it differs.
