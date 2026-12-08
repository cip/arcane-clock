plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
fun buildStringValue(name: String): String {
    val value = System.getenv(name).orEmpty().replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "")
    return "\"$value\""
}
val stableTrack = System.getenv("ARCANE_STABLE") == "1"
val requestedCode = System.getenv("ARCANE_VERSION_CODE")
val buildCode = requestedCode?.toIntOrNull() ?: if (requestedCode == null && !stableTrack) 1 else error("Invalid or missing version code")
require(buildCode in 1..2100000000)
if (stableTrack) require(buildCode > 1)
fun requiredEnv(name: String): String = System.getenv(name)?.takeIf { it.isNotBlank() } ?: error("Missing $name")
android {
    signingConfigs {
        if (stableTrack) create("stable") {
            storeFile = file(requiredEnv("ARCANE_KEYSTORE"))
            storePassword = requiredEnv("ARCANE_STORE_PASSWORD")
            keyAlias = requiredEnv("ARCANE_KEY_ALIAS")
            keyPassword = requiredEnv("ARCANE_KEY_PASSWORD")
        }
    }
    buildTypes {
        getByName("debug") {
            if (stableTrack) signingConfig = signingConfigs.getByName("stable")
        }
    }
    namespace = "at.cip.arcaneclock"
    compileSdk = 35
    defaultConfig {
        applicationId = if (stableTrack) "at.cip.arcaneclock" else "at.cip.arcaneclock.preview"
        minSdk = 26
        targetSdk = 35
        versionCode = buildCode
        versionName = "0.1.1"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("boolean", "STABLE_TRACK", stableTrack.toString())
        buildConfigField("String", "SOURCE_SHA", buildStringValue("GITHUB_SHA"))
        buildConfigField("String", "SOURCE_REF", buildStringValue("GITHUB_REF"))
        buildConfigField("String", "CI_RUN", buildStringValue("GITHUB_RUN_ID"))
        buildConfigField("String", "CI_ATTEMPT", buildStringValue("GITHUB_RUN_ATTEMPT"))
    }
    buildFeatures { compose = true; buildConfig = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.animation:animation-core")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation(platform("androidx.compose:compose-bom:2024.12.01"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test:runner:1.6.2")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    debugImplementation("androidx.compose.ui:ui-test-manifest")
}
