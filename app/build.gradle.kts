plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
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

    buildFeatures {
        compose = true
    }
}

dependencies {
    // Dependency direction: UI → domain → repositories/adapters (docs/02 §9).
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":data:local"))
    implementation(project(":data:android"))

    // AndroidX / Compose only — no third-party SDKs (ADR-020).
    implementation(platform(libs.compose.bom))
    implementation(libs.material3)
    implementation(libs.material.icons.core)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.core.ktx)
    implementation(libs.ui)
    implementation(libs.ui.tooling.preview)
    debugImplementation(libs.ui.tooling)

    testImplementation(libs.junit)
}
