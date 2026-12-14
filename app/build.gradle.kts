plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "ai.jumara.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "ai.jumara.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 14
        versionName = "0.2.3"
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("signing/jumara-release.jks")
            storePassword = System.getenv("JUMARA_SIGNING_PASSWORD") ?: ""
            keyAlias = "jumara-release"
            keyPassword = System.getenv("JUMARA_SIGNING_PASSWORD") ?: ""
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("com.google.android.gms:play-services-location:21.3.0")
    // Native interactive map engine; OpenGL ES backend for broad Android GPU compatibility.
    implementation("org.maplibre.gl:android-sdk-opengl:13.6.1")
    // Pure-Java readers: no Android native HDF5 binaries required.
    implementation("io.jhdf:jhdf:0.9.4")
    implementation("org.locationtech.proj4j:proj4j:1.1.5")
    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
