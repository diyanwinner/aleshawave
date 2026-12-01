# WAVE-BRAND-01 — ALESHA WAVE branding

## Scope

- Product: ALESHA WAVE, by ALESHA Labs. Tagline: “Sound Without Noise.”
- Package and application IDs remain `app.vimusic.android` and its existing build-type suffixes.
- The official ALESHA Labs symbol supplies the launcher, splash, and car icon artwork.
- The default dark palette uses Obsidian, Dark Surface, Graphite, Pearl White, Secondary Text, and Royal Purple. The existing Dynamic, Material You, and AMOLED choices remain available.
- New installations select the official default palette. The shared palette colors navigation selection, seek bars, playback controls, mini-player progress, favorites, and primary buttons. Existing saved appearance choices remain intact.
- About identifies ALESHA WAVE and ALESHA Labs, links this repository, and retains ViMusic upstream and GPL-3.0 attribution.
- Playback, streaming, database, stored user data, permissions, and notification behavior are outside this change.

## Baseline

WAVE-BUILD-01 was installed and manually tested on a Samsung Galaxy A05 running Android 15. Playback and screen-off playback worked. The existing baseline APK is `app/build/outputs/apk/http3/debug/app-http3-debug.apk` with SHA-256 `7f8383c92caf19911ed6adc3b01f0f5fbbee4833fc215808f1eb28dc6dcc79df`. A verified copy is kept outside the checkout at `/workspace/baselines/WAVE-BUILD-01/app-http3-debug.apk`. Do not rebuild until separately authorized.

## Official artwork and derived resources

The source is `ALESHA_Stacked_09_Royal_Purple.png` at the root of `diyanwinner/aleshawave` on GitHub. Its SHA-256 is `8133d417194de96d6fe3987484af2681488fb3bceef7a8762470d7498c330d24`, and its dimensions are 1800 × 1420 RGBA. The symbol occupies the transparent source rectangle `(430, 100, 1370, 863)`, separate from the wordmark and parent-brand tagline.

`tools/generate_brand_assets.py` crops that rectangle without changing its pixels and saves the exact 940 × 763 RGBA crop as `app/src/main/res/drawable-nodpi/alesha_symbol.png`. The launcher, splash, notification, car, and Play Store resources are proportional size derivatives of that crop. The Android 15 monochrome icon uses its alpha silhouette because the operating system applies its own color to themed icons. No path or gradient was redrawn.

The generated assets replace the prior ViMusic launcher WebP files and vector foregrounds. They use Obsidian `#0B0E14` wherever an icon background is needed. To regenerate after the repository checkout contains the official source, run `python3 tools/generate_brand_assets.py` from the repository root. The script checks the source checksum before writing resources.

## Changed file groups

- Identity and attribution: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/app/vimusic/android/ui/screens/settings/About.kt`, the three Android Auto display-title files, and `app/src/main/res/values*/strings.xml`.
- Theme and controls: `core/ui/src/main/kotlin/app/vimusic/core/ui/ColorPalette.kt`, `app/src/main/kotlin/app/vimusic/android/preferences/OldPreferences.kt`, the themed navigation and primary button components, player seek and play/pause controls, `app/src/main/res/values*/themes.xml`, and `app/src/main/res/values/colors.xml`.
- Artwork: `app/src/main/res/drawable-nodpi/`, `app/src/main/res/mipmap-*/ic_launcher*.webp`, `app/src/main/res/mipmap-xhdpi/ic_banner.webp`, `app/src/main/res/mipmap-anydpi-v26/ic_banner.xml`, and `app/src/main/ic_launcher-playstore.png`. The four obsolete ViMusic vector icon resources were removed.
- Reproduction: `tools/generate_brand_assets.py` and this QC document.

## Manual QC for the next build

1. Confirm the launcher shows the original ALESHA symbol at each icon shape and size, including Android 15 themed icons; check gradient, proportions, negative space, and Obsidian background.
2. Cold start and warm start: inspect the splash symbol and background, then confirm the visible app name is ALESHA WAVE.
3. Open About in English and Indonesian. Check the tagline, ALESHA Labs, the current source link, ViMusic attribution, and GPL-3.0 license link.
4. Inspect dark and light modes, the default palette, Dynamic and Material You options, navigation selection, player controls, seek bar, mini player, buttons, and selected items. Confirm readable text and visible focus/pressed states.
5. Update the previously installed app on Android 15. Confirm playlists, favorites, cache, playback history, and settings remain available.
6. Play online and cached tracks; test screen-off playback, media notification controls, background playback, and Android Auto branding if available.
7. Confirm the manifest still has the same package/application ID and permissions. Check that no new SDKs, services, or network requirements were introduced.

The WAVE-BRAND-01 APK has **not** been built in this milestone.
