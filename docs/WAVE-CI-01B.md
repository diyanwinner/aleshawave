# WAVE-CI-01B — isolated build and signing

`Signed APK QC` keeps manual dispatch from protected `master`. The unsigned
build runs on its own runner without an environment or signing secrets. It
requires reviewed Gradle verification metadata and uses strict verification,
with Gradle caches disabled. It builds the `unsignedQc` variants, checks APK
identity and transport separation, and uploads APKs with SHA-256 and the source
commit ID. `unsignedQc` inherits release code and resources but has no signing
configuration.

The isolated signing job starts on a fresh runner after the unsigned job
succeeds and an `alesha-wave-signing` reviewer approves it. It downloads the
named unsigned artifact from the current workflow run, checks the commit ID
and checksums, then uses Android SDK `zipalign` and `apksigner`. It never checks
out source or invokes Gradle or project scripts. Final APKs are verified for
signature, owner certificate fingerprint, alignment, package, version, label,
and SHA-256 before the 14-day QC artifact is uploaded. Signing material is
removed afterward.

## Dependency verification gate

`gradle/verification-metadata.xml` is still absent. Both jobs remain blocked
before signing secrets can be loaded. A generated checksum list is only an
inventory candidate, not proof. For each artifact, especially JitPack outputs,
record the exact coordinate, repository, source tag and commit, artifact hash,
and an independent source for that hash or a reproducible build comparison.
Review the evidence and commit Gradle verification metadata only after it
matches those independent sources. Run strict verification against a clean
cache on the unsigned runner. Do not approve the signing environment while
this gate is unresolved.

After the gate passes, download `ALESHA-WAVE-0.1.0-signed-qc` from the
completed Actions run and use `sha256sum -c SHA256SUMS.txt` in the extracted
directory before Android 15 manual QC. The workflow does not publish releases.
