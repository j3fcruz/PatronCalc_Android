import java.util.Properties
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

// Release signing is read from keystore.properties (git-ignored). Without it,
// release builds are produced unsigned and the debug build is unaffected.
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

android {
    namespace = "com.patronhubdevs.patroncalc"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.patronhubdevs.patroncalc"
        minSdk = 26
        targetSdk = 36          // Google Play: API 36 required for new apps/updates since 2026-08-31
        versionCode = 8
        versionName = "1.6.0"   // 1.0.0 = port of desktop v1.4.2; 1.1.0 adds Engineering mode, 1.2.0 adds home-screen widget, 1.3.0 adds theme system, 1.4.0 adds Programmer/Engineering to the widget, 1.4.1 = ViewModel delegates to engine classes (no feature change), 1.5.0 adds Engineering formula solver, 1.6.0 adds 24 converter categories (data storage/rate, time, electrical, ...)
    }

    signingConfigs {
        if (keystoreProps.isNotEmpty()) {
            create("release") {
                storeFile = rootProject.file(keystoreProps.getProperty("storeFile"))
                storePassword = keystoreProps.getProperty("storePassword")
                keyAlias = keystoreProps.getProperty("keyAlias")
                keyPassword = keystoreProps.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfigs.findByName("release")?.let { signingConfig = it }
        }
        debug {
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }

    lint {
        // local.properties is a machine-local, git-ignored file (sdk.dir). Android lint flags
        // unescaped Windows paths in it, and its analysis is cached without tracking that file,
        // so a stale PropertyEscape error can survive deleting or fixing it. It is not app code.
        disable += "PropertyEscape"
        abortOnError = true
    }

    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1}" }
}

kotlin { compilerOptions { jvmTarget.set(JvmTarget.JVM_17) } }

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
