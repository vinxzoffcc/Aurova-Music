import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Release signing key: kept outside the repo. Point AUROVA_KEYSTORE (or the default
// path below) at a keystore.properties with storeFile / storePassword / keyAlias / keyPassword.
// Without it, release builds fall back to the debug key so anyone can still build.
val keystoreProps = Properties().apply {
    val path = System.getenv("AUROVA_KEYSTORE") ?: "${rootDir.parentFile}/signing/keystore.properties"
    val f = file(path)
    if (f.exists()) f.inputStream().use { load(it) }
}

android {

    namespace = "com.aurova.music"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.aurova.music"
        minSdk = 31          // Android 12 — required for RenderEffect blur.
        targetSdk = 35
        // On GitHub Actions every build gets the next number automatically (run 12 -> 0.4.12), and the
        // release workflow tags the APK with the same version, so the in-app updater sees each build
        // as an update. On a normal local build the number is 0.
        val buildNo = (System.getenv("GITHUB_RUN_NUMBER") ?: "0").toIntOrNull() ?: 0
        versionCode = 100 + buildNo
        versionName = "0.4.$buildNo"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        // Fixed key shipped in the repo so every build (local or GitHub Actions) has the SAME
        // signature. Android only installs an update over the old app (keeping login, playlists
        // and settings) when the signature matches.
        create("aurova") {
            storeFile = file("signing/aurova-sign.p12")
            storePassword = "aurova-open-2026"
            keyAlias = "aurova"
            keyPassword = "aurova-open-2026"
        }
        if (keystoreProps.getProperty("storeFile") != null) {
            create("release") {
                storeFile = file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        // Debug builds install next to the real app instead of over it.
        debug {
            applicationIdSuffix = ".debug"
            signingConfig = signingConfigs.getByName("aurova")
        }
        release {
            // Optimized (R8); Compose is far smoother in release than debug.
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("aurova")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
    }

    // Satu APK per arsitektur (arm64-v8a + armeabi-v7a) untuk rilis GitHub. Hanya aktif kalau
    // dibuild dengan -PabiSplit (dipakai release.yml); build biasa tetap satu APK universal.
    splits {
        abi {
            isEnable = providers.gradleProperty("abiSplit").isPresent
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = false
        }
    }
}

dependencies {
    implementation(project(":innertube"))

    implementation(libs.androidx.core.ktx)
    // QR codes for chat rooms: draw (zxing core) and scan (zxing-android-embedded).
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
    // "Pilih akun" Google sign-in sheet (used only once WEB_CLIENT_ID is filled in)
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.gms:play-services-auth:21.2.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    debugImplementation(libs.androidx.ui.tooling)

    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.palette)
    implementation(libs.androidx.work)

    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.androidx.media3.session)
    implementation(libs.androidx.media3.ui)
    implementation(libs.androidx.media3.cast)
    androidTestImplementation(libs.junit)
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")

    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    implementation(libs.androidx.hilt.navigation.compose)

    implementation(libs.coil.compose)
    implementation(libs.kotlinx.serialization.json)
    // Pure-Java Opus decoder for the chord analysis (BSD-3-Clause, lostromb/concentus).
    implementation("io.github.jaredmdobson:concentus:1.0.2")
    // Person cut-out for the poster (Google ML Kit, Apache-2.0; the model ships inside the library)
    implementation("com.google.mlkit:segmentation-selfie:16.0.0-beta6")
    implementation(libs.coil.network.okhttp)

    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
}
