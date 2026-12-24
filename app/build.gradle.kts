import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// version.properties is rewritten by the release pipeline (semantic-release). versionCode always grows:
// major * 1_000_000 + minor * 1_000 + patch (same scheme as the other family apps).
val semver: String = Properties().apply { rootProject.file("version.properties").inputStream().use { load(it) } }
    .getProperty("VERSION_NAME").trim()
val semverParts = semver.substringBefore('-').split('.').map { it.toInt() }
require(semverParts[1] < 1000 && semverParts[2] < 1000) { "minor/patch must stay below 1000 for the versionCode scheme" }

// Signing: CI environment (KEYSTORE_FILE, KEYSTORE_PASSWORD, KEY_ALIAS, KEY_PASSWORD) or the git-ignored
// signing/keystore.properties on a developer machine. Nothing secret is committed.
val localSigning = Properties().apply {
    rootProject.file("signing/keystore.properties").takeIf { it.isFile }?.inputStream()?.use { load(it) }
}
fun signingSecret(name: String): String? =
    System.getenv(name)?.takeIf { it.isNotBlank() } ?: localSigning.getProperty(name)?.takeIf { it.isNotBlank() }
val releaseKeystore = signingSecret("KEYSTORE_FILE")?.let { rootProject.file(it) }?.takeIf { it.isFile }

android {
    namespace = "de.elmouddene.umrah"
    compileSdk = 36

    defaultConfig {
        applicationId = "de.elmouddene.umrah"
        minSdk = 26
        targetSdk = 36
        versionCode = maxOf(1, semverParts[0] * 1_000_000 + semverParts[1] * 1_000 + semverParts[2])
        versionName = semver
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    androidResources {
        // Nur diese Sprachen buendeln (DE ist die Standardsprache in res/values).
        localeFilters += listOf("de", "ar")
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = signingSecret("KEYSTORE_PASSWORD")
                keyAlias = signingSecret("KEY_ALIAS")
                keyPassword = signingSecret("KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            // Testfassung neben der echten App. Sie hat einen anderen Schluessel und darf nie echte Dokumente bekommen.
            applicationIdSuffix = ".test"
            versionNameSuffix = "-test"
        }
        release {
            isMinifyEnabled = false
            // Never falls back to the debug key: without a release keystore the release build fails (see below).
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

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    implementation(project(":core"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.android)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.biometric)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

tasks.matching { it.name == "assembleRelease" || it.name == "packageRelease" }.configureEach {
    val signed = releaseKeystore != null
    doFirst {
        if (!signed) throw GradleException("No release keystore (KEYSTORE_FILE / signing/keystore.properties): refusing to build an unsigned release.")
    }
}
