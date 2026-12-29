plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}
// Set once for your official GitHub repository when building public releases.
val updateRepository = providers.gradleProperty("mangaReaderUpdateRepository").orElse("").get().trim()
require(updateRepository.isEmpty() || (
    updateRepository.matches(Regex("[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_.-]{1,100}")) &&
    updateRepository.substringAfter('/') !in listOf(".", "..")
)) { "mangaReaderUpdateRepository must be owner/repository, not a URL." }

// Signing material must stay outside this project/repository. Never use debug signing for public APKs.
val signingVars = listOf("MANGAREADER_KEYSTORE", "MANGAREADER_STORE_PASSWORD",
    "MANGAREADER_KEY_ALIAS", "MANGAREADER_KEY_PASSWORD").associateWith { System.getenv(it) }
val hasReleaseSigning = signingVars.values.all { !it.isNullOrBlank() }
require(hasReleaseSigning || signingVars.values.all { it.isNullOrBlank() }) {
    "Incomplete release signing configuration; supply all four MANGAREADER signing variables or none."
}
// Compare a shrunk release only after native compile and device tests.
val shrinkRelease = providers.gradleProperty("nReaderShrinkRelease").orElse("false").get().toBooleanStrict()
if (hasReleaseSigning) {
    val privateStore = file(signingVars.getValue("MANGAREADER_KEYSTORE")!!).canonicalFile
    require(privateStore.isFile && !privateStore.toPath().startsWith(rootProject.projectDir.canonicalFile.toPath())) {
        "Production signing keystore must be an existing file outside the source repository."
    }
}
android {
    namespace = "no.mangareader.app"
    compileSdk = 35
    defaultConfig {
        applicationId = "no.mangareader.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 29
        versionName = "0.26"
        buildConfigField("String", "UPDATE_REPOSITORY", "\"$updateRepository\"")
    }
    buildFeatures { compose = true; buildConfig = true }
    signingConfigs {
        if (hasReleaseSigning) {
            create("publicRelease") {
                storeFile = file(signingVars.getValue("MANGAREADER_KEYSTORE")!!)
                if (storeFile?.extension.equals("p12", ignoreCase = true)) storeType = "PKCS12"
                storePassword = signingVars.getValue("MANGAREADER_STORE_PASSWORD")
                keyAlias = signingVars.getValue("MANGAREADER_KEY_ALIAS")
                keyPassword = signingVars.getValue("MANGAREADER_KEY_PASSWORD")
            }
        }
    }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = shrinkRelease
            isShrinkResources = shrinkRelease
            if (shrinkRelease) proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("publicRelease")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    // Patched 4.12 series; explicitly control the network client version.
    implementation("com.squareup.okhttp3:okhttp:4.12.1")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    testImplementation("junit:junit:4.13.2")
}
