plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.google.ksp)
}

android {
    namespace = "com.pastafps.core.data"
    compileSdk = 35
    defaultConfig { minSdk = 26 }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

// Room writes the schema JSON here so future migrations can be verified.
ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    api(project(":core:model"))
    implementation(project(":core:common"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.kotlinx.coroutines.android)
    // ML Kit (UNVERIFIED versions). OCR for Latin, Chinese, Japanese, Korean. Arabic OCR is not included.
    implementation(libs.androidx.ml.text.recognition)
    implementation(libs.androidx.ml.text.recognition.chinese)
    implementation(libs.androidx.ml.text.recognition.japanese)
    implementation(libs.androidx.ml.text.recognition.korean)
    implementation(libs.androidx.ml.language.id)
    implementation(libs.androidx.ml.translate)
    testImplementation(libs.junit)
}
