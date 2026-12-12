# ALESHA WAVE — Project context

Updated 2026-12-12 WIB. Read PROJECT_STATE.md for the active checkpoint.

## Product
- ALESHA Labs personal Android music application; tagline **Sound Without Noise.**
- Fork of ViMusic (haturatu/ViMusic), retaining upstream acknowledgments and GPL-3.0 licensing. Kotlin, Jetpack Compose, Gradle, Room local data, Media3/ExoPlayer and existing music providers.
- Royal Purple / Obsidian identity, clean and comfortable mobile UI, low overhead. No new VPS, cloud database, or recurring service cost planned; GitHub Actions subject to its usage limits.
- Preserve playback, screen-off playback, existing user data and features. No unnecessary redesign of accepted player controls.
- Target manual testing: Samsung Galaxy A05, Android 15. Owner performs device QC and uses the local Windows build engine for build, lint, testing, signing and static APK verification.

## Development workflow V2

- Local-first: ChatGPT architecture/review, Codex scoped coding/documentation, owner PowerShell build and QC.
- Local repository: C:\ALESHA-LABS\alesha-wave.
- Build engine: C:\ALESHA-LABS\build-wave.ps1.
- Verified artifacts: C:\ALESHA-LABS\artifacts\wave.
- JDK 17, SDK 37.1, Build Tools 37.0.0, patched NewPipeExtractor v0.26.3.
- Keep WAVE and EXPERIENCE build/signing configurations separate.
- HTTP2-only debug is the canonical local candidate.
- GitHub Actions is an owner-authorized manual fallback, subject to default-branch workflow availability.
- Local validation is not a substitute for actual device acceptance.
- Missing automated tests are reported as NOT AVAILABLE.
- See AGENTS.md for the complete execution policy.

## Identity
- Kotlin namespace: `app.vimusic.android`.
- Development ID: `com.aleshalabs.wave.debug`; production ID: `com.aleshalabs.wave`.
- Stable development signing uses a separate owner-held debug key and a branch-restricted GitHub environment. Permanent release signing stays owner-controlled; do not expose key material or use it for debug.
- Canonical validated development candidate: HTTP/2-only debug versionCode 19 (OTA-01A; owner local build, 8/8 unit tests, static APK checks and device QC passed). HTTP/3 source and both production release flavors are retained. Existing release QC is distinct from debug CI.
- Android requires matching package/signing identity for in-place updates; bump versionCode for distributed updates. Migration from an older debug signing identity may require uninstall after a verified backup. The in-app Room database backup includes playlists/favorites/history but not all settings/cache/media/permissions (see WAVE-SIGN-01).

