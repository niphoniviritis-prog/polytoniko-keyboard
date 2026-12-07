plugins {
    id("com.android.application")
}

val run = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()

android {
    namespace = "gr.polytoniko.keyboard"
    compileSdk = 35

    defaultConfig {
        applicationId = "gr.polytoniko.keyboard"
        minSdk = 24
        targetSdk = 35
        versionCode = run
        versionName = "1.0.$run"
    }

    signingConfigs {
        create("app") {
            storeFile = file("../keystore/polytoniko.jks")
            storePassword = "polytoniko"
            keyAlias = "polytoniko"
            keyPassword = "polytoniko"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("app")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        encoding = "UTF-8"
    }

    lint {
        checkReleaseBuilds = false
        abortOnError = false
    }
}
