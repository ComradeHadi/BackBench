import org.gradle.api.Project

/**
 * Opt-in support for the iOS simulator on Intel Macs (`-Pbackbench.iosX64=true`).
 *
 * Compose Multiplatform stopped publishing `iosX64` artifacts after 1.10.3, and lifecycle and qrose
 * followed. Only the Intel-simulator configurations are pinned to the last versions that still ship
 * them; every other target keeps the current versions. Production builds never enable this.
 */
object IntelSimulator {
    private const val PROPERTY = "backbench.iosX64"

    /** Last versions that publish `iosX64` (uikitX64) artifacts, by Maven group prefix. */
    private val LAST_X64_VERSIONS = linkedMapOf(
        "org.jetbrains.compose.material3" to null,
        "org.jetbrains.compose.material" to null,
        "org.jetbrains.compose" to "1.10.3",
        "org.jetbrains.androidx.lifecycle" to "2.10.0",
        "io.github.alexzhirkevich" to "1.1.2",
    )

    /** Whether the Intel simulator target was requested. */
    fun isEnabled(project: Project): Boolean = project.findProperty(PROPERTY)?.toString()?.toBoolean() == true

    /** Pins the Intel-simulator dependency configurations to versions that still publish x64 binaries. */
    fun pinCompatibleVersions(project: Project) {
        if (!isEnabled(project)) return
        project.configurations.matching { it.name.startsWith("iosX64") }.configureEach {
            resolutionStrategy.eachDependency {
                val pinned = LAST_X64_VERSIONS.entries.firstOrNull { requested.group.startsWith(it.key) }?.value
                if (pinned != null) useVersion(pinned)
            }
        }
    }
}
