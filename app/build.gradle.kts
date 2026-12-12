import org.jetbrains.kotlin.compose.compiler.gradle.ComposeFeatureFlag
import java.io.File

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.parcelize")
    alias(libs.plugins.ksp)
}

android {
    val codeNamespace = "app.vimusic.android"

    namespace = codeNamespace
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "com.aleshalabs.wave"

        minSdk = 24
        targetSdk = 36

        versionCode = 14
        versionName = project.version.toString()

        multiDexEnabled = true
    }

    flavorDimensions += "httpTransport"
    productFlavors {
        create("http3") {
            dimension = "httpTransport"
            isDefault = true
        }

        create("http2Only") {
            dimension = "httpTransport"
            versionNameSuffix = "-HTTP2ONLY"
        }
    }

    splits {
        abi {
            reset()
            isUniversalApk = true
        }
    }

    signingConfigs {
        getByName("debug") {
            System.getenv("ALESHA_WAVE_DEBUG_KEYSTORE_PATH")?.takeIf(String::isNotBlank)?.let { path ->
                storeFile = file(path)
                storeType = "JKS"
                storePassword = "android"
                keyAlias = "androiddebugkey"
                keyPassword = "android"
            }
        }
        create("ci") {
            storeFile = System.getenv("ANDROID_NIGHTLY_KEYSTORE")?.let { file(it) }
            storePassword = System.getenv("ANDROID_NIGHTLY_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("ANDROID_NIGHTLY_KEYSTORE_ALIAS")
            keyPassword = System.getenv("ANDROID_NIGHTLY_KEYSTORE_PASSWORD")
        }
        create("release") {
            storeFile = System.getenv("ALESHA_WAVE_KEYSTORE_PATH")?.takeIf(String::isNotBlank)?.let(::file)
            storePassword = System.getenv("ALESHA_WAVE_KEYSTORE_PASSWORD")
            keyAlias = System.getenv("ALESHA_WAVE_KEY_ALIAS")
            keyPassword = System.getenv("ALESHA_WAVE_KEY_PASSWORD")
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-DEBUG"
            manifestPlaceholders["appName"] = "ALESHA WAVE"
        }

        release {
            isMinifyEnabled = true
            isShrinkResources = true
            manifestPlaceholders["appName"] = "ALESHA WAVE"
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }

        create("nightly") {
            initWith(getByName("release"))
            matchingFallbacks += "release"

            applicationIdSuffix = ".nightly"
            versionNameSuffix = "-NIGHTLY"
            manifestPlaceholders["appName"] = "ALESHA WAVE"
            signingConfig = signingConfigs.findByName("ci")
        }
    }

    buildFeatures {
        buildConfig = true
    }

    compileOptions {
        isCoreLibraryDesugaringEnabled = true
    }

    packaging {
        // Keep native libraries uncompressed so AGP can place every .so on a 16 KiB ZIP boundary.
        jniLibs {
            useLegacyPackaging = false
        }
        resources.excludes.add("META-INF/**/*")
    }

    androidResources {
        @Suppress("UnstableApiUsage")
        generateLocaleConfig = true
    }

    lint {
        // Translations are maintained independently from source changes; missing
        // locales must not block verification of Android/API correctness.
        disable += "MissingTranslation"
    }
}

val verifyReleaseSigning = tasks.register("verifyReleaseSigning") {
    group = "verification"
    description = "Fails release builds when owner-controlled signing credentials are unavailable."
    doLast {
        val required = listOf(
            "ALESHA_WAVE_KEYSTORE_PATH",
            "ALESHA_WAVE_KEYSTORE_PASSWORD",
            "ALESHA_WAVE_KEY_ALIAS",
            "ALESHA_WAVE_KEY_PASSWORD"
        )
        check(required.all { !System.getenv(it).isNullOrBlank() }) {
            "Release signing is not configured. Set all ALESHA_WAVE signing environment variables."
        }
        check(File(System.getenv("ALESHA_WAVE_KEYSTORE_PATH")).let { it.isFile && it.canRead() }) {
            "The release keystore is unavailable or unreadable."
        }
    }
}

tasks.configureEach {
    if (name.matches(Regex("pre.*ReleaseBuild"))) {
        dependsOn(verifyReleaseSigning)
    }
}

