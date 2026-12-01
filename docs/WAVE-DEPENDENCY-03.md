# WAVE-DEPENDENCY-03 — candidate personal QC baseline

This document and `docs/candidates/UNTRUSTED-run-46678002112.xml` are review
material. The candidate file contains 920 components and 1,515 Gradle-created
SHA-256 values from the first secret-free run. It is deliberately outside
`gradle/verification-metadata.xml`, so the strict signing gate remains closed.

## Repository checksum classification

`tools/review_dependency_candidate.py` checked all 1,515 entries against the
mapped repository's published `.sha256` endpoint: 818 were consistent but
provenance-unverified, 697 unresolved, zero mismatched. No entry was classified
as publisher-authenticated or independently reproduced. The 818 matches do
not prove who built the binary. The 697 include absent checksum sidecars,
repository ambiguity, and all six KatHttp3, MonetCompat, and NanoJSON entries.
The script records a repository *candidate* for each entry; a positive
repository checksum demonstrates that repository served that coordinate.
`com.github` is not sufficient to infer JitPack: logback-android and Caffeine
matched Maven Central.

No dynamic, `latest`, or `SNAPSHOT` component version appeared in the first
candidate. The next secret-free audit uses a fresh GitHub runner and compares
every coordinate, artifact, and hash against the candidate. Any added,
removed, or changed entry needs review before baseline approval.

## Targeted source and binary observations

- KatHttp3 `v0.1.32` resolves to source commit
  `7291278b7f4aa9036ef294ff2c5f490cf7f42030`. The JitPack AAR hash
  matches the candidate and contains four ABI copies of `libkathttp3.so`.
  Source loads that native library and uses Cloudflare DNS-over-HTTPS by
  default. Native code and its build inputs need independent review or a
  reproducible comparison; matching JitPack bytes alone is insufficient.
- MonetCompat `0.4.1` resolves to commit
  `ed305e4f145950c0105df5ab00792172869a46f1`. The AAR matches the
  candidate and contains classes and Android resources, with no native
  library in the archive. Its JitPack AAR signature sidecar was unavailable.
- NanoJSON resolves to TeamNewPipe fork commit
  `e9d656ddb49a412a5a0a5d5ef20ca7ef09549996`; its JAR matches the
  candidate. The POM still names original `mmastrac/nanojson` SCM, so fork
  attribution needs special care. No native library or obvious process
  execution path appeared in the reviewed Java source.

## App surface and residual risk

The manifest requests internet, network state, notifications, wake lock,
media playback and data-sync foreground service, audio settings and local
media access. It allows Android backup. The reviewed source includes YouTube,
Google thumbnail/translation, KuGou, and Cloudflare DNS endpoints. The
baseline debug APK contains `libkathttp3.so` and
`libandroidx.graphics.path.so` for four ABIs. A WebView JavaScript bridge is
used for YouTube PoToken generation with network loads blocked in the WebView;
the code separately posts to YouTube. The log export path invokes Android's
`/system/bin/logcat`. These are existing behaviors, not new changes.

The Cloud network proxy blocked `api.osv.dev`, so a complete known-vulnerability
assessment has not been established. The next secret-free GitHub audit queries
OSV and saves either findings or an explicit feed-error file. No clean security
claim follows from an unavailable feed. The second inventory and both
unsigned APK inspections remain pending until that workflow completes.

## Owner decision

Keep signing at **NO-GO**. The owner may review the untrusted candidate,
second-run differences, OSV results, and unsigned Android 15 QC artifacts for
personal evaluation. Promoting hashes into strict verification metadata
requires explicit approval and stronger publisher or reproducible-build
evidence, especially for JitPack native code.
