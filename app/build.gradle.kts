plugins { id("com.android.application") }

// NDK: usa a variavel MORAES_NDK se existir, senao o caminho padrao do CI/sandbox.
// Para compilar em casa: sdkmanager "ndk;27.2.12479018"  (ou export MORAES_NDK=/caminho/do/ndk)
val ndkLocal: String? = System.getenv("MORAES_NDK")

android {
    namespace = "com.moraes.mods"
    compileSdk = 35
    androidResources {
        noCompress += "apk"
    }
    if (ndkLocal != null) ndkPath = ndkLocal else ndkVersion = "27.2.12479018"

    signingConfigs {
        getByName("debug") {
            storeFile = file("moraes.keystore")
            storeType = "pkcs12"
            storePassword = System.getenv("KEYSTORE_PASSWORD") ?: "moraes123"
            keyAlias = System.getenv("KEY_ALIAS") ?: "moraes"
            keyPassword = System.getenv("KEY_PASSWORD") ?: "moraes123"
        }
    }

    defaultConfig {
        applicationId = "com.moraes.mods"
        minSdk = 29
        targetSdk = 33
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "25").toInt()
        versionName = "2.7"

        ndk {
            abiFilters += listOf("arm64-v8a")
        }

        externalNativeBuild {
            cmake {
                cppFlags += listOf("-std=c++17")
                arguments += listOf("-DANDROID_STL=c++_static")
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    packaging {
        jniLibs {
            useLegacyPackaging = false
        }
    }

    buildFeatures {
        buildConfig = true
    }
}

dependencies {
    implementation(project(":Bcore"))

    // API do Xposed - so pra compilar. Em runtime
    compileOnly(files("libs/api-82.jar"))
}
