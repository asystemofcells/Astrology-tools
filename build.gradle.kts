plugins {
    alias(libs.plugins.kotlin.multiplatform) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.compose) apply false
}

// Material 3 of the newer Compose brings kotlinx-datetime 0.7.1, from which Clock and Instant are gone: code compiled against 0.6 then stops the app at
// its first look at the time. This build of 0.7.1 still has them.
if (System.getenv("APPLE") == "1") subprojects { configurations.configureEach { resolutionStrategy.force("org.jetbrains.kotlinx:kotlinx-datetime:0.7.1-0.6.x-compat") } }
