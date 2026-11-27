plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val surumNo = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

android {
    namespace = "com.kb.klavye"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.kb.klavye"
        minSdk = 26
        targetSdk = 34
        versionCode = surumNo
        versionName = "0.1.$surumNo"
    }

    signingConfigs {
        create("kb") {
            storeFile = rootProject.file("imza/kb-klavye.jks")
            storePassword = "kbklavye"
            keyAlias = "kb"
            keyPassword = "kbklavye"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("kb")
        }
        debug {
            signingConfig = signingConfigs.getByName("kb")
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
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
    androidResources {
        noCompress += listOf("tsv", "txt")
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
}
