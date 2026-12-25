plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.androidx.baselineprofile)
    alias(libs.plugins.androidx.room)
}

configurations.configureEach {
    resolutionStrategy.force(libs.kotlinMetadataJvm)
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(17)
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

android {
    namespace = "com.example.lifeos"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.example.lifeos"
        minSdk = 36
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            // AGP 9.3+: code + resource shrinking (R8). See
            // https://developer.android.com/topic/performance/app-optimization/enable-app-optimization
            optimization {
                enable = true
            }
        }
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.adaptiveNavSuite)
    implementation(libs.composeAdaptive)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    implementation(libs.kotlinx.serialization.core)

    // Room
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    // ViewModel
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlinMetadataJvm)
    implementation(libs.androidx.hilt.navigation.compose)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)

    // Material Icons Extended
    implementation(libs.androidx.compose.material.icons.extended)

    // Glance widgets
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)

    // DataStore preferences
    implementation(libs.androidx.datastore.preferences)

    // Biometric app lock
    implementation(libs.androidx.biometric)

    // SAF DocumentTree helpers (G1b sync folder)
    implementation(libs.androidx.documentfile)

    // Geofencing for context reminders
    implementation(libs.playServicesLocation)

    // Fiş OCR (on-device) + Health Connect opt-in
    implementation(libs.mlkitTextRecognition)
    implementation(libs.zxing.core)
    implementation(libs.androidxHealthConnect)

    // WorkManager (opt-in otomatik G1 sync)
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    // App Functions (sistem / agent kısayolları)
    implementation(libs.androidx.appfunctions)
    ksp(libs.androidx.appfunctions.compiler)

    // Sync parolaları: Tink Aead + Keystore; legacy ESP migrasyonu için security-crypto
    implementation(libs.tinkAndroid)
    implementation(libs.androidx.security.crypto)

    // Baseline Profiles (installed on release)
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baseline-profile"))

    testImplementation(libs.junit)
    // android.jar org.json yalnizca stub; JVM testleri gercek uygulamayi kullanir.
    testImplementation(libs.org.json)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}

// Robolectric'in SDK 36 sanal cihazi Java 21 ister; uygulama derlemesi 17 toolchain'de kalir.
tasks.withType<Test>().configureEach {
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(21)) })
}
