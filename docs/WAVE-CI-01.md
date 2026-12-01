# WAVE-CI-01 — signed APK manual QC

The `Signed APK QC` workflow in `.github/workflows/release.yml` runs only via
**Actions → Signed APK QC → Run workflow**. Select `master` and check
`confirm_qc`. It has read-only repository permission, a guard for this
repository and `master`, and uses the `alesha-wave-signing` environment. It no
longer runs for tags or publishes GitHub Releases.

Before running, protect `master` against unreviewed changes to the workflow,
build scripts, and app code. Configure `alesha-wave-signing` with required
reviewers and a deployment branch restriction to `master`. Keep the four
existing signing secrets and `ALESHA_WAVE_CERT_SHA256` in repository settings;
only approve a run after reviewing its exact commit. Repository secrets are
available to code on an authorized run, so the environment approval is a
necessary owner-controlled gate.

The workflow restores the keystore into the temporary runner directory,
builds both signed release flavors, and verifies APK signing, certificate
SHA-256, package `com.aleshalabs.wave`, version code `14`, label
`ALESHA WAVE`, and version names `0.1.0` (HTTP/3) and `0.1.0-HTTP2ONLY`.
It then uploads a 14-day workflow artifact named
`ALESHA-WAVE-0.1.0-signed-qc` containing the two APKs and `SHA256SUMS.txt`.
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
