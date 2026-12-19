plugins { id("com.android.application") version "8.7.2" apply false }
plugins { id("com.android.application") version "8.7.2" apply false }

allprojects {
    extra["compileSdkVersion"] = 35
    extra["targetSdkVersion"] = 33
    extra["minSdkVersion"] = 29
    extra["buildToolsVersion"] = "35.0.0"
}
