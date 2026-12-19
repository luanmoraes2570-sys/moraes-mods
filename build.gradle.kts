plugins { id("com.android.application") version "8.7.2" apply false }

subprojects {
    afterEvaluate {
        if (project.name != "app" && project.extensions.findByName("android") != null) {
            project.extensions.configure<com.android.build.gradle.BaseExtension>("android") {
                compileSdkVersion(35)
                defaultConfig {
                    minSdk = 29
                    targetSdk = 33
                }
            }
        }
    }
}
