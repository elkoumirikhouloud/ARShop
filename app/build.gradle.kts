plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.arshop"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.arshop"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
}

dependencies {
    implementation("androidx.appcompat:appcompat:1.6.1")
    // Maintained community fork of Google's Sceneform (wraps ARCore, no 3D model files needed)
    implementation("com.gorisse.thomas.sceneform:sceneform:1.23.0")
}
