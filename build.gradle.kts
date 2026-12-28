import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    kotlin("jvm") version libs.versions.kotlin.get()
    id("org.jlleitschuh.gradle.ktlint") version "15.0.1"
    application
}

repositories {
    mavenCentral()
    maven("https://github-package-registry-mirror.gc.nav.no/cached/maven-release")
}

application {
    applicationName = "dp-mellomlagring"
    mainClass.set("no.nav.dagpenger.mellomlagring.AppKt")
}

kotlin {
    jvmToolchain(25)
}

tasks.withType<KotlinCompile>().configureEach {
    dependsOn("ktlintFormat")
}

tasks.withType<Test> {
    useJUnitPlatform()
    testLogging {
        showExceptions = true
        showStackTraces = true
        exceptionFormat = TestExceptionFormat.FULL
        events = setOf(TestLogEvent.PASSED, TestLogEvent.SKIPPED, TestLogEvent.FAILED)
    }
    maxParallelForks =
        Runtime.getRuntime().availableProcessors().also {
            println("Using $it to build ${project.name}")
        }
}

dependencies {
    val ktorVersion = libs.versions.ktor.get()
    val junitVersion = libs.versions.junit.get()
    val zerocodeVersion = "1.4.6"
    val dpBibliotekerVersion = "2026.11.12-12.16.6c115ef19241"

    implementation(kotlin("stdlib"))
    implementation(platform(kotlin("bom")))

    implementation(platform("com.google.cloud:libraries-bom:26.97.0"))
    implementation("com.google.cloud:google-cloud-storage")

    implementation(project(":openapi"))

    implementation(libs.bundles.jackson)
    implementation(libs.konfig)
    implementation(libs.kotlin.logging)
    implementation(libs.bundles.ktor.client)
    implementation(libs.bundles.ktor.server)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.metrics.micrometer)

    implementation(project(":image-utils"))
    implementation("no.nav.dagpenger:ktor-client-metrics:$dpBibliotekerVersion")

    implementation("io.micrometer:micrometer-registry-prometheus:1.18.1")
    implementation("io.ktor:ktor-server-swagger:$ktorVersion")

    implementation("com.google.crypto.tink:tink:1.24.0")
    implementation("com.google.crypto.tink:tink-gcpkms:1.12.0")
    implementation("de.slub-dresden:urnlib:4.0.0")

    runtimeOnly(libs.logback.core)
    runtimeOnly(libs.logback.classic)
    runtimeOnly("net.logstash.logback:logstash-logback-encoder:9.0") {
        exclude("com.fasterxml.jackson.core")
    }

    testImplementation(libs.mock.oauth2.server)
    testImplementation(libs.testcontainer)

    testImplementation("org.junit.jupiter:junit-jupiter-api:$junitVersion")
    testImplementation("org.junit.jupiter:junit-jupiter-params:$junitVersion")
    testRuntimeOnly("org.junit.jupiter:junit-jupiter-engine:$junitVersion")

    testImplementation(libs.kotest.assertions.core)

    testImplementation("io.ktor:ktor-server-test-host:$ktorVersion")
    testImplementation("io.ktor:ktor-client-mock:$ktorVersion")

    testImplementation(libs.mockk)

    testImplementation("org.jsmart:zerocode-tdd:$zerocodeVersion")
    testImplementation("org.jsmart:zerocode-tdd-jupiter:$zerocodeVersion")

    testImplementation("org.skyscreamer:jsonassert:1.5.3")

    testImplementation("io.kubernetes:client-java:28.0.0")
    testImplementation("no.nav.dagpenger:oauth2-klient:2025.12.19-08.15.2e150cd55270")
}
