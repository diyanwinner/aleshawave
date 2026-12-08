# ALESHA WAVE — Project context

Updated 2026-12-08 WIB. Read PROJECT_STATE.md for the active checkpoint.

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
- Canonical development candidate: HTTP/2-only debug (BUG-01, versionCode 18; CI passed, owner reports stable normal use); HTTP/3 source and both production release flavors retained. Existing release QC is distinct from debug CI.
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
- OTA-01 proposal: ALESHA-owned GitHub Releases and channel-specific metadata; staged manual checker, validated APK download and Android installer consent, then owner-approved HTTP/2-only production signing/migration and two-version update QC. No cross-channel updates, embedded credentials, or unrelated upstream updates. See PROJECT_STATE.md for source findings and proposed scope; no implementation or publication authorized yet.
- Before permanent release: review release workflow against current Build Tools output, run owner-authorized signed QC and verify data migration and same-key updates.
- ALESHA CINEMA is a separate future project, outside WAVE scope.

## Historical references
- WAVE-BRAND-01.md: initial branding and baseline.
- WAVE-SIGN-01.md: permanent release identity, data backup/restore, updater inventory.
- WAVE-CI-01.md: signed release QC design. Historical details (e.g. initial package IDs, exact signer output, baseline workspace) may no longer reflect active debug CI.
