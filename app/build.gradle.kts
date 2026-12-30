plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.gejiesoft.vibelab.mujiang"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.gejiesoft.vibelab.mujiang"
        // Vibe Lab cloud rule: minSdk <= 35; 32 is the verified floor for PICO Spatial BOM 6.3.x.
        minSdk = 32
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters.add("arm64-v8a") }
        androidResources { noCompress += listOf(".bundle") }
    }

    buildTypes {
        debug { isMinifyEnabled = false }
        release {
            isMinifyEnabled = false
            // Vibe Lab signs every release APK with the platform key in the cloud.
            // No signingConfig by default => app-release-unsigned.apk, zero secrets in repo.
            // Local headset install only: ./gradlew assembleRelease -Pvibelab.localDebugSigning=true
            if ((project.findProperty("vibelab.localDebugSigning") as? String)?.toBoolean() == true) {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
    }

    // Android 16 / PICO OS 6 / Vibe Lab: 16 KB ELF page alignment.
    packaging {
        jniLibs { useLegacyPackaging = false }
        resources { excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions { jvmTarget = "11" }
    buildFeatures { compose = false }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(platform(libs.spatial.bom))
    implementation(libs.spatial.core)
    implementation(libs.spatial.foundation)
}

// PICO Spatial BOM requires upstream Compose UI artifacts to be excluded so that
// Spatial UI artifacts do not collide, even when this app uses a WebView host.
configurations.all {
    resolutionStrategy {
        exclude("androidx.compose.ui", "ui")
        exclude("androidx.compose.ui", "ui-graphics")
        exclude("androidx.compose.ui", "ui-text")
        exclude("androidx.compose.foundation", "foundation")
    }
}
