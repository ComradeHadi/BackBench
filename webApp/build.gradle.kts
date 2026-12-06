import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("backbench.quality")
}

kotlin {
    js {
        browser {
            commonWebpackConfig { outputFileName = "backbench.js" }
        }
        binaries.executable()
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser {
            commonWebpackConfig { outputFileName = "backbench.js" }
        }
        binaries.executable()
    }
    sourceSets {
        webMain.dependencies {
            implementation(projects.ui)
            implementation(libs.multiplatform.settings)
            implementation(libs.kotlinx.browser)
        }
    }
}

/*
 * The production web client (Wasm, with the JS build as a fallback for browsers without WasmGC)
 * is exposed as an artifact so the desktop app can bundle it and serve it to phones.
 */
val webDistribution: Configuration = configurations.create("webDistribution") {
    isCanBeConsumed = true
    isCanBeResolved = false
}

val compatibilityDistribution = tasks.named("composeCompatibilityBrowserDistribution")

artifacts {
    add(webDistribution.name, layout.buildDirectory.dir("dist/composeWebCompatibility/productionExecutable")) {
        builtBy(compatibilityDistribution)
    }
}