## Design and roadmap
- UI-01/02: redesigned full player and mini-player; UI-02 owner accepted.
- UI-03: portrait home bottom navigation, branded homepage, default dark Royal Purple palette. Owner confirmed on phone; targeted refinements requested; other screens not globally redesigned.
- UPDATE-01: stable debug signing; CI verification passed and owner confirmed direct update without uninstall from debug versionCode 14 to 15. Signing/update milestone complete; explicit data retention check pending.
- UI-04: horizontal Daring/Pustaka search tabs and two complete mood/genre cards across portrait; preserve Home, full/mini player, Settings, and playback. Debug versionCode 15; CI verified and owner confirmed successful direct update. Owner accepted UI layout; explicit data retention and functional regression QC pending.
- UI-05: portrait artist profile horizontal navigation and compact artwork; all six tabs/actions retained, landscape unchanged. Debug versionCode 16; CI passed and owner accepted the visual result. Functional QC pending.
- UI-06: portrait Search results and Album detail horizontal category navigation, compact album artwork; debug versionCode 17. Preserve accepted UI-05 artist profile and existing data/playback. CI passed; owner accepted UI-06 and reported satisfactory full-album playback.
- STABILITY-01: approximately 72 hours of normal use on unchanged UI-06, evening 2026-12-02 to evening 2026-12-05 WIB; review actual functional and data-retention results before OTA-01.
- BUG-01: confirmed two native SIGABRT crashes on UI-06, 2026-12-03, in KatHttp3/ngtcp2 timestamp assertion. Owner approved existing HTTP/2-only flavor as mitigation candidate; debug build/CI configured for versionCode 18 with explicit native-library exclusion and identity checks. CI passed for `6aa64ee` and verified APK contains no `libkathttp3.so`, same certificate/package and versionCode 18. Owner reported no bugs, crashes, freezes or force closes on 2026-12-06 13:44 WIB. STABILITY-01 original baseline failed zero-crash criterion; HTTP/2-only mitigation shows positive results. No upstream fix claimed.
- STABILITY-02: PASS for owner-reported normal use. Follow-up 2026-12-07 22:59 WIB confirms all remains smooth, about 96h29m after CI completion. Exact installation time, continuous runtime and separate functional/data-retention checks are unverified. Proceed to OTA-01 design discussion on the accepted HTTP/2-only baseline.
- OTA-01A is CLOSED for the owner-validated HTTP2-only debug versionCode 19 candidate: manual ALESHA checker in About, strict package/channel/versionCode metadata validation and a local versionCode 20 debug simulation fixture. Owner local build, 8/8 unit tests, static APK checks and device QC passed on 2026-12-09/10 WIB; see the WAVE-OTA-01A-FINAL checkpoint. The stable release metadata asset and production networking remain unvalidated. OTA-01B remains the separate bounded APK download, integrity/package/signature verification and consent-based installer milestone; production publication and two-version QC remain owner-controlled.
- OTA-01B1 is an unvalidated source checkpoint within OPEN OTA-01B. Its separate explicit-call engine accepts only revalidated stable production metadata, reuses the OTA-01A trusted release/CDN policy, bounds redirects, time and APK size, streams to an app-private partial file, and publishes a private APK only after exact size, SHA-256, package, newer versionCode and exact installed signing-certificate checks. Debug fixtures remain simulation-only and cannot reach the transfer. Cancellation and failures remove unpublished files; JVM policy tests are present but unexecuted. Signing rotation is unsupported. No installer/UI hookup, FileProvider or install permission exists yet; those belong to OTA-01B2 after owner review and validation. No B1 build, lint, tests, static APK QC or device QC has run.
- OTA-01B1-R1 hardens this unvalidated engine: no-replace hard-link publication tracks only current-transfer ownership; private OTA cache storage is excluded from backup; interrupted transfers and process-death staging files are cleaned; verified APK retention is capped at one after success, with the previous file kept through replacement verification. Cancellation cannot publish a verified path, and EOF must arrive before the network deadline. A fresh size/hash/package/version/signer revalidation gate is required immediately before the future OTA-01B2 installer handoff; B2 must also hold the selected file alive until installation has consumed it. Platform archive parsing provides identity metadata but is not claimed as a separate full cryptographic APK signature verification. A dedicated verifier such as apksig would require owner approval as a new dependency; none was added. UI-07 and OTA-01B remain OPEN, with R1 build/lint/tests/static APK QC/device QC NOT RUN.
- OTA-01B2 is an unvalidated source checkpoint: post-verification publication commit precedes old-file retention cleanup, and a protected callback holds the APK lease through fresh revalidation and `PackageInstaller` session staging. Production-only manifest overlay declares `REQUEST_INSTALL_PACKAGES` and a private explicit result receiver; the debug manifest explicitly removes that permission, and debug remains a display-only fixture. About adds explicit download/install controls, progress, localized failures, Android unknown-source permission explanation and a fresh action after returning from settings. Android system confirmation and callback success remain authoritative; session commit itself is not success. Unsubmitted sessions are abandoned and next explicit attempt cleans owned orphans. No FileProvider, external file URI, silent install or new dependency was added. Full independent APK cryptographic signature verification remains outside the platform package parsing checks and would need a reviewed verifier dependency. UI-07 and OTA-01B remain OPEN; B2 build/lint/tests/static APK QC/device QC are NOT RUN.
- UI-07 pending owner validation: shared portrait nested navigation removes single-tab rails and shows horizontally scrollable tabs for Settings and built-in playlists. Nested top and bottom insets are owned once by the correct container; compact headers separate titles and actions and apply only to nested portrait `Scaffold` routes. Home, Explore, Artist, Album, Search, Search Results and accepted player/navigation behavior remain guarded. See PROJECT_STATE.md for route impact and device QC checklist.
- Before permanent release: review release workflow against current Build Tools output, run owner-authorized signed QC and verify data migration and same-key updates.
- ALESHA CINEMA is a separate future project, outside WAVE scope.

## Historical references
- WAVE-BRAND-01.md: initial branding and baseline.
- WAVE-SIGN-01.md: permanent release identity, data backup/restore, updater inventory.
- WAVE-CI-01.md: signed release QC design. Historical details (e.g. initial package IDs, exact signer output, baseline workspace) may no longer reflect active debug CI.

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


## WAVE-V20-QC - 2026-12-12

- UI-07: CLOSED.
- Debug versionCode: 20.
- Build: PASS.
- Lint: 0 errors, 55 warnings.
- Unit tests: PASS 24/24.
- Device QC: owner-confirmed PASS 8/8.
- Original signing certificate: PASS.
- 16 KB ZIP alignment: PASS.
- HTTP2-only: PASS.
- APK size: 26.64 MiB.
- SHA256: 93AA7299E45C8FAD544E075FC457B14CB109FCCDCEAB50AC3FE6E56739013469
- Navigation, playback and user data: PASS.
- Debug update fixture v21: PASS.
- Production OTA installation remains unvalidated.
- OTA-01B remains OPEN.
- Production versionCode remains 14.
- Next: checkpoint sync, focused security review and family release.
- Scope: lightweight family music application. Avoid unnecessary complexity.
