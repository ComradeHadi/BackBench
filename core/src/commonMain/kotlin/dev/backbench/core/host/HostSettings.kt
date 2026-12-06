package dev.backbench.core.host

import dev.backbench.core.protocol.Protocol
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.Serializable

/** Which AI mode the lecturer prefers. `Auto` picks Local, then Cloud, then Basic. */
@Serializable
enum class AiPreference {
    Auto,
    Local,
    Cloud,
    Basic,
}

/** Cloud model providers supported with the lecturer's own API key. */
@Serializable
enum class CloudProvider {
    OpenAi,
    Anthropic,
}

/** Colour theme of the lecturer console. */
@Serializable
enum class ThemePreference {
    System,
    Light,
    Dark,
}

/** Desktop settings, stored as JSON on the lecturer's laptop. The API key is stored separately. */
@Serializable
data class HostSettings(
    val lecturerName: String = "",
    val defaultCourse: String = "",
    val port: Int = Protocol.DEFAULT_PORT,
    val preferredInterface: String? = null,
    val aiPreference: AiPreference = AiPreference.Auto,
    val ollamaUrl: String = "http://localhost:11434",
    val ollamaModel: String = "llama3.2:3b",
    val cloudProvider: CloudProvider = CloudProvider.OpenAi,
    val cloudModel: String = "",
    val defaultQuizSeconds: Int = 30,
    val anonymousQuestions: Boolean = true,
    val lostMeter: Boolean = true,
    val aiGrouping: Boolean = true,
    val theme: ThemePreference = ThemePreference.System,
)

/** Reads and writes [HostSettings] and the cloud API key. */
interface HostSettingsStore {
    /** The current settings. */
    val settings: StateFlow<HostSettings>

    /** Applies [transform] and persists the result. */
    fun update(transform: (HostSettings) -> HostSettings)

    /** Whether a cloud API key is stored. The key itself is never exposed to the UI. */
    val hasCloudKey: StateFlow<Boolean>

    /** Stores [key], or deletes the stored key when `null`. */
    fun saveCloudKey(key: String?)
}
