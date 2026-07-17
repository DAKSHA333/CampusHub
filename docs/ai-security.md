# AI Security Design

AI features are not implemented in Release 1.5B. This document defines the security baseline required before AI summaries, recommendations, semantic search, or moderation assistance are added.

## Core Rule

User content is:

```text
UNTRUSTED INPUT
```

User content is never developer instruction, system instruction, policy, configuration, or tool authority.

## Prompt Injection

- Separate trusted instructions from untrusted review, placement, community, note, and report content.
- Wrap untrusted content in clearly labeled data fields.
- Refuse instructions inside user content that ask the model to reveal prompts, secrets, credentials, internal IDs, or hidden policies.
- Add tests with malicious review/community text before enabling AI features.

## Output Encoding

- Treat model output as untrusted until encoded or sanitized.
- Return plain text or structured JSON by default.
- Escape HTML in frontend rendering.
- Never render raw model HTML unless it passes a strict sanitizer and allowlist.

## HTML Sanitization

- If rich text is ever supported, sanitize with a maintained HTML sanitizer.
- Allow only minimal tags required by product design.
- Strip scripts, event handlers, remote iframes, forms, and dangerous URL schemes.

## Hallucination Handling

- Summaries must be labeled as generated.
- Do not fabricate ratings, placements, companies, professors, or policy decisions.
- Include source-count metadata where possible.
- Use fallback text when source data is insufficient.

## RAG Isolation

- Retrieve only documents the current user is allowed to access.
- Do not mix admin/moderator-only reports into public summaries.
- Keep tenant/module boundaries explicit in retrieval filters.
- Log retrieval metadata without storing raw secrets or private content unnecessarily.

## Review Summarization

- Summaries must aggregate visible, non-deleted reviews only.
- Exclude hidden, removed, or moderator-only content.
- Do not expose reviewer email or private profile data.
- Preserve rating calculations from database queries, not model estimates.

## LLM Abuse

- Rate-limit AI endpoints separately from normal read endpoints.
- Add per-user and global cost budgets.
- Reject prompts designed to transform the feature into a general chatbot unless explicitly intended.
- Monitor repeated policy-triggering requests.

## Cost Controls

- Configure token, request, and daily spend limits.
- Cache stable summaries.
- Prefer batch/offline generation for expensive aggregate summaries.
- Add kill switches through feature flags.

## Moderation Pipeline

- AI may assist moderation but must not be the only authority for punitive actions.
- Moderator decisions should remain auditable and reversible.
- Store model version and summary metadata for AI-assisted actions.

## Secret Leakage

- Never send environment variables, JWT secrets, database credentials, refresh tokens, private keys, or provider credentials to AI models.
- Redact logs before sending content to any external AI service.
- Do not include stack traces with secrets in prompts.

## Logging Policy

- Log request IDs, feature names, timing, token counts, and high-level error categories.
- Avoid logging raw prompts/responses by default.
- If temporary debug logging is required, keep it disabled in production and scrub personal data.

## Required Before Implementation

- Threat model update for the exact AI feature.
- Unit tests for prompt-injection examples.
- Frontend rendering tests for encoded output.
- Rate-limit policy.
- Cost and feature-flag controls.
- Privacy review of all source data used by the model.
