// Standalone JVM build: runs the app's real API client (data/api, data/auth) against a live
// EventEU server. Not part of the Android build. See README.md.
pluginManagement {
    repositories { gradlePluginPortal(); mavenCentral() }
}
dependencyResolutionManagement {
    repositories { mavenCentral() }
}
rootProject.name = "eventeu-contract-test"
