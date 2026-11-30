plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
}

android {
    namespace = "com.silicondreams.send"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.silicondreams.send"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        // The relay server you host (see /relay). Phones use this to reach each other
        // over the internet. Change it to your own domain, e.g. "wss://relay.yoursite.com".
        // The app also lets the user override it in Settings at runtime.
        buildConfigField("String", "DEFAULT_RELAY_URL", "\"wss://silicon-send-relay.onrender.com\"")

        // Paste your RELEASE signing certificate's SHA-256 here (see SECURITY.md) to turn on
        // the anti-tamper signature check. Leave blank during development to disable it.
        buildConfigField("String", "RELEASE_CERT_SHA256", "\"\"")

        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = true          // R8 code shrinking + obfuscation
            isShrinkResources = true        // remove unused resources
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions {
        kotlinCompilerExtensionVersion = "1.5.14"
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons.extended)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.coroutines.android)
    implementation(libs.okhttp)
    implementation(libs.zxing.core)
    implementation(libs.zxing.embedded)
}
