# ALESHA WAVE — Active project checkpoint

Updated: 2026-12-09 WIB. Status: development; no production release authorized.

## WAVE-OTA-01A-R1 — focused review corrections (unvalidated)

- Branch `wave-ui-01`, unchanged HEAD `8dd58aa0bf7eb95456dc13ae9d89ae2f90c4085e`; OTA-01A and R1 remain uncommitted source edits. The next owner-built debug candidate is planned for versionCode 19; this task did not bump it. Packaged debug metadata now simulates versionCode 20 and is visibly labelled a local simulation in English and Indonesian. The fixture URL is illustrative only; no debug APK is published, downloaded or offered in the UI. Debug still never contacts the stable metadata endpoint.
- Equal metadata versionCode alone yields “up to date”; older metadata yields a separate stale-metadata state and is not shown as the latest validated version. No downgrade action exists.
- Old `version_check_worker` cancellation now occurs only in `MainApplication` startup. About has no duplicate cleanup. No inherited updater call sites remain; database backup and other workers are unchanged.
- Strict flat JSON preflight rejects duplicate keys, trailing content, nested values and non-integer numeric literals before NanoJSON parsing. The fixed stable endpoint and GitHub redirect allowlist remain. A 12-second overall monotonic deadline, per-operation timeout adjustment and per-connection deadline watchdog bound blocking I/O; streams and connections close in `finally`/`use`. The three-redirect and 64 KiB limits remain. This is metadata validation only, not APK verification.
- Focused test source now covers stale metadata, ambiguous JSON, trusted/untrusted/malformed redirects, redirect limit, oversized response and expired deadline. Existing NanoJSON and repository JUnit dependencies are used; no new library was added. Tests have not been executed.
- Latest observed branch CI remains [run 47138039010](https://github.com/diyanwinner/aleshawave/actions/runs/47138039010), success for older `6aa64ee`; it does not validate OTA-01A/R1. Prior owner v18 normal-use report remains the only observed device result. Build: NOT RUN. Lint: NOT RUN. Automated tests: NOT RUN. Static APK QC: NOT RUN. Device QC: NOT RUN. Signing, commit, push and CI execution: NOT RUN.
- Next: owner reviews these edits, bumps the separate debug build versionCode to 19 when ready, and runs local build/lint/unit tests and device QC. Production release metadata is still unpublished; OTA-01B remains separate.

## WAVE-OTA-01A — scoped code checkpoint (unvalidated)

- Branch `wave-ui-01`; starting code SHA `8dd58aa0bf7eb95456dc13ae9d89ae2f90c4085e`. Local edits are uncommitted. The working tree was clean at task start.
- Replaced the debug-only inherited ViMusic release checker and periodic `VersionCheckWorker` with an explicit About-screen ALESHA metadata check. Old unique/tagged update work is cancelled at application startup; unrelated work is untouched. Upstream acknowledgments, license and GitHub provider remain.
- Stable metadata endpoint: `https://github.com/diyanwinner/aleshawave/releases/download/wave-stable/update.json`. The owner has not published this metadata; 404 is a distinct “release metadata unavailable” result, never “up to date”. Debug uses a packaged local fixture and makes no production metadata request. Production accepts only `stable` and `com.aleshalabs.wave`; debug accepts only `debug` and `com.aleshalabs.wave.debug`.
- Contract schema 1 requires exactly `schemaVersion`, `channel`, `packageName`, `versionCode`, `versionName`, `artifactName`, `downloadUrl`, `sha256`, `sizeBytes`, `releaseNotes`. Eligibility compares the installed PackageManager `longVersionCode` with metadata `versionCode`; Gradle’s variant-specific debug override is therefore respected. Metadata validation requires the expected channel/package, positive bounded codes/sizes, 64 hexadecimal checksum characters, a safe APK filename and an HTTPS release asset URL in the ALESHA repository. This checks metadata shape only; APK bytes, package and signing integrity belong to OTA-01B.
- Metadata transport uses HTTPS with explicit allowlisted GitHub release redirect hosts, a three-redirect limit, five-second connect/read timeouts and a 64 KiB response cap. No tokens, automatic polling, download, installer or release action were added.
- Focused JUnit source covers valid/newer/equal/older, identity/schema/field failures, missing/network responses and debug source selection. JUnit 4.13.2 already exists in the repository catalog and is now declared for the app test source; no new library/version was introduced.
- Latest observed branch CI remains [run 47138039010](https://github.com/diyanwinner/aleshawave/actions/runs/47138039010), successful for `6aa64ee` on 2026-12-03. It does not validate these edits. Prior owner normal-use acceptance of v18 remains the only observed device result; this OTA checker has no device result.
- Build: NOT RUN. Lint: NOT RUN. Automated tests: NOT RUN. Static APK QC: NOT RUN. Device QC: NOT RUN. Signing, commit, push and CI execution: NOT RUN.
- Next: owner reviews code, then runs the local build/lint/unit test and About-screen debug fixture QC. Production metadata availability and behavior require a later owner-managed release asset; OTA-01B integrity/download/install remain separate.

## HYBRID-02 / WAVE-LOCAL checkpoint

- Development branch: wave-ui-01.
- Local lint-fix code commit: 057bfe5e072919d5866e127a0a54e30b16c6f029.
- WAVE-LOCAL-01A/B: Windows, JDK 17, Android SDK 37.1, Build Tools 37.0.0 and patched NewPipeExtractor v0.26.3 prepared.
- WAVE-LOCAL-01C: baseline HTTP2-only debug APK built locally in 18m 26s; static APK verification passed.
- WAVE-LOCAL-LINT-01: resolved 36 Media3 lint errors in AutoCommandHandler, AutoSessionCallback and PrecacheService.
- Final lint: 0 errors, 44 warnings, 1 hint.
- WAVE-LOCAL-01D: incremental build passed in 30s. Package, version, original certificate, v2 signature, 16 KB ZIP alignment and absence of libkathttp3.so verified.
- WAVE-LOCAL-01E: local build engine C:\ALESHA-LABS\build-wave.ps1 completed its first full build/QC run in 2m 11s; APK build took 28s.
- APK: com.aleshalabs.wave.debug, versionCode 18, versionName 0.1.0-HTTP2ONLY-DEBUG, 26.82 MiB.
- APK SHA-256: A6526C54D3565B3410559C99B680DF6231477DEDCFA449B9473863040A52B4C4.
- Debug certificate SHA-256: 6dfdf53169ff195826563081ea9af414af5b731fafbb21825cf3d015565b20a9.
- Artifact: C:\ALESHA-LABS\artifacts\wave\ALESHA-WAVE-18-HTTP2-DEBUG-20261208-224750-A6526C54.apk.
- Unit tests: NOT AVAILABLE. No app unit test results; do not claim tests passed.
- Remaining QC: 44 lint warnings, native ELF alignment, explicit device regression/retention testing and build-engine failure-path validation.
- Previous CI-built v18 received owner normal-use acceptance. The local lint-fix APK has not received separate device acceptance.
- Local milestones completed without Codex execution or a new GitHub Actions build.
- HYBRID-02: Protocol V2, local-first execution and manual debug CI fallback. Default branch and permanent release workflow remain unchanged.
- Manual debug CI availability on GitHub is not yet verified.
- Next: review and synchronize protocol changes with owner approval, then continue WAVE-OTA-01A.
- No production signing, publication or merge authorized.

## STABILITY-02 — PASS (owner-reported normal use)
- Baseline: HTTP/2-only debug versionCode 18, code commit `6aa64ee936c3359ce7874c667d2e19cbed063edd`; CI run 47138039010 passed. No code changes during STABILITY-02 observation; later local lint fixes are recorded above.
- On 2026-12-06 at 13:44 WIB the owner reported the candidate passed normal use, with no observed bugs, crashes, freezes or force closes. Record this as positive owner-reported device acceptance, not independent log verification or exhaustive regression coverage.
- Follow-up 2026-12-07 22:59 WIB: owner reports all remains smooth and requests continuation. This is about 96h29m after the candidate CI completed on 2026-12-03 22:29:44 WIB, and after the planned earliest review. Accept normal-use stability on owner report; exact installation timestamp and independently measured 72-hour runtime are unavailable. Do not claim continuous playback or exhaustive tests.
- BUG-01 mitigation is successful in observed normal use so far; the upstream HTTP/3 defect itself is not fixed. Do not reintroduce KatHttp3 without separate justification and validation.
- Explicit retention and individual functional checks (playlists/favorites/history, screen-off, Bluetooth and network transitions) have not been separately reported. OPPO compatibility is not separately confirmed. No release, merge or permanent signing authorized. Proceed to OTA-01 design discussion; no application code changed.

## BUG-01 — HTTP/2-only stabilization candidate (CI verified; positive owner device report)
- Tested candidate code commit: `6aa64ee936c3359ce7874c667d2e19cbed063edd` on `wave-ui-01`.
- [CI run 47138039010](https://github.com/diyanwinner/aleshawave/actions/runs/47138039010): success, 2026-12-03 22:29:44 WIB (5m 57s total; Gradle 5m 27s).
- [APK artifact](https://github.com/diyanwinner/aleshawave/actions/runs/47138039010/artifacts/15744145438): ZIP archive 26,628,554 bytes, SHA-256 `6ce50817a5589aebdc225abcaf8b7f4c16ccdbaab3bbc6f12b591348860a23d3` (archive, not extracted APK digest). Previous v17 ZIP 32,934,209 bytes; about 19.15% smaller.
- CI log explicitly confirms `HTTP2-only APK: libkathttp3.so absent`. Verified package `com.aleshalabs.wave.debug`, versionCode 18, versionName `0.1.0-HTTP2ONLY-DEBUG`, APK Signature Scheme v2, certificate SHA-256 `6dfdf53169ff195826563081ea9af414af5b731fafbb21825cf3d015565b20a9` identical to previous builds. Temporary keystore cleanup succeeded. All CI checks passed.
- Owner reported two force closes on 2026-12-03 morning, on UI-06 versionCode 17. ADB crash and exit-info logs confirm native SIGABRT at 08:01:10 and 08:02:15 WIB (process exit record timestamps), both in libkathttp3.so, with ngtcp2 conn_update_timestamp assertion failing because last_ts <= ts is false. Native build ID matches the earlier 2026-12-01 23:30 crash involving destroyed mutex in kathttp3_client_cancel. Exact native lifecycle/threading trigger is not yet established; the earlier crash is a different failure signature in the same library.
- The supplied general logcat only covers approximately 22:16–22:18 WIB, not the morning crash lead-up. Exit-info also includes distinct system/user-requested exits; do not classify those as these two native crashes. Raw device logs are not committed.
- Repository inspection: HTTP/3 flavor includes KatHttp3 v0.1.32. Existing http2Only flavor excludes libkathttp3.so and uses Media3 DefaultHttpDataSource for playback, fallback NewPipe downloader and no-op application HTTP/3 initialization. Flavor has no applicationId suffix; same debug signing config, versionName suffix -HTTP2ONLY.
- Owner approved HTTP/2-only candidate on 2026-12-03 WIB, using hybrid workflow (direct GitHub edits and owner device QC; Codex reserved for complex engineering). Implemented debug versionCode 18, Makefile build/adbinstall now use existing http2Only flavor; CI builds and uploads that APK and fails if libkathttp3.so is present or package/version/certificate differ from the established identity. HTTP/3 source, production version and release signing/workflow remain untouched. This is mitigation/isolation, not a proven upstream native fix.
- STABILITY-01 on versionCode 17 did not meet zero-native-crash target. OTA-01 was held during observation. Candidate configuration changes were committed and CI verification passed; owner now accepts normal-use stability on v18. Separate functional/retention checks remain pending. No UI, database, provider or playback implementation code edited.

## STABILITY-01 — original normal-use observation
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
| STABILITY-01 | f48cd6d | Failed zero-crash criterion: two native crashes; candidate observation pending |
| BUG-01 | 6aa64ee | HTTP/2-only v18; CI passed; owner reports no recurrence so far |
| STABILITY-02 | 6aa64ee | PASS: owner normal-use acceptance on Dec 6 and follow-up Dec 7; exact install time unrecorded |

## Decisions
- Historical UI/signing changes used direct GitHub edits and GitHub Actions. Protocol V2 now prefers local build and QC; CI is a manual fallback.
- Persistent debug signing: existing owner-held debug keystore; environment restricted to `wave-ui-01`. Gradle uses explicit path in CI. CI verifies matching certificate and package before upload.
- Initial verification failures were traced to signer output parsing. Build Tools output in successful run: `V2 Signer: certificate SHA-256 digest:`. Do not restore the obsolete exact `Signer #1` parser.
- Release key/environment remains separate and must not be modified as part of debug work. Do not publish the debug build as production.
- Owner accepted Home and player appearance. UI-04 scope explicitly limited to Search's Daring/Pustaka tabs and Explore genre proportions. Settings, Home navigation, mini/full player, data and playback stay unchanged. Screenshots show mini-player below Home navigation; do not move it without a separate request.
- UI-04: portrait fits two genre cards across the available width; landscape can fit three. Preserve all genres and horizontal browsing, with compact text padding and matching loading widths. Search retains both modes, query state and back navigation; results and Settings are outside this scope.
- Debug versionCode 15 for first same-key upgrade test; release versionCode remains 14. Signing identity and workflow unchanged.
- ALESHA DEVELOPMENT PROTOCOL V2: local-first execution and checkpoint every task, see AGENTS.md.

## Next action — OTA-01 design and staged implementation (proposal)
- Source inspection at `607c198`: About.kt and VersionCheckWorker still query haturatu/ViMusic for debug only, compare parsed version names, and open external release pages. Production checker is hidden. The ALESHA repository is public; its signed APK QC workflow is manual, restricted to master, and does not publish releases. It still verifies both transport flavors at hard-coded release versionCode 14 and uses an older signer-output parser.
- Proposed OTA-01A: replace upstream update routing with ALESHA-owned, explicit channel metadata, versionCode comparison, no cross-channel updates, fail-closed error handling, manual check first. Use test fixtures for debug; do not publish debug keys/APKs or embed GitHub credentials. Preserve upstream attribution.
- Proposed OTA-01B: bounded APK download, size/SHA-256 validation, expected package, versionCode and signing certificate verification; invoke Android installer only with user consent. Keep playback, Room and accepted UI unchanged outside updater settings. Test malformed metadata, stale versions, mismatched signatures/packages, corrupted files, offline and interrupted downloads.
- Proposed release preparation: HTTP/2-only canonical production APK, owner-approved signing QC and explicit migration/retention testing. Debug and production IDs/keys differ, so initial production installation is separate; use verified database backup/restore and keep debug until confirmed. Review CI version and signer checks before any release.
- Proposed OTA-01C: owner-approved production distribution via GitHub Releases and versioned metadata, stable channel only; test two same-key releases and data retention before broader distribution. No VPS or embedded access token. Do not publish, merge or use permanent signing credentials without explicit approval. No redundant build for this documentation checkpoint.

## Open limitations
- First same-key in-place update and UI-04/UI-05 visual acceptance confirmed by owner. UI-06 visual acceptance confirmed by owner; STABILITY-01 functional and explicit data-retention checks remain open.
- BUG-01: native HTTP/3 crash evidence confirmed; mitigation accepted in owner normal use on v18. Exact upstream trigger and installation timestamp remain unknown; separate functional/retention checks pending.
- Settings and other unrequested screens retain legacy layouts; only Search results and Album detail are targeted in UI-06.
- Permanent release QC and OTA not completed.

For a new chat: read AGENTS.md, this checkpoint and PROJECT_CONTEXT.md, check branch HEAD and latest CI, continue the next unfinished task. Do not repeat verified milestones.

## WAVE-OTA-01A-FINAL

Status: CLOSED - debug checker validated.
Owner validation: 2026-12-09/10 WIB.

### Validated candidate
- Package: com.aleshalabs.wave.debug
- Version: 0.1.0-HTTP2ONLY-DEBUG
- Version code: 19
- Debug simulation fixture: version code 20
- Local build: PASS
- Unit tests: 8/8 PASS, zero skipped
- Lint: 0 errors, 52 warnings, 1 hint
- Original signing certificate and APK v2: PASS
- 16 KB ZIP alignment: PASS
- HTTP2-only packaging: PASS
- APK size: 26.55 MiB
- SHA256: 0EC731C3E1B081170945EA2929E08A54A9A64EC4C3603043D0A24ED9CB946DAB
- Artifact: ALESHA-WAVE-19-HTTP2-DEBUG-20261209-234526-0EC731C3.apk

### Owner-reported device QC
- In-place upgrade from v18: PASS
- Playlist, favorites and history retention: PASS
- Playback and background playback: PASS
- Manual update checker simulation: PASS
- Debug fixture in airplane mode: PASS
- Release notes and simulation labeling: PASS
- No download or install action in checker.

### Remaining limitations
- Production metadata endpoint not yet validated.
- Production network deadline not runtime-proven.
- APK download, integrity verification and installation pending.
- Permanent release signing and migration pending.
- Production version code remains 14.
- Lint warnings reviewed, not suppressed.
- Exact v18-to-v19 lint warning delta not established.

### Next milestone: WAVE-UI-07
- Remove unnecessary vertical navigation on single-tab screens.
- Horizontal navigation for multi-tab screens.
- Audit Explore, mood, playlist, album, artist and Settings routes.
- Correct header spacing and status/navigation bar safe areas.
- Preserve playback, navigation behavior and user data.

### Remaining roadmap
1. WAVE-UI-07: Nested navigation consistency.
2. WAVE-OTA-01B: Secure APK downloader.
3. WAVE-SECURITY-01: Exported service, WebView, Android Auto,
   App Links and obsolete resource review.
4. WAVE-RELEASE-01: Production signing and data migration.
5. WAVE-OTA-01C: Real OTA end-to-end validation.

Continue ALESHA Development Protocol V2.
Owner performs local builds and device QC.
No automatic CI, production publishing or merge authorized.
