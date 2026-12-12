// The source pack: native Browse sources and site lists, released on its own as a .kzs file
// (tools/build-source-pack.sh). Everything it uses comes from the app at run time, so every
// dependency is compileOnly and nothing is bundled.
plugins {
    id("com.android.library")
}

android {
    namespace = "com.kazetsumi.sources"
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

    testOptions {
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    compileOnly(project(":source-api"))
    compileOnly("com.squareup.okhttp3:okhttp:4.12.0")
    compileOnly("com.google.code.gson:gson:2.11.0")
    testImplementation(project(":source-api"))
    testImplementation("com.google.code.gson:gson:2.11.0")
    testImplementation("com.squareup.okhttp3:okhttp:4.12.0")
    testImplementation("junit:junit:4.13.2")
}

// LiveSitesTest reaches the real sites; it runs only with -Pkazetsumi.live=true (weekly workflow).
tasks.withType<Test>().configureEach {
    systemProperty("kazetsumi.live", providers.gradleProperty("kazetsumi.live").getOrElse("false"))
}
