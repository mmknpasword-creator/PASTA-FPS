plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.pastafps.core.model"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    // Exposed to consumers: domain models and repository interfaces use Flow, AppResult and Bitmap.
    api(project(":core:common"))
    api(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
}
