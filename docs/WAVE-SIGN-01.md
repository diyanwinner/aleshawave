# WAVE-SIGN-01 — release identity and signing

## Accepted baseline and identity

WAVE-BUILD-01, WAVE-BRAND-01, and WAVE-BRAND-QC-01 passed. The Android 15
manual playback, screen-off playback, and Royal Purple branding baseline is
accepted. This milestone does not change playback, providers, database schema,
permissions, or UI. The original baseline APK is kept separately in
`/workspace/baselines/WAVE-BUILD-01/` in the current Cloud workspace.

The canonical HTTP/3 release uses label **ALESHA WAVE**, application ID
`com.aleshalabs.wave`, version name `0.1.0`, and version code `14`.
`http2Only` retains its `-HTTP2ONLY` version-name suffix; debug and nightly
retain their own application-ID and version-name suffixes. Kotlin/Java namespace
`app.vimusic.android` remains unchanged so manifest-relative component names,
generated `R` and `BuildConfig` imports, media service classes, and Room code
continue to resolve. The AndroidX Startup provider authority uses
`${applicationId}.androidx-startup`, so it follows each variant ID. No app-owned
FileProvider or custom URI scheme is declared. YouTube HTTPS deep-link hosts and
media intent filters are unchanged. Notification and precache action strings
still contain `app.vimusic.android`, but their pending intents are restricted
to the runtime package, so they do not depend on the installed application ID.

## Signing and key custody

Release signing reads only these environment variables:

| Variable | Purpose |
| --- | --- |
| `ALESHA_WAVE_KEYSTORE_PATH` | Readable path to the owner's keystore |
| `ALESHA_WAVE_KEYSTORE_PASSWORD` | Keystore password |
| `ALESHA_WAVE_KEY_ALIAS` | Signing alias |
| `ALESHA_WAVE_KEY_PASSWORD` | Private-key password |

All are required. `verifyReleaseSigning` is attached to the release variant
pre-build tasks and fails if a value or keystore is missing. Android Gradle
Plugin then validates the keystore and performs the actual signing. Debug and
nightly retain their separate signing configurations; neither is a production
release signer. Do not put passwords in Gradle command arguments, project
properties, logs, issue comments, or files in this repository.

On an owner-controlled, trusted computer, generate the **permanent** key once,
outside the repository. For example, choose a strong unique alias and run:

```sh
keytool -genkeypair -v -keystore /secure/path/alesha-wave-release.jks \
  -alias alesha-wave -keyalg RSA -keysize 4096 -validity 10000
```

Record the keystore and certificate SHA-256 fingerprints using `keytool -list
-v -keystore /secure/path/alesha-wave-release.jks` on that computer. Make two
encrypted backups in separate owner-controlled locations, retain the passwords
in a password manager, and verify one backup by restoring it to a temporary
path and comparing fingerprints. Never generate or store the permanent key in
Codex Cloud. A lost key prevents signed in-place updates; a changed key requires
a different application ID or a supported signing-key rotation process.

For GitHub Actions, store four secrets in the protected
`alesha-wave-signing` environment:
`ALESHA_WAVE_KEYSTORE_BASE64` (base64 of the keystore file),
`ALESHA_WAVE_KEYSTORE_PASSWORD`, `ALESHA_WAVE_KEY_ALIAS`, and
`ALESHA_WAVE_KEY_PASSWORD`. The release workflow decodes the keystore into the
runner's temporary directory, passes the path and secrets through environment
variables, verifies APK signatures, and removes the temporary keystore after
the job. The owner configured a required reviewer, disabled administrator
bypass, and restricted deployment to `master`. The repository variable
`ALESHA_WAVE_CERT_SHA256` contains the owner's recorded certificate SHA-256
fingerprint. The manual QC workflow does not publish a release and fails
before secret access until reviewed Gradle dependency verification metadata
exists. See `docs/WAVE-CI-01.md` for the workflow gate and download procedure.
Increment `versionCode` for every subsequent release.

## Migration from the accepted debug installation

The accepted debug app has ID `app.vimusic.android.debug` and a debug signing
certificate. The permanent release ID is a **different Android application**;
it installs alongside the debug app and cannot update it in place. Its sandbox
starts empty. Changing the release certificate later also prevents in-place
updates of that release ID.

1. Keep the working debug app installed. In its Database settings, use **Backup**
   to export a `.db` document via Android's document picker. Copy the document
   to an owner-controlled location and retain another copy before restoring.
2. Install the first owner-signed `com.aleshalabs.wave` release alongside it.
   In the new app's Database settings, use **Restore** with the exported file.
   The app stops its player service and exits after restore; reopen it.
3. Compare playlist counts and representative songs, favorites, and playback
   history on both apps. Only remove the debug app after checking the new one.

The exported Room `data.db` includes playlists, song favorites (`Song.likedAt`),
and playback events (`Event`) because these are database tables. It does **not**
include the separate private `preferences` SharedPreferences file, cached media,
downloaded media, or Android-granted permissions. Reconfigure appearance,
playback, data, auto-backup folder, and other settings manually; grant document
tree access and notification permission again if desired. Automatic database
backups are optional and are disabled by default. Android system backup is
allowed, but cross-application-ID transfer is not assured; the in-app database
export is the deliberate migration path. Current restore copies the selected
file into the Room database path and does not prevalidate its schema or
integrity, so use a backup created by the accepted app, keep the old app and
document until the restored app is verified, and test the restore on a spare
device or emulator before broad distribution.

## Updater inventory and future CI/OTA work

The existing About screen and `VersionCheckWorker` query GitHub releases for
`haturatu/ViMusic` through `repos/{owner}/{repo}/releases`. They parse dot
separated tag versions and choose the newest published, non-draft,
non-prerelease release with an uploaded APK MIME type. Manual checks open the
release page; periodic checks (off by default) create a notification whose
action also opens that page. There is no in-app APK download or installer.
With ALESHA WAVE version `0.1.0`, the current upstream endpoint could advertise
an unrelated ViMusic release. No updater code is changed in this milestone.

Before OTA work, select ALESHA WAVE's release endpoint and canonical APK,
require monotonically increasing version codes, verify download checksum and
certificate, handle Android package-installer consent, and test update and
rollback behavior. Future CI should verify package ID, exact version code/name,
label, APK signing certificate fingerprint, SHA-256, and both transport flavors
before publishing. In particular, the alternate HTTP/2 APK shares the release
application ID and version code; define a single canonical update path before
any automatic installation is implemented.

## Manual QC before first permanent release

- Confirm the four GitHub secrets and owner-held encrypted backups exist;
  compare signer fingerprint to the owner's record without printing secrets.
- Build and inspect the signed release APKs, application ID, label, version,
  icon, splash, permissions, and provider authorities.
- Install alongside the accepted debug app on Android 15; migrate a disposable
  copy of the database and verify playlists, favorites, history, settings,
  playback, screen-off playback, notifications, deep links, and Android Auto.
- Confirm a second release signed with the same owner key updates the first in
  place while retaining data. Disable or account for the upstream version check
  until the ALESHA endpoint is implemented.
