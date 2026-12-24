import com.android.build.api.dsl.ApplicationExtension
import com.android.build.api.dsl.LibraryExtension
import com.android.build.api.dsl.Lint
import io.gitlab.arturbosch.detekt.extensions.DetektExtension

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.hilt) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt) apply false
}

// Runs all unit tests and writes the line and branch coverage of every module as JaCoCo XML and HTML.
tasks.register("coverageReports") {
    group = "verification"
    description = "Runs the unit tests of all modules and writes their coverage reports."
    dependsOn(
        ":domain:jacocoTestReport",
        ":data:createDebugUnitTestCoverageReport",
        ":app:createDebugUnitTestCoverageReport",
    )
}

// Static analysis for every module: ktlint for formatting, detekt for everything else in the Kotlin code, and Android
// lint for what only knows the platform. There are no baselines: every finding fails the build.
subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
    apply(plugin = "io.gitlab.arturbosch.detekt")

    dependencies {
        add("detektPlugins", rootProject.libs.detekt.formatting)
    }

    extensions.configure<DetektExtension> {
        buildUponDefaultConfig = true
        parallel = true
        config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    }

    plugins.withId("com.android.library") {
        extensions.configure<LibraryExtension> {
            lint { configureAndroidLint(this) }
        }
    }

    plugins.withId("com.android.application") {
        extensions.configure<ApplicationExtension> {
            lint {
                configureAndroidLint(this)
                // The app is linted together with the modules it depends on, so a finding that only shows
                // once their manifests and resources are merged is still caught.
                checkDependencies = true
            }
        }
    }
}

// Warnings fail the build like errors. The three disabled checks only ask whether a newer version of a dependency, of
// the Android Gradle plugin or of Gradle exists: they would turn a green build red on a commit that changed nothing.
fun configureAndroidLint(lint: Lint) {
    lint.abortOnError = true
    lint.warningsAsErrors = true
    lint.disable += setOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
    // A library's own lint checks that this lint version cannot load (today androidx.lifecycle's). Reported, but not
    // as an error: the fix is a newer library.
    lint.informational += "ObsoleteLintCustomCheck"
}
