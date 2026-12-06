package dev.backbench.ui.util

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import dev.backbench.core.util.EpochClock
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

/** The current time, updated every [intervalMillis]; drives countdowns and "x min ago" labels. */
@Composable
fun rememberNow(intervalMillis: Long = 1_000L, clock: EpochClock = EpochClock.System): State<Long> =
    produceState(clock.nowMillis()) {
        while (true) {
            delay(intervalMillis)
            value = clock.nowMillis()
        }
    }

/** Formatting of epoch milliseconds in the device's time zone. */
object TimeText {
    private val MONTHS = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
    private const val MILLIS_PER_MINUTE = 60_000L
    private const val SECONDS_PER_MINUTE = 60
    private const val MILLIS_PER_SECOND = 1_000L

    private fun local(millis: Long): LocalDateTime =
        Instant.fromEpochMilliseconds(millis).toLocalDateTime(TimeZone.currentSystemDefault())

    /** `10:28` */
    fun clock(millis: Long): String = local(millis).let { "${it.hour.pad()}:${it.minute.pad()}" }

    /** `Oct 24, 2026` */
    fun date(millis: Long): String = local(millis).let { "${MONTHS[it.month.ordinal]} ${it.day}, ${it.year}" }

    /** `Oct 24 · 10:00` */
    fun dateTime(millis: Long): String =
        local(millis).let { "${MONTHS[it.month.ordinal]} ${it.day} · ${clock(millis)}" }

    /** The hour of day, for greetings. */
    fun hour(millis: Long): Int = local(millis).hour

    /** Whole minutes between two instants, never negative. */
    fun minutesBetween(from: Long, to: Long): Int = ((to - from).coerceAtLeast(0) / MILLIS_PER_MINUTE).toInt()

    /** `2:48` for a countdown of [millis]. */
    fun countdown(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0) / MILLIS_PER_SECOND).toInt()
        return "${totalSeconds / SECONDS_PER_MINUTE}:${(totalSeconds % SECONDS_PER_MINUTE).pad()}"
    }

    /** `01:42:15` for an elapsed duration. */
    fun elapsed(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0) / MILLIS_PER_SECOND).toInt()
        val hours = totalSeconds / (SECONDS_PER_MINUTE * SECONDS_PER_MINUTE)
        val minutes = totalSeconds / SECONDS_PER_MINUTE % SECONDS_PER_MINUTE
        return "${hours.pad()}:${minutes.pad()}:${(totalSeconds % SECONDS_PER_MINUTE).pad()}"
    }

    private fun Int.pad(): String = toString().padStart(2, '0')
}
