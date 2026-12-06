import io.gitlab.arturbosch.detekt.Detekt

/*
 * Shared static-analysis setup: ktlint enforces the official Kotlin coding conventions,
 * detekt looks for code smells. Both run in CI and must report zero issues.
 */
plugins {
    id("org.jlleitschuh.gradle.ktlint")
    id("io.gitlab.arturbosch.detekt")
}

val catalog = extensions.getByType<VersionCatalogsExtension>().named("libs")

ktlint {
    version.set(catalog.findVersion("ktlint").get().requiredVersion)
    filter {
        exclude { it.file.path.contains("/build/") }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    source.setFrom(fileTree("src") { include("*/kotlin/**/*.kt") })
}

tasks.withType<Detekt>().configureEach {
    jvmTarget = "17"
    reports {
        html.required.set(true)
        xml.required.set(false)
        sarif.required.set(false)
        md.required.set(false)
        txt.required.set(false)
    }
}

// detekt 1.23 embeds Kotlin 2.0; keep its private classpath on that version.
configurations.matching { it.name == "detekt" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            useVersion("2.0.21")
        }
    }
}
