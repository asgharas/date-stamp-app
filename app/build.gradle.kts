import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Google's published AdMob sample ids (developers.google.com/admob/android/test-ads).
val TEST_APP_ID = "ca-app-pub-3940256099942544~3347511713"
// Adaptive banner and rewarded test units.
val TEST_BANNER_UNIT = "ca-app-pub-3940256099942544/9214589741"
val TEST_REWARDED_UNIT = "ca-app-pub-3940256099942544/5224354917"

fun prop(name: String, fallback: String): String =
    (project.findProperty(name) as String?)?.takeIf { it.isNotBlank() } ?: fallback

android {
    namespace = "com.luminalabs.datestamp"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.luminalabs.datestamp"
        // 29 = Android 10: saving to Pictures/ through MediaStore needs no storage permission
        // on every supported phone (same floor as VibeCut).
        minSdk = 29
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        // AdMob ids. Set admobAppId, admobBannerUnit, admobEditorBannerUnit and
        // admobRewardedUnit in
        // ~/.gradle/gradle.properties (or this project's gradle.properties) once the AdMob
        // app exists. Until then the app uses Google's published test ids, which never pay
        // and never count as invalid traffic.
        manifestPlaceholders["admobAppId"] = prop("admobAppId", TEST_APP_ID)
        buildConfigField("String", "ADMOB_BANNER_UNIT", "\"${prop("admobBannerUnit", TEST_BANNER_UNIT)}\"")
        buildConfigField("String", "ADMOB_EDITOR_BANNER_UNIT", "\"${prop("admobEditorBannerUnit", TEST_BANNER_UNIT)}\"")
        buildConfigField("String", "ADMOB_REWARDED_UNIT", "\"${prop("admobRewardedUnit", TEST_REWARDED_UNIT)}\"")
    }

    // Upload key stays out of git (keystore.properties + upload/), same as VibeCut.
    // Without it, release still builds, just unsigned.
    val keystoreProps = Properties().apply {
        val f = rootProject.file("keystore.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    signingConfigs {
        if (keystoreProps.getProperty("storePassword", "CHANGE_ME") != "CHANGE_ME") {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }
    buildTypes {
        debug {
            manifestPlaceholders["admobAppId"] = TEST_APP_ID
            // Debug builds always show test ads, even with real ids set: clicks on your own
            // live ads during testing can get the AdMob account suspended.
            buildConfigField("String", "ADMOB_BANNER_UNIT", "\"$TEST_BANNER_UNIT\"")
            buildConfigField("String", "ADMOB_EDITOR_BANNER_UNIT", "\"$TEST_BANNER_UNIT\"")
            buildConfigField("String", "ADMOB_REWARDED_UNIT", "\"$TEST_REWARDED_UNIT\"")
        }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.exifinterface)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.coil.compose)
    implementation(libs.billing.ktx)
    implementation(libs.play.services.ads)
    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
