plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.google.services)
}

// Automatically sync custom icon images to res/drawable
val srcBalloon = file("src/main/hot-air-balloon.png")
val dstBalloon = file("src/main/res/drawable/hot_air_balloon.png")
if (srcBalloon.exists() && (!dstBalloon.exists() || dstBalloon.length() != srcBalloon.length())) {
    dstBalloon.parentFile.mkdirs()
    srcBalloon.copyTo(dstBalloon, overwrite = true)
}

val srcOculos = file("src/main/Oculos Icon.png")
val dstOculos = file("src/main/res/drawable/oculos_icon.png")
if (srcOculos.exists() && (!dstOculos.exists() || dstOculos.length() != srcOculos.length())) {
    dstOculos.parentFile.mkdirs()
    srcOculos.copyTo(dstOculos, overwrite = true)
}

android {
    namespace = "com.balloonvr.send"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.balloonvr.send"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    kotlinOptions {
        jvmTarget = "11"
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)

    // Firebase
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.database)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}