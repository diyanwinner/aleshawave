# ALESHA WAVE — Agent working agreement

ALESHA DEVELOPMENT PROTOCOL V1 (adopted 2026-12-02, WIB).

## Start every task
- Read this file and [docs/PROJECT_STATE.md](docs/PROJECT_STATE.md), then check the actual branch HEAD, relevant source, and latest CI before changing anything.
- Use [docs/PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md) for product direction and guardrails. Existing WAVE milestone documents are historical; newer verified code and checkpoints supersede obsolete details.
- ChatGPT first; use direct GitHub edits for bounded changes. Use Codex only when complexity or necessary local execution justifies it. Owner can run PowerShell, ADB, or device QC; GitHub Actions handles CI. No unnecessary whole-repository audit.
- Define a small task, preserve accepted behavior, and inspect exact files before editing. Do not reopen completed milestones without evidence.

## Change and validation
- Active development branch at adoption: `wave-ui-01`. Do not merge to master, publish releases, deploy, or use permanent signing credentials without explicit owner approval.
- Do not commit secrets, keystores, Base64 key material, personal data, or private device logs. Debug and release signing remain separate. Never weaken certificate verification to make CI green.
- Keep changes scoped. Preserve namespace, data compatibility, playback, and attribution unless the owner explicitly approves a relevant change.
- Prefer owner/device QC for actual Android behavior. Report separately: code changed, commit pushed, CI build, device test, publication. A green build does not prove device behavior.
- GitHub Actions builds code changes. Documentation-only pushes should not trigger the current CI workflow. Do not run redundant builds for docs.

## End every task
- Update `docs/PROJECT_STATE.md` with code checkpoint, branch, observed CI/device results, unresolved issues, and next action. Record significant decisions and maintain roadmap there or in PROJECT_CONTEXT.
- Commit documentation with the code when practical; after CI/device results, make a docs-only checkpoint. Reference the tested code SHA, not a self-referential documentation commit SHA.
- Preserve failed or pending validation honestly. If a new chat starts, read the latest checkpoint and verify HEAD rather than relying on chat memory.

Owner controls final approval. Never assume a successful test or deployment.
