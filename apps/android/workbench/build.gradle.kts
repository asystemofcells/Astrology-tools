import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
// one version for every app of this repository; the number Play compares is made from it (1.2.3 becomes 10203)
val ver: String = Properties().apply { file("../../../gradle.properties").inputStream().use { load(it) } }.getProperty("app.version")
android {
    namespace = "app.shashwata.workbench.android"
    compileSdk = 36
    defaultConfig {
        applicationId = "app.shashwata.workbench"; minSdk = 26; targetSdk = 36; versionName = ver; versionCode = ver.split(".").fold(0) { n, p -> n * 100 + p.toInt() }
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes { release { isMinifyEnabled = true; isShrinkResources = true; proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
    testOptions { animationsDisabled = true }
    // The screens are the same files the desktop apps compile (apps/ui); the two Latin fonts are shared as well. Android has its own Indian scripts.
    sourceSets["main"].kotlin.srcDir("../../ui/src/commonMain/kotlin")
    sourceSets["main"].kotlin.srcDir("../common/src/main/kotlin")      // what both Android apps share: files, printing, WhatsApp, Back
    sourceSets["main"].assets.srcDir("../../ui/src/fonts")
}
dependencies {
    implementation(project(":shared"))
    // Compose 1.7, the same line as Compose Multiplatform 1.7.1 on the desktop, so one set of screens fits both
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.material3:material3"); implementation("androidx.compose.foundation:foundation"); implementation("androidx.compose.ui:ui")
    implementation("androidx.activity:activity-compose:1.10.1"); implementation("androidx.core:core-ktx:1.15.0")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01")); androidTestImplementation("androidx.compose.ui:ui-test-junit4"); debugImplementation("androidx.compose.ui:ui-test-manifest")
    androidTestImplementation("androidx.test.ext:junit:1.3.0"); androidTestImplementation("androidx.test:runner:1.7.0"); androidTestImplementation("androidx.test:rules:1.7.0"); androidTestImplementation("androidx.test:core-ktx:1.7.0")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.7.0")   // older versions cannot inject touches on Android 16
}