androidComponents {
    // Increment only the development APK for each distributed debug update.
    // The permanent release version and its signed-QC workflow stay unchanged.
    onVariants(selector().withBuildType("debug")) { variant ->
        variant.outputs.forEach { output -> output.versionCode.set(20) }
    }

    onVariants(selector().withFlavor("httpTransport" to "http2Only")) { variant ->
        variant.packaging.jniLibs.excludes.add("**/libkathttp3.so")
    }
}

kotlin {
    jvmToolchain(libs.versions.jvm.get().toInt())
    compilerOptions {
        freeCompilerArgs.add("-Xannotation-default-target=param-property")
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

composeCompiler {
    if (project.findProperty("enableComposeCompilerReports") == "true") {
        val dest = layout.buildDirectory.dir("compose_metrics")
        metricsDestination = dest
        reportsDestination = dest
    }
}

dependencies {
    coreLibraryDesugaring(libs.desugaring)
    testImplementation(libs.junit)

    implementation(projects.compose.persist)
    implementation(projects.compose.preferences)
    implementation(projects.compose.routing)
    implementation(projects.compose.reordering)

    implementation(fileTree(projectDir.resolve("vendor")))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.activity)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.util)
    // Compose pulls graphics-path transitively. Pin the current release so its native binary uses
    // 16 KiB ELF segment alignment instead of an older transitive version.
    implementation(libs.androidx.graphics.path)
    implementation(libs.compose.shimmer)
    implementation(libs.compose.lottie)
    implementation(libs.compose.material3)
    implementation(libs.compose.lifecycle)
    implementation(libs.compose.viewmodel)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.core)
    implementation(libs.coil.network.okhttp)
    implementation(libs.palette)
    implementation(libs.monet)
    runtimeOnly(projects.core.materialCompat)

    implementation(libs.exoplayer)
    implementation(libs.exoplayer.dash)
    implementation(libs.exoplayer.workmanager)
    implementation(libs.media3.session)
    implementation(libs.car.app)
    implementation(libs.car.projected)
    implementation(libs.media.compat)
    implementation(libs.media3.datasource.okhttp)

    implementation(libs.workmanager)
    implementation(libs.workmanager.ktx)

    implementation(libs.kotlin.coroutines)
    implementation(libs.kotlin.immutable)
    implementation(libs.kotlin.datetime)

    implementation(libs.room)
    implementation(libs.room.paging)
    ksp(libs.room.compiler)

    implementation(libs.paging.runtime)
    implementation(libs.paging.compose)

    implementation(libs.log4j)
    implementation(libs.slf4j)
    implementation(libs.logback)
    implementation(libs.okhttp)
    implementation(libs.okhttp.brotli)
    // KatHttp3 code and native libraries exist only in the HTTP/3 source set.
    add("http3Implementation", "com.github.haturatu:kathttp3:v0.1.32")
    implementation(libs.newpipe.nanojson)
    implementation(libs.re2j)
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.26.4")

    implementation(projects.providers.github)
    implementation(projects.providers.youtubeMusic)
    implementation(projects.providers.kugou)
    implementation(projects.providers.lrclib)
    implementation(projects.providers.sponsorblock)
    implementation(projects.providers.translate)
    implementation(projects.providers.common)
    implementation(projects.core.data)
    implementation(projects.core.ui)

}

tasks.register("verifyDebug16kZipAlignment") {
    group = "verification"
    description = "Verifies that every native library in the debug APK is 16 KiB ZIP-aligned."
    dependsOn("assembleDebug")

    doLast {
        val zipalign = android.sdkComponents.sdkDirectory.get().asFile
            .resolve("build-tools/${android.buildToolsVersion}/zipalign")
        check(zipalign.isFile) { "zipalign was not found: $zipalign" }

        val apks = layout.buildDirectory.dir("outputs/apk/debug").get().asFileTree
            .matching { include("*.apk") }
            .files
            .sorted()
        check(apks.isNotEmpty()) { "No debug APK was produced." }

        apks.forEach { apk ->
            providers.exec {
                commandLine(zipalign.absolutePath, "-c", "-P", "16", "-v", "4", apk.absolutePath)
            }.result.get().assertNormalExitValue()
        }
    }
}
