# ALESHA WAVE — Active project checkpoint

Updated: 2026-12-02 WIB. Status: development; no production release authorized.

## Latest verified UI-04 build
- Tested code commit: `32198011643786457b6e2c2f1afe32350cba2d7f` on `wave-ui-01`.
- [CI run 46764111055](https://github.com/diyanwinner/aleshawave/actions/runs/46764111055): success, 2026-12-02 05:57:42 WIB (6m 02s total).
- [APK artifact](https://github.com/diyanwinner/aleshawave/actions/runs/46764111055/artifacts/15549896766): ZIP archive 32,904,756 bytes; SHA-256 `8d0593721142a2e5ac14d52ca757da4c42d975dc69fce762b289d5abdf64500f` (archive, not APK digest).
- Verified package `com.aleshalabs.wave.debug`, versionName `0.1.0-DEBUG`, versionCode 15, APK Signature Scheme v2. Certificate `6dfdf53169ff195826563081ea9af414af5b731fafbb21825cf3d015565b20a9` matches the prior installed baseline. Keystore cleanup succeeded.
- UI-04 code and CI complete. Owner confirmed on 2026-12-02 WIB that the APK updated directly over the installed prior debug build without uninstalling. Same-key in-place update is verified by owner report; UI-04 layout, explicit playlist/favorite/history retention and playback regression checks remain pending. No production release.

## Previous verified baseline
- Branch: `wave-ui-01`. Tested code commit: `67bcf701d4064b461b076c4045ca62ba84926fc8`.
- [CI run 46700600595](https://github.com/diyanwinner/aleshawave/actions/runs/46700600595): success, 2026-12-02 00:17:56 WIB (4m 27s total).
- [Artifact app-debug.apk](https://github.com/diyanwinner/aleshawave/actions/runs/46700600595/artifacts/15517177678): ZIP archive 32,896,576 bytes, expires 2027-03-02 WIB. Archive SHA-256: `d5b78f14f6ca66599c9116a067d08cb5582d20f2c93db03327c5afbdaf7dbb6c` (not the extracted APK digest).
- Verified package `com.aleshalabs.wave.debug`, versionName `0.1.0-DEBUG`, versionCode 14, APK Signature Scheme v2 verified.
- Certificate SHA-256 (public fingerprint, not a private key): `6dfdf53169ff195826563081ea9af414af5b731fafbb21825cf3d015565b20a9`. Expected and actual match. Temporary debug keystore cleanup succeeded.
- UI changes and signing fixes are on the development branch only; master unchanged by this work. No permanent signed release or GitHub Release published in this milestone.
- Owner confirmed the UI-03 APK is running on the phone and reported generally safe behavior. Screenshots show Home, Explore, Search, Settings, and full player. Playback/crash stress coverage and explicit data retention are not independently verified.

## Recent milestones
| Milestone | Code checkpoint | Status |
|---|---|---|
| UI-01 | 655c698 | CI passed; initial player refinement |
| UI-02 | bb10eb3 | CI passed; owner accepted redesigned player on phone |
| UI-03 | 1ea17cf | CI passed; owner phone QC confirms new UI, with two requested refinements |
| UPDATE-01 | b1382fc, 1f5663a, 67bcf70 | CI passed; owner confirmed successful in-place upgrade from versionCode 14 to 15; signing/update milestone complete, explicit data retention check pending |
| UI-04 | 3219801 | Search horizontal tabs and compact Explore genre grid; CI passed, device QC pending |

## Decisions
- Direct GitHub edits plus GitHub Actions are preferred for focused changes; no Codex used for these UI/signing changes.
- Persistent debug signing: existing owner-held debug keystore; environment restricted to `wave-ui-01`. Gradle uses explicit path in CI. CI verifies matching certificate and package before upload.
- Initial verification failures were traced to signer output parsing. Build Tools output in successful run: `V2 Signer: certificate SHA-256 digest:`. Do not restore the obsolete exact `Signer #1` parser.
- Release key/environment remains separate and must not be modified as part of debug work. Do not publish the debug build as production.
- Owner accepted Home and player appearance. UI-04 scope explicitly limited to Search's Daring/Pustaka tabs and Explore genre proportions. Settings, Home navigation, mini/full player, data and playback stay unchanged. Screenshots show mini-player below Home navigation; do not move it without a separate request.
- UI-04: portrait fits two genre cards across the available width; landscape can fit three. Preserve all genres and horizontal browsing, with compact text padding and matching loading widths. Search retains both modes, query state and back navigation; results and Settings are outside this scope.
- Debug versionCode 15 for first same-key upgrade test; release versionCode remains 14. Signing identity and workflow unchanged.
- ALESHA DEVELOPMENT PROTOCOL V1: checkpoint every task, see AGENTS.md.

## Next action — UI-04 phone QC
1. CI passed; owner confirmed UI-04 installed as an in-place update without uninstalling. Do not repeat signing setup or migration.
2. Compare playlists/favorites/history and confirm retention.
3. Search: Daring/Pustaka horizontal tabs, back button, typing, keyboard, suggestions, history and local results; switching modes preserves query. Explore: two full compact genre cards across portrait, all genres accessible by scrolling, correct click targets, album/trending sections and loading placeholders.
4. Check playback and mini/full player remain unchanged; report any reproducible crash. Confirm exact device results before closing UI-04; UPDATE-01 signing and in-place install are verified.
5. Consider BUG-01 only with reproduction evidence; OTA-01 remains future work.

## Open limitations
- First same-key in-place update confirmed by owner. UI-04 layout, explicit data retention and playback regression checks pending.
- BUG-01 intermittent crash from older build: no reproducible log, root cause unknown.
- Settings and search-result navigation still use legacy layouts; outside requested scope.
- Permanent release QC and OTA not completed.

For a new chat: read AGENTS.md, this checkpoint and PROJECT_CONTEXT.md, check branch HEAD and latest CI, continue the next unfinished task. Do not repeat verified milestones.
