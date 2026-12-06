import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("backbench.quality")
}

kotlin {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

dependencies {
    api(projects.core)
    implementation(libs.ktor.server.core)
    implementation(libs.ktor.server.cio)
    implementation(libs.ktor.server.websockets)
    implementation(libs.ktor.server.compression)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.cio)
    implementation(libs.koog.agents)
    implementation(libs.pdfbox)
    implementation(libs.logback.classic)

    testImplementation(kotlin("test"))
    testImplementation(projects.client)
    testImplementation(libs.multiplatform.settings.test)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.ktor.server.test.host)
    testImplementation(libs.ktor.client.websockets)
}

tasks.test {
    useJUnitPlatform()
}

// The PDF report embeds Inter; reuse the font files of the shared UI instead of duplicating them.
tasks.processResources {
    from(rootProject.file("ui/src/commonMain/composeResources/font")) {
        include("inter_regular.ttf", "inter_semibold.ttf", "fraunces_medium.ttf")
        into("fonts")
    }
}
