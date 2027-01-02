plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "fr.senshin.ia"
    compileSdk = 35
    // Voice UX guard for 1.10.18: wake handoff stays silent (no readiness TTS or custom tone).
    defaultConfig {
        applicationId = "fr.senshin.ia"
        minSdk = 26
        targetSdk = 35
        versionCode = 111
        versionName = "1.10.43"
        manifestPlaceholders["appLabel"] = "Senshin IA"
    }
    signingConfigs {
        // Public test-only key: keeps preview APK signatures stable across CI runs.
        // Never reuse this key for a production release.
        create("previewDebug") {
            storeFile = rootProject.file("ci/senshin-preview-debug.keystore")
            storePassword = "senshin-preview-test"
            keyAlias = "senshin-preview"
            keyPassword = "senshin-preview-test"
        }
        create("release") {
            storeFile = System.getenv("SENSHIN_KEYSTORE_PATH")?.let { file(it) }
            storePassword = System.getenv("SENSHIN_KEYSTORE_PASSWORD")
            keyAlias = "senshin-release"
            keyPassword = System.getenv("SENSHIN_KEYSTORE_PASSWORD")
        }
    }
    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".preview"
            versionNameSuffix = "-preview"
            signingConfig = signingConfigs.getByName("previewDebug")
            manifestPlaceholders["appLabel"] = "Senshin IA"
        }
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            manifestPlaceholders["appLabel"] = "Senshin IA"
            isMinifyEnabled = false
        }
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.core:core-ktx:1.15.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("net.java.dev.jna:jna:5.18.1@aar")
    implementation("com.alphacephei:vosk-android:0.3.75@aar")
    implementation("com.google.mlkit:genai-prompt:1.0.0")
    implementation(files("libs/spotify-app-remote-release-0.8.0.aar"))
    implementation("com.google.code.gson:gson:2.10.1")
    testImplementation("junit:junit:4.13.2")
}

