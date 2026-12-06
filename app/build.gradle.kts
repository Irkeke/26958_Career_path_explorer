import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
}

// The Google Services plugin fails the build when google-services.json is missing.
// Applying it conditionally lets the project build and run before Firebase is set up;
// the Setup Check screen then reports "Firebase: not configured".
if (file("google-services.json").exists()) {
    apply(plugin = "com.google.gms.google-services")
} else {
    logger.warn("CareerPathExplorer: app/google-services.json not found. Firebase features are disabled until you add it.")
}

// App Check debug token for debug builds (see README, "AI assistant setup").
// Comes from the APP_CHECK_DEBUG_TOKEN environment variable (a GitHub secret in CI)
// or appCheckDebugToken=... in local.properties. Only UUID characters are kept.
val appCheckDebugToken: String = run {
    val local = Properties().apply {
        val f = rootProject.file("local.properties")
        if (f.exists()) f.inputStream().use { load(it) }
    }
    (System.getenv("APP_CHECK_DEBUG_TOKEN") ?: local.getProperty("appCheckDebugToken") ?: "")
        .filter { it.isLetterOrDigit() || it == '-' }
}

android {
    namespace = "com.careerpathexplorer"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.careerpathexplorer"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "1.0.0"

        // Runs instrumented tests inside HiltTestApplication so tests can swap in fake repositories.
        testInstrumentationRunner = "com.careerpathexplorer.HiltTestRunner"
        // Firebase emulator integration tests run only when CI passes -PfirebaseEmulators=true.
        // Set here (not as a command-line runner argument) so it works with Gradle's configuration cache.
        testInstrumentationRunnerArguments["firebaseEmulators"] =
            providers.gradleProperty("firebaseEmulators").getOrElse("false")
        vectorDrawables { useSupportLibrary = true }
    }

    signingConfigs {
        // A fixed debug key committed to the repo, so every CI build is signed the same way:
        // a new APK installs over the old one, and the SHA-256 for Firebase never changes.
        // Debug keys are not secret (password "android" is the Android default).
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "APP_CHECK_DEBUG_TOKEN", "\"$appCheckDebugToken\"")
        }
        release {
            buildConfigField("String", "APP_CHECK_DEBUG_TOKEN", "\"\"")
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        // Unit tests run on the plain JVM; stubbed Android calls return defaults instead of throwing.
        unitTests.isReturnDefaultValues = true
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    // AndroidX core + lifecycle
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.datastore.preferences)

    // Compose
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    // Hilt
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)
    implementation(libs.androidx.hilt.navigation.compose)

    // Firebase (versions managed by the BoM)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.ai)
    implementation(libs.firebase.appcheck)
    // App Check provider: debug token for debug builds, Play Integrity for release builds.
    debugImplementation(libs.firebase.appcheck.debug)
    releaseImplementation(libs.firebase.appcheck.playintegrity)

    // Coroutines + serialization (bundled seed data is JSON)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)
    implementation(libs.kotlinx.serialization.json)

    // Unit tests (pure JVM)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)

    // Instrumented / UI tests
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.androidx.test.rules)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)
    kspAndroidTest(libs.kotlin.metadata.jvm)
}
