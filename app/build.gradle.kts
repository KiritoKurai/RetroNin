plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("app.cash.paparazzi")
}

android {
    namespace = "cat.kirito.retronin"
    compileSdk = 35

    defaultConfig {
        applicationId = "cat.kirito.retronin"
        minSdk = 26
        targetSdk = 35
        // Cada build de GitHub Actions puja el número de versió automàticament
        versionCode = 100 + (System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0)
        versionName = "0.4.0"
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    // Clau fixa (repo privat): així cada APK nou s'instal·la per sobre de l'anterior
    // sense haver de desinstal·lar. Si la canvies, caldrà desinstal·lar una vegada.
    signingConfigs {
        create("retronin") {
            storeFile = file("retronin.keystore")
            storePassword = "retronin-kirito"
            keyAlias = "retronin"
            keyPassword = "retronin-kirito"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("retronin")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("retronin")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        // Els nuclis libretro es carreguen amb dlopen: millor extrets i sense "strip".
        jniLibs.useLegacyPackaging = true
        jniLibs.keepDebugSymbols += "**/*.so"
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.compose.ui:ui-tooling-preview")

    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Motor d'emulació (frontend libretro per a Android, GPL-3.0)
    implementation("com.github.Swordfish90:LibretroDroid:0.14.0")

    testImplementation("junit:junit:4.13.2")
}

tasks.withType<Test>().configureEach {
    testLogging {
        events("failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}
