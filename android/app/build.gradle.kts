plugins {
    id("com.android.application") version "8.13.2"
    id("org.jetbrains.kotlin.android") version "2.2.21"
    id("org.jetbrains.kotlin.plugin.compose") version "2.2.21"
}
val separateTestApp = providers.gradleProperty("epochSideBySide")
    .map { it.equals("true", ignoreCase = true) }.getOrElse(false)

android {
    namespace = "org.pulsr"
    compileSdk = 36
    defaultConfig {
        applicationId = if (separateTestApp) "org.epochhealth.ce5diagnostic.v089a" else "org.epochhealth.storage"
        manifestPlaceholders["epochAppLabel"] = if (separateTestApp) "EPOCH HEALTH CE5 TEST" else "EPOCH HEALTH"
        minSdk = 31
        targetSdk = 36
        versionCode = 18
        versionName = "0.8.9-dev"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    testOptions.unitTests.isIncludeAndroidResources = true
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.10.01"))
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    testImplementation("org.robolectric:robolectric:4.16")
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test:runner:1.7.0")
}
