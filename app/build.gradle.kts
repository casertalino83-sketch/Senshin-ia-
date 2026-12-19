import java.util.Base64
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
android {
    namespace = "fr.senshin.ia"
    compileSdk = 35
    defaultConfig {
        applicationId = "fr.senshin.ia"
        minSdk = 26
        targetSdk = 35
        versionCode = 9
        versionName = "1.0.8"
        manifestPlaceholders["appLabel"] = "Senshinia"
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
            manifestPlaceholders["appLabel"] = "Senshinia"
        }
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            manifestPlaceholders["appLabel"] = "Senshinia"
            isMinifyEnabled = false
        }
    }
    buildFeatures { compose = true }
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
}


val prepareSenshiniaLauncherIcon = tasks.register("prepareSenshiniaLauncherIcon") {
    val encodedIcon = rootProject.file("ci/senshinia-red-icon.webp.b64")
    val outputIcon = layout.projectDirectory.file("src/main/res/mipmap-nodpi/ic_launcher.webp")
    inputs.file(encodedIcon)
    outputs.file(outputIcon)
    doLast {
        val encoded = encodedIcon.readText().trim()
        val decoded = Base64.getDecoder().decode(encoded)
        outputIcon.asFile.parentFile.mkdirs()
        outputIcon.asFile.writeBytes(decoded)
    }
}

tasks.named("preBuild").configure {
    dependsOn(prepareSenshiniaLauncherIcon)
}
