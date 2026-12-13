plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.vinyasvastha.bookmarkbrain"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.vinyasvastha.bookmarkbrain"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.000"
    }

    buildTypes {
        // test builds stay non-debuggable so the saved API key cannot be read over USB
        debug { isDebuggable = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { buildConfig = true }
    lint { checkReleaseBuilds = false }  // the lint tool is not cached for offline builds
    // the screen is shared with the Windows program
    sourceSets["main"].assets.srcDir("../../shared")
}
// no libraries: the UI is shared/app.html in a WebView, data is Android's built-in SQLite
