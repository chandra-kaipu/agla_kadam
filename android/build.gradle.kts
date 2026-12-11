plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}

// Keep build outputs outside OneDrive so OneDrive sync never locks dex/intermediate files.
val localBuildRoot = System.getenv("LOCALAPPDATA")?.let { file("$it/AglaKadamBuild") }
if (localBuildRoot != null) {
    layout.buildDirectory.set(file("$localBuildRoot/root"))
    subprojects {
        layout.buildDirectory.set(file("$localBuildRoot/${project.name}"))
    }
}
