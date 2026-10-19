plugins { id("com.android.application") }

android {
    namespace = "com.moraes.mods"
    compileSdk = 34
    defaultConfig {
        applicationId = "com.moraes.mods"
        minSdk = 26
        targetSdk = 33
        versionCode = 1
        versionName = "1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
