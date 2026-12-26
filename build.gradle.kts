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
    alias(libs.plugins.sonarqube)
}

sonar {
    properties {
        property("sonar.projectKey", "drehtuer_NextTimeTrackerApp")
        property("sonar.organization", "drehtuer")
        property("sonar.host.url", "https://sonarcloud.io")
        property("sonar.androidVariant", "debug")
        // Generated code, such as Hilt's and Room's, is not ours to fix and would distort the coverage.
        property("sonar.exclusions", "**/build/**")
        // The source code is public (GPL-3.0), so obfuscating the release APK hides nothing. Shrinking with R8 is a
        // separate decision: it changes what ships, and needs testing on the phone.
        property("sonar.issue.ignore.multicriteria", "obfuscation")
        property("sonar.issue.ignore.multicriteria.obfuscation.ruleKey", "kotlin:S7204")
        property("sonar.issue.ignore.multicriteria.obfuscation.resourceKey", "app/build.gradle.kts")
        // The reports are written by the task `coverageReports`, which has to run before `sonar`.
        property(
            "sonar.coverage.jacoco.xmlReportPaths",
            listOf(
                "domain/build/reports/jacoco/test/jacocoTestReport.xml",
                "data/build/reports/coverage/test/debug/report.xml",
                "app/build/reports/coverage/test/debug/report.xml",
            ).joinToString(",") { rootDir.resolve(it).path },
        )
    }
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
