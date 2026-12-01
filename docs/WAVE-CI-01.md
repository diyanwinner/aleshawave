# WAVE-CI-01 — signed APK manual QC

The `Signed APK QC` workflow in `.github/workflows/release.yml` runs only via
**Actions → Signed APK QC → Run workflow**. Select `master` and check
`confirm_qc`. It has read-only repository permission, a guard for this
repository and `master`, and uses the `alesha-wave-signing` environment. It no
longer runs for tags or publishes GitHub Releases.

The owner has protected `master` and configured `alesha-wave-signing` with a
required reviewer, no administrator bypass, and a deployment branch
restriction to `master`. The four signing secrets are stored only in that
environment; `ALESHA_WAVE_CERT_SHA256` remains a repository variable. Review
the exact commit before approving a run.

The NewPipeExtractor source is pinned to commit
`caae86c943857cc6e1a762e3488d6a14e9cf7800` for existing `v0.26.3`.
The Gradle 9.9.2 wrapper checksum comes from the official Gradle distribution
checksum endpoint. External Actions are pinned to commits checked against
their official tags. Gradle configuration and build caches are disabled.

**Blocker:** `gradle/verification-metadata.xml` is absent. The workflow fails
before accessing signing secrets until checksums for all resolved artifacts,
including JitPack, are independently verified and reviewed. Do not trust
checksums generated solely from the downloaded artifacts being checked.
The separate unsigned build and signing jobs are detailed in
`docs/WAVE-CI-01B.md`.

Once the blocker is resolved, the unsigned runner builds both release flavors.
After approval, a separate runner restores the keystore into its temporary
directory, signs the validated APKs, and verifies APK signing, certificate
SHA-256, package `com.aleshalabs.wave`, version code `14`, label
`ALESHA WAVE`, and version names `0.1.0` (HTTP/3) and `0.1.0-HTTP2ONLY`.
It then uploads a 14-day workflow artifact named
`ALESHA-WAVE-0.1.0-signed-qc` containing the two APKs and `SHA256SUMS.txt`.
It also checks HTTP/3 versus HTTP/2-only native library and bytecode separation.
The HTTP/3 APK is the canonical Android 15 QC candidate.

To download: open the completed workflow run on GitHub Actions, scroll to
**Artifacts**, download `ALESHA-WAVE-0.1.0-signed-qc`, extract the ZIP, and
check `SHA256SUMS.txt` against the extracted APKs. Install the HTTP/3 APK on a
test device and verify playback, screen-off playback, notification controls,
branding, playlists, favorites, history, and database restore. Keep the
accepted debug app and its backup until migration QC passes.

The release build hides the upstream ViMusic update controls and its worker
returns without a notification. WAVE-OTA-01 must implement an ALESHA-owned
update source before restoring update checks.
