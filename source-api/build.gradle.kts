// Types shared by the app and the source pack. The app keeps them unrenamed in release builds
// (see app/proguard-rules.pro), since the pack is compiled against these names.
plugins {
    id("com.android.library")
}

android {
    namespace = "com.kazetsumi.source.api"
    compileSdk = 37

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        }
    }
}

dependencies {
    api("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation("junit:junit:4.13.2")
}
