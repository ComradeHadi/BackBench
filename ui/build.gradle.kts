plugins {
    id("backbench.compose-library")
    id("org.jetbrains.kotlin.plugin.serialization")
}

kotlin {
    android {
        androidResources.enable = true
    }

    val iosTargets =
        listOfNotNull(
            iosArm64(),
            iosSimulatorArm64(),
            if (IntelSimulator.isEnabled(project)) iosX64() else null,
        )
    iosTargets.forEach { target ->
        target.binaries.framework {
            baseName = "BackbenchUi"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            api(projects.client)
            api(libs.compose.runtime)
            api(libs.compose.foundation)
            api(libs.compose.ui)
            api(libs.compose.material3)
            api(libs.compose.components.resources)
            implementation(libs.compose.material.icons.extended)
            implementation(libs.androidx.lifecycle.viewmodel.compose)
            implementation(libs.androidx.lifecycle.runtime.compose)
            implementation(libs.qrose)
            implementation(libs.kotlinx.datetime)
        }
        webMain.dependencies {
            implementation(libs.kotlinx.browser)
        }
        androidMain.dependencies {
            implementation(libs.androidx.activity.compose)
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.androidx.camera.view)
            implementation(libs.mlkit.barcode.scanning)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
        }
        jvmTest.dependencies {
            implementation(libs.compose.ui.test)
            implementation(libs.multiplatform.settings.test)
            implementation(libs.kotlinx.coroutines.swing)
            implementation(compose.desktop.currentOs)
        }
    }
}

compose.resources {
    publicResClass = true
    packageOfResClass = "dev.backbench.ui.resources"
    generateResClass = always
}
