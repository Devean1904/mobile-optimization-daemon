plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.pbl.mobileopt"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.pbl.mobileopt" // provisional placeholder (ADR-007)
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
    }

    buildTypes {
        release {
            // Sideload distribution only (ADR-008); no Play signing this term.
            isMinifyEnabled = false
        }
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
    // Dependency direction: UI → domain → repositories/adapters (docs/02 §9).
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":data:local"))
    implementation(project(":data:android"))
}
