plugins {
    id("com.android.application")
}

val releaseKeystorePath: String? = System.getenv("NTP_KEYSTORE")
val hasReleaseKeystore = !releaseKeystorePath.isNullOrBlank() && file(releaseKeystorePath).exists()

android {
    namespace = "com.vietglass.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.ntp.launcher"
        minSdk = 21
        targetSdk = 35
        versionCode = 3
        versionName = "1.0.2"

        ndk {
            abiFilters += listOf("armeabi-v7a")
        }
    }

    androidResources {
        localeFilters += listOf("vi")
    }

    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }

    signingConfigs {
        if (hasReleaseKeystore) {
            create("release") {
                storeFile = file(releaseKeystorePath!!)
                storeType = "PKCS12"
                storePassword = System.getenv("NTP_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("NTP_KEY_ALIAS")
                keyPassword = System.getenv("NTP_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            isCrunchPngs = true
            vcsInfo {
                include = false
            }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("release")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        resources {
            excludes += listOf(
                "/META-INF/{AL2.0,LGPL2.1}",
                "/META-INF/versions/**",
                "DebugProbesKt.bin"
            )
        }
    }
}

dependencies {
    // Zero runtime dependencies — pure Android Framework SDK for < 1 MB APK!
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
}
