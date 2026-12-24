plugins {
    alias(libs.plugins.kotlin.jvm)
    jacoco
    `java-test-fixtures`
}

kotlin {
    jvmToolchain(21)
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

dependencies {
    // Part of the interfaces: TrackerStore and Clock emit flows.
    api(libs.kotlinx.coroutines.core)

    // The fakes and helpers in src/testFixtures are shared with the tests of the other modules.
    testImplementation(platform(libs.junit5.bom))
    testImplementation(libs.junit5.jupiter)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testRuntimeOnly(libs.junit5.launcher)
}

tasks.test {
    useJUnitPlatform()
}

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    reports {
        xml.required = true
    }
}
