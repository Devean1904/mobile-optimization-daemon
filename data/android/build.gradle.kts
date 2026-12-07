plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.pbl.mobileopt.data.android"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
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
    // Standard collectors implement domain interfaces (docs/02 §9).
    implementation(project(":core:model"))
    implementation(project(":core:domain"))
    implementation(project(":data:local"))
    // delay() bounds the CPU/GPU first-sample warm-up window (already in the app runtime graph).
    implementation(libs.kotlinx.coroutines.core)
    testImplementation(libs.junit)
}
