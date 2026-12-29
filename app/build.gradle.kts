plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "online.emnolyx.keyboard"
    compileSdk = 35
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    defaultConfig {
        applicationId = "online.emnolyx.keyboard"
        minSdk = 23
        targetSdk = 35
        versionCode = 9
        versionName = "3.4.0"
    }
}
