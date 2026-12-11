import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.compose)
}
dependencies { implementation(project(":apps:ui")); testImplementation(kotlin("test")) }
tasks.test { systemProperty("repo.dir", rootProject.projectDir.absolutePath); testLogging { events("failed"); showStandardStreams = true; exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL } }

compose.desktop {
    application {
        mainClass = "app.shashwata.panchang.MainKt"
        nativeDistributions {
            // dmg (macOS), msi (Windows), deb and an app image (Linux; packaging/build-appimage.sh wraps the image into an .AppImage)
            val os = System.getProperty("os.name").lowercase()   // the plugin refuses formats that belong to another system
            when { "mac" in os -> targetFormats(TargetFormat.Dmg); "win" in os -> targetFormats(TargetFormat.Msi); else -> targetFormats(TargetFormat.Deb, TargetFormat.AppImage) }
            packageName = "ShashwataPanchang"
            packageVersion = "1.0.0"
            description = "Daily panchang, observances and tithi anniversaries. Works offline."
            vendor = "Shashwata R. Baliga"
            macOS { bundleID = "app.shashwata.panchang"; /* signing: see docs/release.md (certificate and notarisation are not in this repository) */ }
            windows { menuGroup = "Shashwata"; upgradeUuid = "6f1c1c1e-6f5c-4b0e-9a65-1d7b7d7c2a01" }
            linux { menuGroup = "Utility" }
        }
    }
}
