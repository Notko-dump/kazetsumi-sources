// Same AGP and Kotlin versions as the Kazetsumi app, which includes these modules too.
plugins {
    id("com.android.library") version "9.3.0" apply false
}

buildscript {
    repositories {
        google()
        mavenCentral()
    }
    dependencies {
        // AGP 9 ships built-in Kotlin; the plugin jar on the classpath lets the Kotlin stdlib resolve.
        classpath(kotlin("gradle-plugin", "2.4.10"))
    }
}
