# ALESHA WAVE — Agent working agreement

ALESHA DEVELOPMENT PROTOCOL V2 (local-first, adopted 2026-12-08 WIB; supersedes V1).

## Start every task
- Read this file and [docs/PROJECT_STATE.md](docs/PROJECT_STATE.md), then check the actual branch HEAD, relevant source, and latest CI before changing anything.
- Use [docs/PROJECT_CONTEXT.md](docs/PROJECT_CONTEXT.md) for product direction and guardrails. Existing WAVE milestone documents are historical; newer verified code and checkpoints supersede obsolete details.
- ChatGPT first for architecture, planning, review, bounded code changes and QC guidance. Reserve Codex for complex code and documentation edits. The owner executes local builds, lint, tests, signing, APK verification and device QC. No unnecessary whole-repository audit.
- Define a small task, preserve accepted behavior, and inspect exact files before editing. Do not reopen completed milestones without evidence.

## Change and validation
- Active development branch at adoption: `wave-ui-01`. Do not merge to master, publish releases, deploy, or use permanent signing credentials without explicit owner approval.
- Do not commit secrets, keystores, Base64 key material, personal data, or private device logs. Debug and release signing remain separate. Never weaken certificate verification to make CI green.
- Keep changes scoped. Preserve namespace, data compatibility, playback, and attribution unless the owner explicitly approves a relevant change.
- Prefer owner/device QC for actual Android behavior. Report separately: code changed, commit pushed, CI build, device test, publication. A green build does not prove device behavior.
- Local build and QC are the default. GitHub Actions is retained as an owner-authorized manual fallback. Do not run redundant builds for documentation.

## Local-first execution policy

- Codex is restricted to scoped code and documentation edits, source inspection and concise change reports.
- Codex must not execute Gradle, builds, lint, tests, dependency installation, APK creation, signing, deployment, manual CI or merge without explicit owner authorization.
- The owner runs C:\ALESHA-LABS\build-wave.ps1.
- Do not modify the ALESHA EXPERIENCE toolchain, signing identity or build engine.
- Do not run Gradle clean without approval: patched NewPipeExtractor resides under the WAVE build directory.
- Report missing automated tests as NOT AVAILABLE, never PASS.
- Distinguish build success, static APK QC and device acceptance.
- Do not push, publish, merge or use permanent signing credentials without owner approval.
- Review local build parameters and CI identity gates before changing distributed versions.
- Manual CI availability requires workflow_dispatch on the default branch.

## End every task
- Update `docs/PROJECT_STATE.md` with code checkpoint, branch, observed CI/device results, unresolved issues, and next action. Record significant decisions and maintain roadmap there or in PROJECT_CONTEXT.
- Commit documentation with the code when practical; after CI/device results, make a docs-only checkpoint. Reference the tested code SHA, not a self-referential documentation commit SHA.
- Preserve failed or pending validation honestly. If a new chat starts, read the latest checkpoint and verify HEAD rather than relying on chat memory.

Owner controls final approval. Never assume a successful test or deployment.
