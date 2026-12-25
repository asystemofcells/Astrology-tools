plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}
// Both apps for Ubuntu Touch: the shared screens as one page for the phone's own web engine. apps/touch/package.py turns it into two click packages.
kotlin {
    js(IR) { moduleName = "screens"; browser { commonWebpackConfig { outputFileName = "screens.js"; sourceMaps = false } }; binaries.executable() }
    sourceSets { jsMain.dependencies { implementation(project(":apps:ui")); implementation(npm("@js-joda/timezone", "2.21.1")) } }
}
