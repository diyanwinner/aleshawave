# WAVE-DEPENDENCY-01 — evidence and blocker

The secret-free Cloud bootstrap used a disposable Gradle user home and
`--write-verification-metadata sha256 :app:dependencies`. It failed before a
complete dependency graph was available: Gradle could not resolve
`com.autonomousapps.dependency-analysis:3.20.4` from its configured plugin
repositories. A direct HTTP request to the Gradle Plugin Portal marker URL
returned 200, so this observation does not prove an upstream artifact is
missing. No verification metadata was generated or committed.

## Evidence status

| Artifact or source | Result |
| --- | --- |
| NewPipeExtractor local source | Existing `v0.26.3` matches pinned commit `caae86c943857cc6e1a762e3488d6a14e9cf7800`; it is an included source build, not a downloaded NewPipeExtractor binary. |
| `com.github.haturatu:kathttp3:v0.1.32` | JitPack POM and AAR respond; GitHub tag `v0.1.32` resolves to `7291278b7f4aa9036ef294ff2c5f490cf7f42030`. Binary hash and reproducibility are unverified. |
| `com.github.KieronQuinn:MonetCompat:0.4.1` | GitHub tag `0.4.1` resolves to `ed305e4f145950c0105df5ab00792172869a46f1`. Binary hash is unverified. |
| `com.github.TeamNewPipe:nanojson:e9d656ddb49a412a5a0a5d5ef20ca7ef09549996` | JitPack JAR responds. The coordinate contains a full source commit, but binary reproducibility and independent hash are unverified. |
| `com.github.tony19:logback-android:3.0.0` | Declared in the version catalog; artifact provenance and hash remain unverified. |
| Remaining direct and transitive dependencies | Full graph could not be resolved in the clean Cloud bootstrap. Checksums and PGP signature coverage remain unverified. |

No mismatched artifact has been established. An HTTP response or Gradle's
generated hash does not prove publisher authenticity. For JitPack, compare the
published POM, Gradle module metadata, AAR/JAR contents, and native binaries
against a reproducible build of the exact source commit. Where publishers
provide signatures or official checksum manifests, verify those independently
before adding Gradle verification entries. Record exceptions individually;
do not add broad exclusions.

`.github/workflows/dependency-audit.yml` is a separate manual workflow with
read-only permissions and no signing environment or secrets. It can inventory
the graph, attempt both unsigned builds, and upload an explicitly **untrusted**
metadata candidate for review on a GitHub runner. It does not populate the
trusted `gradle/verification-metadata.xml` gate. Strict verification, actual
unsigned APK paths, identity, and transport separation remain unvalidated
until reviewed metadata exists and both unsigned builds succeed.
