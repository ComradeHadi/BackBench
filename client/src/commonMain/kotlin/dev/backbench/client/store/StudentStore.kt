package dev.backbench.client.store

import com.russhwolf.settings.Settings
import dev.backbench.core.model.QuestionId
import dev.backbench.core.model.QuizQuestionId
import dev.backbench.core.protocol.Protocol
import dev.backbench.core.util.RandomIds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer

/**
 * Everything a student device remembers, persisted in a key-value [Settings] store
 * (SharedPreferences, NSUserDefaults, `localStorage` or Java preferences depending on the platform).
 *
 * Nothing in here is ever sent to the lecturer.
 */
class StudentStore(private val settings: Settings) {
    private val recapsFlow = MutableStateFlow(read(KEY_RECAPS, ListSerializer(StoredRecap.serializer())).orEmpty())
    private val notesFlow = MutableStateFlow(read(KEY_NOTES, ListSerializer(SavedNote.serializer())).orEmpty())
    private val lostFlow = MutableStateFlow(read(KEY_LOST, ListSerializer(LostMoment.serializer())).orEmpty())

    /** Stable, random, anonymous identifier of this device. Created on first use. */
    val deviceId: String =
        settings.getStringOrNull(KEY_DEVICE) ?: RandomIds.next(DEVICE_ID_LENGTH).also {
            settings.putString(KEY_DEVICE, it)
        }

    /** Private nickname, shown only on this device. */
    var nickname: String
        get() = settings.getString(KEY_NICKNAME, "")
        set(value) = settings.putString(KEY_NICKNAME, value.take(MAX_NICKNAME))

    /** The last host typed by hand, to prefill manual entry. */
    var lastHost: String
        get() = settings.getString(KEY_HOST, "")
        set(value) = settings.putString(KEY_HOST, value)

    /** Stored recaps, newest first. */
    val recaps: StateFlow<List<StoredRecap>> = recapsFlow.asStateFlow()

    /** Private notes, newest first. */
    val notes: StateFlow<List<SavedNote>> = notesFlow.asStateFlow()

    /** Moments this student signalled "I'm lost", newest first. */
    val lostMoments: StateFlow<List<LostMoment>> = lostFlow.asStateFlow()

    /** Pending outbox entries. */
    fun loadOutbox(): List<OutboxEntry> = read(KEY_OUTBOX, ListSerializer(OutboxEntry.serializer())).orEmpty()

    /** Persists the outbox. */
    fun saveOutbox(entries: List<OutboxEntry>) = write(KEY_OUTBOX, ListSerializer(OutboxEntry.serializer()), entries)

    /** What this device remembers about [roomCode]. */
    fun memory(roomCode: String): RoomMemory = read(memoryKey(roomCode), RoomMemory.serializer()) ?: RoomMemory()

    /** Remembers that this device asked [questionId]. */
    fun addOwnQuestion(roomCode: String, questionId: QuestionId): RoomMemory = updateMemory(roomCode) {
        it.copy(ownQuestionIds = it.ownQuestionIds + questionId)
    }

    /** Remembers this device's answer to a quiz question. */
    fun addQuizAnswer(roomCode: String, questionId: QuizQuestionId, optionIndex: Int): RoomMemory =
        updateMemory(roomCode) { it.copy(quizAnswers = it.quizAnswers + (questionId to optionIndex)) }

    /** Records a lost moment. */
    fun addLostMoment(moment: LostMoment) = lostFlow.update { current ->
        (
            listOf(
                moment,
            ) + current
            ).take(MAX_ITEMS).also { write(KEY_LOST, ListSerializer(LostMoment.serializer()), it) }
    }

    /** Stores or replaces the recap of its room. */
    fun saveRecap(recap: StoredRecap) = recapsFlow.update { current ->
        (
            listOf(recap) +
                current.filterNot { it.roomCode == recap.roomCode && it.startedAtMillis == recap.startedAtMillis }
            ).take(MAX_ITEMS)
            .also { write(KEY_RECAPS, ListSerializer(StoredRecap.serializer()), it) }
    }

    /** Adds a private note. */
    fun addNote(note: SavedNote) = notesFlow.update { current ->
        (
            listOf(
                note,
            ) + current
            ).take(MAX_ITEMS).also { write(KEY_NOTES, ListSerializer(SavedNote.serializer()), it) }
    }

    /** Deletes a private note. */
    fun deleteNote(id: String) = notesFlow.update { current ->
        current.filterNot { it.id == id }.also { write(KEY_NOTES, ListSerializer(SavedNote.serializer()), it) }
    }

    private fun updateMemory(roomCode: String, transform: (RoomMemory) -> RoomMemory): RoomMemory =
        transform(memory(roomCode)).also { write(memoryKey(roomCode), RoomMemory.serializer(), it) }

    private fun <T> read(key: String, serializer: KSerializer<T>): T? {
        val text = settings.getStringOrNull(key) ?: return null
        return try {
            Protocol.json.decodeFromString(serializer, text)
        } catch (error: SerializationException) {
            // Data written by an incompatible older version: start over rather than crash.
            settings.remove(key)
            lastReadError = error
            null
        }
    }

    private fun <T> write(key: String, serializer: KSerializer<T>, value: T) =
        settings.putString(key, Protocol.json.encodeToString(serializer, value))

    /** The last corrupt entry that was discarded, for diagnostics. */
    var lastReadError: SerializationException? = null
        private set

    private companion object {
        const val KEY_DEVICE = "device_id"
        const val KEY_NICKNAME = "nickname"
        const val KEY_HOST = "last_host"
        const val KEY_OUTBOX = "outbox"
        const val KEY_RECAPS = "recaps"
        const val KEY_NOTES = "notes"
        const val KEY_LOST = "lost_moments"
        const val DEVICE_ID_LENGTH = 24
        const val MAX_NICKNAME = 40
        const val MAX_ITEMS = 200

        fun memoryKey(roomCode: String) = "room_$roomCode"
    }
}
