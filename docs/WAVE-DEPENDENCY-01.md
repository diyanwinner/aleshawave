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

## WAVE-DEPENDENCY-02 repository checks

The `logback-android:3.0.0` POM is available from Maven Central and absent at
the corresponding JitPack URL; its `com.github` group alone does not imply a
JitPack download. KatHttp3 and MonetCompat POMs identify their GitHub source
repositories and are served by JitPack. NanoJSON's JitPack coordinate uses
the TeamNewPipe fork commit `e9d656ddb49a412a5a0a5d5ef20ca7ef09549996`,
whose GitHub commit page exists; its POM still refers to the original
`mmastrac/nanojson` SCM, so source attribution must account for that fork.
JitPack did not provide a `.asc` signature for the checked MonetCompat AAR.
These checks establish repository candidates, not binary authenticity.

The owner supplied the ZIP from audit run `46678002112` (artifact
`15505507401`). Its SHA-256 is
`20b718c2d039c82792f7221d0395f6edcafd750756aab8dfdd328ab069738c56`.
Direct XML inspection confirms 920 components, 1,515 Gradle-generated SHA-256
entries, zero trusted PGP key entries, and a log ending in 413 successful
Gradle tasks. The ZIP contains no unsigned APKs; it contains the candidate
metadata, resolution log, and warning README. The owner's GitHub ZIP digest
comparison is accepted as a transfer-integrity observation, not publisher
proof.

`tools/review_dependency_candidate.py` compares candidate entries with
publisher `.sha256` files at the actual Maven Central path. For the ten
`com.github.*` artifact entries, four match Maven Central checksums:
logback-android AAR and POM, and Caffeine JAR and Gradle module metadata.
The remaining six (KatHttp3, MonetCompat, NanoJSON) have no Maven Central
checksum at those coordinates. There is no proven mismatch. JitPack's lack of
independent signatures or reproducible binary comparisons remains unresolved.
Publisher checksum matches are useful corroboration but do not by themselves
authenticate a publisher key or justify copying all generated hashes into
trusted Gradle verification metadata.

`.github/workflows/dependency-audit.yml` is a separate manual workflow with
read-only permissions and no signing environment or secrets. It can inventory
the graph, attempt both unsigned builds, and upload an explicitly **untrusted**
metadata candidate for review on a GitHub runner. It does not populate the
trusted `gradle/verification-metadata.xml` gate. Strict verification, actual
unsigned APK paths, identity, and transport separation remain unvalidated
until reviewed metadata exists and both unsigned builds succeed.
