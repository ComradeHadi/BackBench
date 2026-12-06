package dev.backbench.ui.lecturer.state

import dev.backbench.core.ai.QuestionClusterer
import dev.backbench.core.host.HostSettingsStore
import dev.backbench.core.host.LecturerRoom
import dev.backbench.core.host.SessionArchive
import dev.backbench.core.host.SessionRecord
import dev.backbench.core.state.RoomState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Re-groups questions a few seconds after new ones arrive (not on every message), so the AI is
 * called rarely and the wall does not reshuffle while the lecturer reads it.
 */
@OptIn(FlowPreview::class)
fun CoroutineScope.launchReclustering(
    room: LecturerRoom,
    clusterer: QuestionClusterer,
    settings: HostSettingsStore,
    quietPeriod: Duration = 5.seconds,
) = launch {
    room.room
        .filterNotNull()
        .map { state -> state.session.roomCode to state.visibleQuestions.filterNot { it.isAnswered }.map { it.id } }
        .distinctUntilChanged()
        .debounce(quietPeriod)
        .collectLatest {
            val state = room.room.value ?: return@collectLatest
            if (settings.settings.value.aiGrouping &&
                state.isLive
            ) {
                room.updateClusters(clusterer.cluster(state.questions))
            }
        }
}

/** Stores the running session in the archive every few seconds, so nothing is lost if the laptop dies. */
@OptIn(FlowPreview::class)
fun CoroutineScope.launchAutosave(room: LecturerRoom, archive: SessionArchive, interval: Duration = 5.seconds) =
    launch {
        room.room.filterNotNull().sample(interval).collectLatest { state -> archive.save(recordOf(state, archive)) }
    }

/** The archive record of [state], keeping recap fields that were already stored. */
fun recordOf(state: RoomState, archive: SessionArchive): SessionRecord {
    val id = sessionId(state)
    val existing = archive.sessions.value.firstOrNull { it.id == id }
    return (existing ?: SessionRecord(id = id, state = state)).copy(
        state = state,
        endedAtMillis = existing?.endedAtMillis ?: if (state.isLive) null else state.lostSamples.lastOrNull()?.atMillis,
    )
}

/** Stable archive ID of a session. */
fun sessionId(state: RoomState): String = "${state.session.roomCode}-${state.session.startedAtMillis}"
