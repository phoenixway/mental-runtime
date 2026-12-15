plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val releaseVersion = rootProject.file("VERSION").readText().trim()
require(Regex("""[0-9]+\.[0-9]+\.[0-9]+""").matches(releaseVersion)) { "VERSION must use X.Y.Z" }
val buildId = providers.gradleProperty("mentatBuildId").orNull
val buildCode = providers.gradleProperty("mentatVersionCode").orNull
require((buildId == null) == (buildCode == null)) { "Provide both mentatBuildId and mentatVersionCode" }
require(buildId == null || Regex("[0-9]{14}").matches(buildId)) { "mentatBuildId must use YYYYMMDDHHmmss (UTC)" }
val androidVersionCode = buildCode?.let {
    requireNotNull(it.toIntOrNull()?.takeIf { code -> code in 2..2_100_000_000 }) { "Invalid mentatVersionCode" }
} ?: 1

android {
    namespace = "ua.mentalruntime"
    compileSdk = 35
    defaultConfig {
        applicationId = "ua.mentalruntime"
        minSdk = 26
        targetSdk = 35
        versionCode = androidVersionCode
        versionName = if (buildId == null) releaseVersion else "$releaseVersion.$buildId"
    }
    buildFeatures { compose = true }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
