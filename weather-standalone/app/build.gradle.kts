plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val weatherBuildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 26

android {
    namespace = "ai.jumara.weatherlab"
    compileSdk = 35

    defaultConfig {
        applicationId = "ai.jumara.weatherlab"
        minSdk = 26
        targetSdk = 35
        versionCode = weatherBuildNumber
        versionName = "0.1.$weatherBuildNumber"
        buildConfigField("int", "WEATHER_BUILD_NUMBER", weatherBuildNumber.toString())
    }

    signingConfigs {
        create("release") {
            storeFile = rootProject.file("../signing/jumara-release.jks")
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
        buildConfig = true
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.0")
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("io.jhdf:jhdf:0.9.4")
    implementation("org.locationtech.proj4j:proj4j:1.1.5")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
