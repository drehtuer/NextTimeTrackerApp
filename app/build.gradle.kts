import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    jacoco
}

android {
    namespace = "de.drehtuer.nexttimetracker"
    // Compose needs at least 37.1 to compile against.
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }
    buildToolsVersion = "37.0.0"

    defaultConfig {
        applicationId = "de.drehtuer.nexttimetracker"
        minSdk = 37
        targetSdk = 37
        versionCode = 2
        versionName = "0.2.0"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
        // The settings show the version.
        buildConfig = true
    }

    // The signing keys all apps share: "Android signing keys" in https://github.com/drehtuer/ansible-github. They are
    // read from the environment, so that they never enter the repository. Without them, the release build is unsigned
    // and the debug build has the key of the machine. See "Release build" in README.adoc.
    signingConfigs {
        for (key in listOf("debug", "release")) {
            val prefix = "ANDROID_${key.uppercase()}"
            val keystore = providers.environmentVariable("${prefix}_KEYSTORE_FILE").orNull
            if (keystore.isNullOrEmpty()) continue
            maybeCreate(key).apply {
                val password = providers.environmentVariable("${prefix}_KEYSTORE_PASSWORD").get()
                storeFile = rootProject.file(keystore)
                storePassword = password
                keyAlias = providers.environmentVariable("${prefix}_KEY_ALIAS").get()
                // A PKCS12 keystore has one password for the store and its keys.
                keyPassword = password
            }
        }
    }

    buildTypes {
        debug {
            enableUnitTestCoverage = true
        }
        release {
            signingConfig = signingConfigs.findByName("release")
        }
    }

    testCoverage {
        jacocoVersion = libs.versions.jacoco.get()
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_21
    }
}

// Robolectric loads classes without a code source; JaCoCo skips those unless told otherwise.
tasks.withType<Test>().configureEach {
    // Robolectric reads FileDescriptor internals through SharedSecrets, which Java 21 blocks by default.
    jvmArgs("--add-opens=java.base/jdk.internal.access=ALL-UNNAMED")
    configure<JacocoTaskExtension> {
        isIncludeNoLocationClasses = true
        excludes = listOf("jdk.internal.*")
    }
}

dependencies {
    implementation(project(":domain"))
    // Only to create the store.
    implementation(project(":data"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.hilt.android)
    implementation(libs.kotlinx.coroutines.android)
    ksp(libs.hilt.compiler)
    // Hilt reads the metadata of our classes with this library, but brings a version that does not know Kotlin 2.5 yet
    // (https://github.com/google/dagger/issues/5415).
    ksp(libs.kotlin.metadata.jvm)

    testImplementation(platform(libs.compose.bom))
    testImplementation(testFixtures(project(":domain")))
    testImplementation(libs.junit4)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)
    // The versions Compose brings in call an InputManager method that no longer exists on API 37.
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.test.runner)
    testImplementation(libs.androidx.test.espresso.core)
    debugImplementation(libs.compose.ui.test.manifest)
}
