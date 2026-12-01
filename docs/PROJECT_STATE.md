# ALESHA WAVE — Active project checkpoint

Updated: 2026-12-02 WIB. Status: development; no production release authorized.

## Verified checkpoint
- Branch: `wave-ui-01`. Tested code commit: `67bcf701d4064b461b076c4045ca62ba84926fc8`.
- [CI run 46700600595](https://github.com/diyanwinner/aleshawave/actions/runs/46700600595): success, 2026-12-02 00:17:56 WIB (4m 27s total).
- [Artifact app-debug.apk](https://github.com/diyanwinner/aleshawave/actions/runs/46700600595/artifacts/15517177678): ZIP archive 32,896,576 bytes, expires 2027-03-02 WIB. Archive SHA-256: `d5b78f14f6ca66599c9116a067d08cb5582d20f2c93db03327c5afbdaf7dbb6c` (not the extracted APK digest).
- Verified package `com.aleshalabs.wave.debug`, versionName `0.1.0-DEBUG`, versionCode 14, APK Signature Scheme v2 verified.
- Certificate SHA-256 (public fingerprint, not a private key): `6dfdf53169ff195826563081ea9af414af5b731fafbb21825cf3d015565b20a9`. Expected and actual match. Temporary debug keystore cleanup succeeded.
- UI changes and signing fixes are on the development branch only; master unchanged by this work. No permanent signed release or GitHub Release published in this milestone.
- Owner stated intent to install latest APK; no confirmed install or device test result for this build yet.

## Recent milestones
| Milestone | Code checkpoint | Status |
|---|---|---|
| UI-01 | 655c698 | CI passed; initial player refinement |
| UI-02 | bb10eb3 | CI passed; owner accepted redesigned player on phone |
| UI-03 | 1ea17cf | CI passed; new home navigation and palette; phone QC pending |
| UPDATE-01 | b1382fc, 1f5663a, 67bcf70 | CI passed at final fix; device migration/update QC pending |

## Decisions
- Direct GitHub edits plus GitHub Actions are preferred for focused changes; no Codex used for these UI/signing changes.
- Persistent debug signing: existing owner-held debug keystore; environment restricted to `wave-ui-01`. Gradle uses explicit path in CI. CI verifies matching certificate and package before upload.
- Initial verification failures were traced to signer output parsing. Build Tools output in successful run: `V2 Signer: certificate SHA-256 digest:`. Do not restore the obsolete exact `Signer #1` parser.
- Release key/environment remains separate and must not be modified as part of debug work. Do not publish the debug build as production.
- Preserve the accepted full-screen player design. UI-03 only redesigned home portrait navigation; mini-player placement and other screen navigation still need verification.
- ALESHA DEVELOPMENT PROTOCOL V1: checkpoint every task, see AGENTS.md.

## Next action — owner phone QC (no code change required)
1. If the previous debug signing differs, export and verify a database backup before uninstalling the conflicting debug package. Keep the older fallback app installed. If latest APK already installed, report that result rather than repeating migration.
2. Open Home; inspect five bottom navigation actions, dark Royal Purple palette, artwork and readable text. Confirm mini-player placement relative to bottom navigation.
3. Play a song, minimize/expand player, lock screen, use notification controls. Search and change songs. Report reproducible crashes, with screenshots or redacted logs when available.
4. After UI feedback, plan one small UI-04 change if needed. Build a subsequent debug APK with incremented versionCode, same package and certificate; install over the new baseline without uninstall and verify playlist/favorite retention.
5. Update this checkpoint with actual phone QC before declaring UPDATE-01 fully complete. Then consider BUG-01 and OTA-01 per PROJECT_CONTEXT.md.

## Open limitations
- Device QC of UI-03 and first same-key in-place update not confirmed.
- BUG-01 intermittent crash from older build: no reproducible log, root cause unknown.
- Permanent release QC and OTA not completed. No new backend or recurring service required.

For a new chat: read AGENTS.md, this checkpoint and PROJECT_CONTEXT.md, check branch HEAD and latest CI, continue the next unfinished task. Do not repeat verified milestones.
