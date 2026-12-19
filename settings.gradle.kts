pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement { repositories { google(); mavenCentral(); maven { url = uri("https://jitpack.io") } } }
rootProject.name = "MoraesMods"
rootDir.listFiles()?.filter { it.isDirectory && (File(it, "build.gradle.kts").exists() || File(it, "build.gradle").exists()) }?.forEach {
    include(":${it.name}")
}
