plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Optional module. PASTA FPS works without it; nothing else depends on this module's classes.
android {
    namespace = "com.pastafps.feature.shizuku"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        // AIDL for the Shizuku UserService (the supported replacement for the private Shizuku.newProcess).
        aidl = true
    }
}

dependencies {
    implementation(project(":core:designsystem"))

    // Official Shizuku API and its auto-initialization provider (UNVERIFIED versions).
    implementation(libs.androidx.shizuku.api)
    implementation(libs.androidx.shizuku.provider)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.viewmodel.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.kotlinx.coroutines.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
