# ALESHA WAVE — Active project checkpoint

Updated: 2026-12-02 WIB. Status: development; no production release authorized.

## STABILITY-01 — normal-use observation
- Baseline: UI-06, code `f48cd6df016b3ecfd9fcfd79a441e46d5402f815`, debug versionCode 17.
- Start: evening of 2026-12-02 WIB, after owner accepted UI-06. Target review: evening of 2026-12-05 WIB (approximately 72 hours of normal use, not continuous playback).
- Owner reports the UI is satisfactory and full-album listening works without unrelated tracks interrupting the album. This is positive owner feedback, not exhaustive functional QC.
- Freeze code changes during observation unless a material issue requires a fix; record any changed baseline and restart observation when appropriate.
- Check normal and screen-off playback, album sequence, song switching/search, playlist/favorite/history retention, Bluetooth when available, Wi-Fi/mobile transitions, app reopening, unexpected crashes/freezes and abnormal battery/heat. Report bugs immediately with reproduction steps; use redacted logs when available.
- No production release, merge or OTA implementation during this observation. Review actual results before proceeding to OTA-01.

## UI-06 — Search results and album detail (CI verified; owner visual acceptance)
- Tested code commit: `f48cd6df016b3ecfd9fcfd79a441e46d5402f815` on `wave-ui-01`.
- [CI run 46911351840](https://github.com/diyanwinner/aleshawave/actions/runs/46911351840): success, 2026-12-02 22:15:31 WIB (5m 01s total).
- [APK artifact](https://github.com/diyanwinner/aleshawave/actions/runs/46911351840/artifacts/15624695206): ZIP archive 32,934,209 bytes; SHA-256 `23997febeeccc53f10c45ecda2cd9abe7f558d7c96c7472b19ee00a9d09a58cc` (archive, not extracted APK digest).
- Verified package `com.aleshalabs.wave.debug`, versionName `0.1.0-DEBUG`, versionCode 17, APK Signature Scheme v2. Certificate SHA-256 `6dfdf53169ff195826563081ea9af414af5b731fafbb21825cf3d015565b20a9` matches prior UI-04/05 APKs. Temporary keystore cleanup succeeded.
- Owner accepted the UI-05 visual result on 2026-12-02 WIB, then reported remaining legacy rotated navigation in Search results and Album detail. Screenshots confirm the search input is already horizontal.
- Scope: SearchResultScreen and AlbumScreen in portrait only. Add an opt-in WaveDetailScaffold based on the accepted UI-05 horizontal chips; preserve the five result categories and both album categories, existing saved tab states, back navigation, and player-aware bottom insets. Keep landscape navigation unchanged.
- Cap album artwork container at 280 dp in portrait to avoid oversized artwork when the old rail disappears. Keep square artwork shape and metadata, song order, bookmark, share, shuffle, enqueue and download actions.
- Search input, ArtistScreen UI-05, Home, Explore, player, providers, database and playback remain untouched. Search results use the existing artistRoute; separately verify the actual artist detail after selecting an artist from results.
- Debug versionCode 17; same package and signing configuration. Permanent release version 14 unchanged. CI passed; owner accepted UI-06 on phone and reported satisfactory full-album playback. Detailed functional regression and data-retention QC pending. No merge or release publication.
- STABILITY-01 begins on the accepted UI-06 baseline as described above.

## UI-05 — artist profile refinement (CI verified; owner visual acceptance)
- Tested code commit: `bbda85581f8f89a65026a138e81563d7da796325` on `wave-ui-01`.
- [CI run 46808828543](https://github.com/diyanwinner/aleshawave/actions/runs/46808828543): success, 2026-12-02 11:23:45 WIB (5m 58s total).
- [APK artifact](https://github.com/diyanwinner/aleshawave/actions/runs/46808828543/artifacts/15568704650): ZIP archive 32,921,305 bytes; SHA-256 `d3246228942cc493ddc00a582d41146cc5a06ce21948fb928787bdd3dc32903c` (archive, not extracted APK digest).
- Verified package `com.aleshalabs.wave.debug`, versionName `0.1.0-DEBUG`, versionCode 16, APK Signature Scheme v2. Certificate SHA-256 `6dfdf53169ff195826563081ea9af414af5b731fafbb21825cf3d015565b20a9` matches UI-04. Temporary keystore cleanup succeeded.
- Owner reported the artist profile opened from Home still uses the rotated legacy rail (2026-12-02 WIB). Scope: portrait artist screen only.
- Replace the portrait rail with scrollable horizontal chips for Overview, Songs, Albums, Singles, Videos and Library; keep selected chip visible after View all. Keep landscape scaffold, all artist actions, tab state, data providers and playback logic.
- Limit the portrait artist thumbnail container to 232 dp; leave shared thumbnail behavior unchanged elsewhere.
- Debug versionCode 16; same package and persistent signing; release versionCode 14 unchanged. CI passed; owner reported the UI-05 visual result done and accepted. Explicit functional regression and retention QC pending. No production release.
- UI-06 supersedes UI-05 as the planned stability baseline once installed and accepted.

## Latest verified UI-04 build
- Tested code commit: `32198011643786457b6e2c2f1afe32350cba2d7f` on `wave-ui-01`.
- [CI run 46764111055](https://github.com/diyanwinner/aleshawave/actions/runs/46764111055): success, 2026-12-02 05:57:42 WIB (6m 02s total).
- [APK artifact](https://github.com/diyanwinner/aleshawave/actions/runs/46764111055/artifacts/15549896766): ZIP archive 32,904,756 bytes; SHA-256 `8d0593721142a2e5ac14d52ca757da4c42d975dc69fce762b289d5abdf64500f` (archive, not APK digest).
- Verified package `com.aleshalabs.wave.debug`, versionName `0.1.0-DEBUG`, versionCode 15, APK Signature Scheme v2. Certificate `6dfdf53169ff195826563081ea9af414af5b731fafbb21825cf3d015565b20a9` matches the prior installed baseline. Keystore cleanup succeeded.
- UI-04 code and CI complete. Owner confirmed on 2026-12-02 WIB that the APK updated directly over the installed prior debug build without uninstalling. Same-key in-place update is verified by owner report. Owner subsequently accepted the UI-04 visual result as excellent. UI-04 visual acceptance is complete; explicit playlist/favorite/history retention and playback regression checks remain pending. No production release.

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
| UI-04 | 3219801 | Search horizontal tabs and compact Explore genre grid; CI passed, owner visual acceptance complete |
| UI-05 | bbda855 | Portrait artist profile horizontal tabs and compact artwork; CI passed, owner visual acceptance |
| UI-06 | f48cd6d | Search results and album horizontal navigation; CI passed, owner visual acceptance |
| STABILITY-01 | f48cd6d | 72-hour normal-use observation started; results pending |

## Decisions
- Direct GitHub edits plus GitHub Actions are preferred for focused changes; no Codex used for these UI/signing changes.
- Persistent debug signing: existing owner-held debug keystore; environment restricted to `wave-ui-01`. Gradle uses explicit path in CI. CI verifies matching certificate and package before upload.
- Initial verification failures were traced to signer output parsing. Build Tools output in successful run: `V2 Signer: certificate SHA-256 digest:`. Do not restore the obsolete exact `Signer #1` parser.
- Release key/environment remains separate and must not be modified as part of debug work. Do not publish the debug build as production.
- Owner accepted Home and player appearance. UI-04 scope explicitly limited to Search's Daring/Pustaka tabs and Explore genre proportions. Settings, Home navigation, mini/full player, data and playback stay unchanged. Screenshots show mini-player below Home navigation; do not move it without a separate request.
- UI-04: portrait fits two genre cards across the available width; landscape can fit three. Preserve all genres and horizontal browsing, with compact text padding and matching loading widths. Search retains both modes, query state and back navigation; results and Settings are outside this scope.
- Debug versionCode 15 for first same-key upgrade test; release versionCode remains 14. Signing identity and workflow unchanged.
- ALESHA DEVELOPMENT PROTOCOL V1: checkpoint every task, see AGENTS.md.

## Next action — STABILITY-01
1. Owner uses accepted UI-06 normally for approximately 72 hours; preserve the tested code baseline.
2. During normal use verify search/artist/album navigation, playback and explicit data retention; report failures immediately.
3. Review actual results around 2026-12-05 evening WIB and record pass/fail with any outstanding issues. Do not treat elapsed time alone as a passing test.
4. BUG-01 requires reproduction evidence. Consider OTA-01 only after owner accepts stability results. Do not repeat accepted UI milestones unless a concrete problem is reported.

## Open limitations
- First same-key in-place update and UI-04/UI-05 visual acceptance confirmed by owner. UI-06 visual acceptance confirmed by owner; STABILITY-01 functional and explicit data-retention checks remain open.
- BUG-01 intermittent crash from older build: no reproducible log, root cause unknown.
- Settings and other unrequested screens retain legacy layouts; only Search results and Album detail are targeted in UI-06.
- Permanent release QC and OTA not completed.

For a new chat: read AGENTS.md, this checkpoint and PROJECT_CONTEXT.md, check branch HEAD and latest CI, continue the next unfinished task. Do not repeat verified milestones.
