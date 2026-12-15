import java.io.File
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
}

val signingPropertiesFile = File(
    System.getProperty("user.home"),
    ".gpl-signing/keystore.properties"
)

val signingProperties = Properties().apply {
    if (signingPropertiesFile.isFile) {
        signingPropertiesFile.inputStream().use { load(it) }
    }
}

fun signingPropertyOrNull(key: String): String? {
    return signingProperties.getProperty(key)?.takeIf { it.isNotBlank() }
}

android {
    buildFeatures {
        buildConfig = true
        compose = true
    }

    namespace = "com.gopakpak.learn"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.gopakpak.learn"
        minSdk = 24
        targetSdk = 36
        versionCode = 6
        versionName = "1.5.2"
        buildConfigField("Boolean", "ADMOB_ADS_ENABLED", "false")
    }

    signingConfigs {
        create("debugConfig") {
            storeFile = file("${rootDir}/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
        if (signingPropertiesFile.isFile) {
            create("release") {
                storeFile = File(signingPropertyOrNull("storeFile") ?: "")
                storePassword = signingPropertyOrNull("storePassword") ?: ""
                keyAlias = signingPropertyOrNull("keyAlias") ?: ""
                keyPassword = signingPropertyOrNull("keyPassword") ?: ""
            }
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debugConfig")
            applicationIdSuffix = ".debug"
            buildConfigField("Boolean", "ADMOB_SCREENSHOT_MODE", "false")
            manifestPlaceholders["ADMOB_APP_ID"] =
                "ca-app-pub-3940256099942544~3347511713"
            buildConfigField("String", "ADMOB_APP_ID", "\"ca-app-pub-3940256099942544~3347511713\"")
            buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_BANNER_MAIN_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_BANNER_PELAJARAN_DASAR_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_BANNER_PERCAKAPAN_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_BANNER_KUIS_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_BANNER_TEBAK_ARTI_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_BANNER_BACA_TULIS_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_BANNER_GAME_ID", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-3940256099942544/1033173712\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"ca-app-pub-3940256099942544/5224354917\"")
            buildConfigField("String", "ADMOB_NATIVE_ID", "\"ca-app-pub-3940256099942544/2247696110\"")
        }

        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            buildConfigField("Boolean", "ADMOB_SCREENSHOT_MODE", "false")
            signingConfigs.findByName("release")?.let { signingConfig = it }
            manifestPlaceholders["ADMOB_APP_ID"] =
                "ca-app-pub-4431273557001325~9136978129"
            buildConfigField("String", "ADMOB_APP_ID", "\"ca-app-pub-4431273557001325~9136978129\"")
            buildConfigField("String", "ADMOB_BANNER_ID", "\"ca-app-pub-4431273557001325/4436324943\"")
            buildConfigField("String", "ADMOB_BANNER_MAIN_ID", "\"ca-app-pub-4431273557001325/4436324943\"")
            buildConfigField("String", "ADMOB_BANNER_PELAJARAN_DASAR_ID", "\"ca-app-pub-4431273557001325/3707736635\"")
            buildConfigField("String", "ADMOB_BANNER_PERCAKAPAN_ID", "\"ca-app-pub-4431273557001325/7849006676\"")
            buildConfigField("String", "ADMOB_BANNER_KUIS_ID", "\"ca-app-pub-4431273557001325/6086487964\"")
            buildConfigField("String", "ADMOB_BANNER_TEBAK_ARTI_ID", "\"ca-app-pub-4431273557001325/8483431494\"")
            buildConfigField("String", "ADMOB_BANNER_BACA_TULIS_ID", "\"ca-app-pub-4431273557001325/1291337185\"")
            buildConfigField("String", "ADMOB_BANNER_GAME_ID", "\"ca-app-pub-4431273557001325/1043925173\"")
            buildConfigField("String", "ADMOB_INTERSTITIAL_ID", "\"ca-app-pub-4431273557001325/6064092223\"")
            buildConfigField("String", "ADMOB_REWARDED_ID", "\"ca-app-pub-4431273557001325/7407149392\"")
            buildConfigField("String", "ADMOB_NATIVE_ID", "\"ca-app-pub-4431273557001325/7866064377\"")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.activity:activity-compose:1.12.4")

    val composeBom = platform("androidx.compose:compose-bom:2026.06.01")
    implementation(composeBom)
    testImplementation(composeBom)

    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material3:material3-window-size-class")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.9.7")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.8.1")

    implementation("androidx.room:room-runtime:2.8.5")
    implementation("androidx.room:room-ktx:2.8.5")
    ksp("androidx.room:room-compiler:2.8.5")

    implementation("com.google.android.libraries.ads.mobile.sdk:ads-mobile-sdk:1.7.0")
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
    debugImplementation("androidx.compose.ui:ui-test-manifest")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.16.1")
    testImplementation("androidx.test:core-ktx:1.7.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("androidx.room:room-testing:2.8.5")
}
