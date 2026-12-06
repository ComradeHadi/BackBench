import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.jvm")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("backbench.quality")
}

kotlin {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
}

java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}

/*
 * The production student web client (Wasm with a JS fallback) is built by :webApp and bundled into
 * this app's resources under /web, so `run` and every packaged build serve the latest version.
 */
val webClient: Configuration = configurations.create("webClient") {
    isCanBeConsumed = false
    isCanBeResolved = true
}

val bundleWebClient = tasks.register<Sync>("bundleWebClient") {
    from(webClient) { into("web") }
    into(layout.buildDirectory.dir("generated/webClient"))
}

sourceSets.main {
    resources.srcDir(bundleWebClient)
}

dependencies {
    implementation(projects.ui)
    implementation(projects.server)
    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutines.swing)
    implementation(libs.multiplatform.settings)
    implementation(libs.compose.material.icons.extended)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    webClient(project(path = ":webApp", configuration = "webDistribution"))

    testImplementation(kotlin("test"))
}

compose.desktop {
    application {
        mainClass = "dev.backbench.desktop.MainKt"
        jvmArgs += listOf("-Xmx1g")

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "Backbench"
            packageVersion = "1.0.0"
            description = "Offline live lecture companion"
            vendor = "Backbench"
            copyright = "MIT License"
            modules(
                "java.naming",
                "java.net.http",
                "jdk.unsupported",
                "java.desktop",
                "java.logging",
                "java.management",
            )
            macOS {
                bundleID = "dev.backbench.desktop"
                infoPlist {
                    extraKeysRawXml = """
                        <key>NSLocalNetworkUsageDescription</key>
                        <string>Backbench hosts your lecture on the local network so students can join.</string>
                    """.trimIndent()
                }
            }
            windows {
                menuGroup = "Backbench"
                upgradeUuid = "5d2b6f8e-6a2a-4f71-9a43-1c0f3b8e2a11"
            }
        }
    }
}
