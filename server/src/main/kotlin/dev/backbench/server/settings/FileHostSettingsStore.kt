package dev.backbench.server.settings

import dev.backbench.core.host.HostSettings
import dev.backbench.core.host.HostSettingsStore
import dev.backbench.core.protocol.Protocol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.SerializationException
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.attribute.PosixFilePermissions

/**
 * Settings in `settings.json` and the cloud API key in a separate `credentials` file that only the
 * current user can read (POSIX mode 600). The key is never logged and never shown in the UI.
 * The environment variable `BACKBENCH_AI_KEY` takes precedence when set.
 */
class FileHostSettingsStore(
    private val directory: File,
    private val environment: Map<String, String> = System.getenv(),
) : HostSettingsStore {
    private val settingsFile = File(directory, "settings.json")
    private val keyFile = File(directory, "credentials")
    private val mutableSettings = MutableStateFlow(load())
    private val mutableHasKey = MutableStateFlow(cloudKey() != null)

    override val settings: StateFlow<HostSettings> = mutableSettings.asStateFlow()
    override val hasCloudKey: StateFlow<Boolean> = mutableHasKey.asStateFlow()

    override fun update(transform: (HostSettings) -> HostSettings) {
        mutableSettings.update { current ->
            transform(current).also {
                directory.mkdirs()
                settingsFile.writeText(Protocol.json.encodeToString(HostSettings.serializer(), it))
            }
        }
    }

    override fun saveCloudKey(key: String?) {
        directory.mkdirs()
        if (key.isNullOrBlank()) {
            keyFile.delete()
        } else {
            keyFile.writeText(key.trim())
            restrictToOwner(keyFile)
        }
        mutableHasKey.value = cloudKey() != null
    }

    /** The stored API key, for the AI router only. */
    fun cloudKey(): String? = environment[ENV_KEY]?.takeIf { it.isNotBlank() }
        ?: keyFile
            .takeIf { it.isFile }
            ?.readText()
            ?.trim()
            ?.takeIf { it.isNotEmpty() }

    private fun load(): HostSettings = try {
        if (settingsFile.isFile) {
            Protocol.json.decodeFromString(
                HostSettings.serializer(),
                settingsFile.readText(),
            )
        } else {
            HostSettings()
        }
    } catch (error: SerializationException) {
        log.warn("Ignoring unreadable settings: {}", error.message)
        HostSettings()
    } catch (error: IOException) {
        log.warn("Ignoring unreadable settings: {}", error.message)
        HostSettings()
    }

    private fun restrictToOwner(file: File) {
        val path = file.toPath()
        if (Files.getFileStore(path).supportsFileAttributeView("posix")) {
            Files.setPosixFilePermissions(path, PosixFilePermissions.fromString("rw-------"))
        } else {
            file.setReadable(false, false)
            file.setReadable(true, true)
            file.setWritable(false, false)
            file.setWritable(true, true)
        }
    }

    private companion object {
        const val ENV_KEY = "BACKBENCH_AI_KEY"
        val log = LoggerFactory.getLogger(FileHostSettingsStore::class.java)
    }
}
