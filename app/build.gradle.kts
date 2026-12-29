plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.artvault.android"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.artvault.android"
        minSdk = 26
        targetSdk = 36
        val releaseNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 0
        val isReleaseBuild = gradle.startParameter.taskNames.any { it.contains("Release", ignoreCase = true) }
        // Keep preview-release versionCodes above CI debug APKs so the official
        // signed APK can replace an older CI-installed build in place.
        versionCode = if (isReleaseBuild) 20000 + releaseNumber else 10000 + releaseNumber
        versionName = if (releaseNumber > 0) "1.0.$releaseNumber" else "1.0.0-dev"
    }

    signingConfigs {
        create("release") {
            storeFile = file(System.getenv("ARTVAULT_KEYSTORE_PATH") ?: "missing-artvault-release.jks")
            storePassword = System.getenv("ARTVAULT_KEYSTORE_PASSWORD")?.trim()
            keyAlias = System.getenv("ARTVAULT_KEY_ALIAS")?.trim()
            keyPassword = System.getenv("ARTVAULT_KEY_PASSWORD")?.trim()
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.05.01"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")\n    implementation("com.squareup.okhttp3:okhttp-sse:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("com.squareup.okhttp3:okhttp-urlconnection:4.12.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
}
