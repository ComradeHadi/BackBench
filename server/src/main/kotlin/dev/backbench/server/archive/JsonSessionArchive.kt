package dev.backbench.server.archive

import dev.backbench.core.host.SessionArchive
import dev.backbench.core.host.SessionRecord
import dev.backbench.core.protocol.Protocol
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.SerializationException
import org.slf4j.LoggerFactory
import java.io.File
import java.io.IOException

/** Stores each session as a JSON file in [directory] (by default `~/.backbench/sessions`). */
class JsonSessionArchive(private val directory: File) : SessionArchive {
    private val mutableSessions = MutableStateFlow(loadAll())

    override val sessions: StateFlow<List<SessionRecord>> = mutableSessions.asStateFlow()

    override fun save(record: SessionRecord) {
        directory.mkdirs()
        val target = fileOf(record.id)
        val temp = File(directory, "${record.id}.json.tmp")
        temp.writeText(Protocol.json.encodeToString(SessionRecord.serializer(), record))
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        mutableSessions.update { current -> sortNewestFirst(current.filterNot { it.id == record.id } + record) }
    }

    override fun delete(id: String) {
        fileOf(id).delete()
        mutableSessions.update { current -> current.filterNot { it.id == id } }
    }

    private fun loadAll(): List<SessionRecord> = sortNewestFirst(
        directory.listFiles { file -> file.extension == "json" }.orEmpty().mapNotNull(::readRecord),
    )

    private fun readRecord(file: File): SessionRecord? = try {
        Protocol.json.decodeFromString(SessionRecord.serializer(), file.readText())
    } catch (error: SerializationException) {
        log.warn("Skipping unreadable session file {}: {}", file.name, error.message)
        null
    } catch (error: IOException) {
        log.warn("Skipping unreadable session file {}: {}", file.name, error.message)
        null
    }

    private fun fileOf(id: String) = File(directory, "${id.filter { it.isLetterOrDigit() || it == '-' }}.json")

    private fun sortNewestFirst(records: List<SessionRecord>) = records.sortedByDescending {
        it.state.session.startedAtMillis
    }

    private companion object {
        val log = LoggerFactory.getLogger(JsonSessionArchive::class.java)
    }
}
