plugins { id("com.android.application") }

android {
    namespace = "com.moraes.mods"
    compileSdk = 34

    signingConfigs {
        getByName("debug") {
            storeFile = file("moraes.keystore")
            storeType = "pkcs12"
            storePassword = "moraes123"
            keyAlias = "moraes"
            keyPassword = "moraes123"
        }
    }

    defaultConfig {
        applicationId = "com.moraes.mods"
        minSdk = 26
        targetSdk = 33
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
