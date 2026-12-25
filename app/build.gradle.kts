import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Release signing is read from the environment (CI secrets) or from an untracked local.properties.
// Nothing secret is written here, and a machine without them still builds an unsigned release.
val signingProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

fun secret(name: String): String? =
    System.getenv(name)?.takeIf { it.isNotBlank() }
        ?: signingProps.getProperty(name)?.takeIf { it.isNotBlank() }

android {
    namespace = "com.stardust.modernmywe"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.stardust.modernmywe"
        minSdk = 26
        targetSdk = 34
        versionCode = 10
        versionName = "1.3.0"
    }

    signingConfigs {
        val store = secret("MMW_KEYSTORE_FILE")
        if (store != null) {
            create("release") {
                storeFile = rootProject.file(store)
                storePassword = secret("MMW_KEYSTORE_PASSWORD")
                keyAlias = secret("MMW_KEY_ALIAS")
                keyPassword = secret("MMW_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
        debug {
            // The demo data and the demo captcha generator live in src/debug only, so the debug
            // build keeps the applicationId suffix-free while release ships none of it.
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    testOptions {
        unitTests.isIncludeAndroidResources = false
    }
    lint {
        abortOnError = true
        warningsAsErrors = false
        // The release build is checked by the debug lint run; this keeps R8 the only release gate.
        checkReleaseBuilds = false
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.06.00")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.1")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material:material-ripple")
    implementation("androidx.compose.material:material")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.webkit:webkit:1.11.0")
    implementation("androidx.fragment:fragment-ktx:1.8.2")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("io.github.oneuiproject:icons:1.1.0")

    testImplementation("junit:junit:4.13.2")
    // Android ships org.json, but a JVM unit test needs a real implementation of it.
    testImplementation("org.json:json:20240303")
}
