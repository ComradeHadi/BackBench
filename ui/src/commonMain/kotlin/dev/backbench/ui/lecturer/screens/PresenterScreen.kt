package dev.backbench.ui.lecturer.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Laptop
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import dev.backbench.core.model.ClientPlatform
import dev.backbench.core.model.PulseAnswer
import dev.backbench.core.model.QuizPhase
import dev.backbench.core.model.QuizRun
import dev.backbench.core.protocol.JoinLink
import dev.backbench.core.rules.QuizScoring
import dev.backbench.core.rules.RoomCode
import dev.backbench.core.state.RoomState
import dev.backbench.ui.components.BackbenchCard
import dev.backbench.ui.components.CountdownRing
import dev.backbench.ui.components.Eyebrow
import dev.backbench.ui.components.PillTone
import dev.backbench.ui.components.QrCode
import dev.backbench.ui.components.StatusPill
import dev.backbench.ui.lecturer.state.PresenterMode
import dev.backbench.ui.lecturer.state.PresenterState
import dev.backbench.ui.resources.Res
import dev.backbench.ui.resources.accuracy_value
import dev.backbench.ui.resources.active_open
import dev.backbench.ui.resources.all_submitted
import dev.backbench.ui.resources.answers_in
import dev.backbench.ui.resources.cohort_response
import dev.backbench.ui.resources.concept_check
import dev.backbench.ui.resources.connect_to_network
import dev.backbench.ui.resources.copy_url
import dev.backbench.ui.resources.correct_answer
import dev.backbench.ui.resources.countdown_description
import dev.backbench.ui.resources.enter_room_code
import dev.backbench.ui.resources.instant_scan
import dev.backbench.ui.resources.join_subtitle
import dev.backbench.ui.resources.join_the_class
import dev.backbench.ui.resources.key_takeaway
import dev.backbench.ui.resources.no_pinned
import dev.backbench.ui.resources.pinned_questions
import dev.backbench.ui.resources.platform_android
import dev.backbench.ui.resources.platform_desktop
import dev.backbench.ui.resources.platform_ios
import dev.backbench.ui.resources.platform_web
import dev.backbench.ui.resources.presenter_pulse
import dev.backbench.ui.resources.qr_description
import dev.backbench.ui.resources.question_of
import dev.backbench.ui.resources.realtime_sync
import dev.backbench.ui.resources.responses_locked
import dev.backbench.ui.resources.seconds_short
import dev.backbench.ui.resources.students_joined
import dev.backbench.ui.resources.students_option
import dev.backbench.ui.resources.type_address
import dev.backbench.ui.resources.votes_count
import dev.backbench.ui.student.OPTION_LETTERS
import dev.backbench.ui.student.pulseLabel
import dev.backbench.ui.theme.Backbench
import dev.backbench.ui.theme.tabular
import org.jetbrains.compose.resources.stringResource

/**
 * What the projector shows: the join screen with a giant QR code, pinned questions, the live quiz
 * and its results, or the pulse check. Designed to be readable from the back row.
 */
@Composable
fun PresenterScreen(
    room: RoomState,
    presenter: PresenterState,
    host: String?,
    port: Int?,
    networkName: String?,
    nowMillis: Long,
    onCopy: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier.fillMaxSize().background(Backbench.colors.canvas).padding(48.dp)) {
        AnimatedContent(presenter.mode, transitionSpec = {
            fadeIn(tween(500)) togetherWith fadeOut(tween(300))
        }, label = "presenter") { mode ->
            when (mode) {
                PresenterMode.Join -> JoinPresenter(room, host, port, networkName, onCopy)

                PresenterMode.Questions -> QuestionsPresenter(room)

                PresenterMode.Quiz -> room.quiz?.let { QuizPresenter(room, it, presenter.showExplanation, nowMillis) }
                    ?: QuestionsPresenter(room)

                PresenterMode.Pulse -> PulsePresenter(room)
            }
        }
    }
}

@Composable
private fun JoinPresenter(room: RoomState, host: String?, port: Int?, networkName: String?, onCopy: (String) -> Unit) {
    val url = if (host != null && port != null) JoinLink.build(host, port, room.session.roomCode) else null
    val shortUrl = if (host != null && port != null) "http://$host:$port" else "—"
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > 900.dp
        val qr: @Composable () -> Unit = {
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = Color.White,
                shadowElevation = 8.dp,
                modifier = Modifier.widthIn(max = 460.dp),
            ) {
                Column(Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (url != null) {
                        QrCode(
                            url,
                            stringResource(Res.string.qr_description, url),
                            Modifier.fillMaxWidth(),
                            color = Color(0xFF0F4D3F),
                        )
                    }
                    Spacer(Modifier.size(16.dp))
                    StatusPill(
                        stringResource(Res.string.instant_scan),
                        tone = PillTone.Brand,
                        icon = Icons.Rounded.QrCodeScanner,
                    )
                    if (networkName != null) {
                        Spacer(Modifier.size(12.dp))
                        Text(
                            stringResource(Res.string.connect_to_network, networkName),
                            style = MaterialTheme.typography.titleMedium,
                            color = Color(0xFF1C1F26),
                        )
                    }
                }
            }
        }
        val details: @Composable () -> Unit = {
            Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Sensors, contentDescription = null, tint = Backbench.colors.brand)
                    Spacer(Modifier.size(8.dp))
                    Eyebrow(stringResource(Res.string.realtime_sync), color = Backbench.colors.brand)
                }
                Text(
                    stringResource(Res.string.join_the_class),
                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 72.sp, lineHeight = 80.sp),
                    color = Backbench.colors.ink,
                )
                Text(
                    stringResource(Res.string.join_subtitle),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                    ),
                    color = Backbench.colors.inkMuted,
                )
                BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                    Eyebrow("1  " + stringResource(Res.string.type_address))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Long LAN addresses shrink to fit instead of being cut off.
                        Text(
                            shortUrl,
                            style = MONO,
                            color = Backbench.colors.brand,
                            maxLines = 1,
                            softWrap = false,
                            autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 34.sp),
                            modifier = Modifier.weight(1f),
                        )
                        if (url != null) {
                            OutlinedButton(onClick = { onCopy(url) }, shape = MaterialTheme.shapes.medium) {
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(Res.string.copy_url))
                            }
                        }
                    }
                }
                BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(24.dp)) {
                    Eyebrow("2  " + stringResource(Res.string.enter_room_code))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            RoomCode.format(room.session.roomCode),
                            style = MONO.copy(fontSize = 64.sp, letterSpacing = 14.sp),
                            color = Backbench.colors.brandStrong,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.weight(1f),
                        )
                        StatusPill(stringResource(Res.string.active_open), tone = PillTone.Positive)
                    }
                }
                JoinedRow(room)
            }
        }
        if (wide) {
            Row(
                Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(64.dp),
            ) {
                Box(Modifier.weight(0.42f)) { qr() }
                Box(Modifier.weight(0.58f)) { details() }
            }
        } else {
            Column(
                Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(24.dp),
            ) {
                qr()
                details()
            }
        }
    }
}

@Composable
private fun JoinedRow(room: RoomState) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            shape = CircleShape,
            color = Backbench.colors.surface,
            border = BorderStroke(1.dp, Backbench.colors.border),
        ) {
            Row(
                Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(12.dp).background(Backbench.colors.positive, CircleShape))
                Spacer(Modifier.size(10.dp))
                Text(
                    stringResource(Res.string.students_joined, room.connectedCount),
                    style = MaterialTheme.typography.titleLarge.tabular(),
                    color = Backbench.colors.ink,
                )
            }
        }
        val counts = room.platformCounts
        PlatformCount(
            Icons.Rounded.Android,
            stringResource(
                Res.string.platform_android,
                counts[ClientPlatform.Android] ?: 0,
            ),
        )
        PlatformCount(
            Icons.Rounded.PhoneIphone,
            stringResource(Res.string.platform_ios, counts[ClientPlatform.Ios] ?: 0),
        )
        PlatformCount(Icons.Rounded.Language, stringResource(Res.string.platform_web, counts[ClientPlatform.Web] ?: 0))
        if ((counts[ClientPlatform.Desktop] ?: 0) >
            0
        ) {
            PlatformCount(
                Icons.Rounded.Laptop,
                stringResource(
                    Res.string.platform_desktop,
                    counts[ClientPlatform.Desktop] ?: 0,
                ),
            )
        }
    }
}

@Composable
private fun PlatformCount(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = Backbench.colors.inkMuted, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(6.dp))
        Text(text, style = MaterialTheme.typography.titleSmall.tabular(), color = Backbench.colors.inkMuted)
    }
}

@Composable
private fun QuestionsPresenter(room: RoomState) {
    val pinned = room.visibleQuestions.filter { it.pinned }
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        Eyebrow(room.session.course + " · " + room.topic)
        Text(
            stringResource(Res.string.pinned_questions),
            style = MaterialTheme.typography.displayMedium,
            color = Backbench.colors.ink,
        )
        if (pinned.isEmpty()) {
            Text(
                stringResource(Res.string.no_pinned),
                style = MaterialTheme.typography.headlineSmall,
                color = Backbench.colors.inkMuted,
            )
        }
        pinned.forEach { question ->
            BackbenchCard(Modifier.fillMaxWidth(), contentPadding = PaddingValues(28.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        question.text,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Backbench.colors.ink,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.size(24.dp))
                    StatusPill(
                        stringResource(Res.string.votes_count, question.votes + room.mergedInto(question.id).size),
                        tone = PillTone.Brand,
                    )
                }
            }
        }
    }
}

@Composable
private fun QuizPresenter(room: RoomState, run: QuizRun, showExplanation: Boolean, nowMillis: Long) {
    val counts = run.reveal?.counts ?: QuizScoring.counts(run)
    val total = counts.sum()
    val showCounts = run.phase != QuizPhase.Answering
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusPill(
                (
                    stringResource(Res.string.concept_check) + " · " +
                        stringResource(Res.string.question_of, run.index + 1, run.total)
                    ).uppercase(),
                tone = PillTone.Brand,
                dot = true,
            )
            Spacer(Modifier.size(12.dp))
            Eyebrow(room.session.course)
            Spacer(Modifier.weight(1f))
            if (run.phase == QuizPhase.Answering) {
                val remaining = ((run.endsAtMillis - nowMillis) / MILLIS_PER_SECOND).toInt().coerceAtLeast(0)
                CountdownRing(
                    remaining,
                    run.durationSeconds,
                    stringResource(Res.string.seconds_short),
                    stringResource(Res.string.countdown_description, remaining),
                    size = 80.dp,
                )
            }
        }
        // The prompt takes the height the options and the response cards leave, shrinking long
        // questions so nothing is pushed off a 1280×800 projector.
        Text(
            run.question.prompt,
            style = MaterialTheme.typography.displayMedium.copy(lineHeight = 1.15.em),
            color = Backbench.colors.ink,
            autoSize = TextAutoSize.StepBased(minFontSize = 26.sp, maxFontSize = 54.sp),
            modifier = Modifier.weight(1f, fill = false),
        )
        run.question.options.forEachIndexed { index, option ->
            ResultBar(
                letter = OPTION_LETTERS[index],
                text = option,
                count = counts.getOrElse(index) { 0 },
                total = total,
                showCounts = showCounts,
                correct = run.reveal?.correctIndex == index,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            BackbenchCard(Modifier.weight(0.35f), contentPadding = PaddingValues(22.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Eyebrow(stringResource(Res.string.cohort_response), modifier = Modifier.weight(1f))
                    if (run.answers.size >= room.connectedCount &&
                        room.connectedCount > 0
                    ) {
                        StatusPill(stringResource(Res.string.all_submitted), tone = PillTone.Positive, dot = true)
                    }
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "${run.answers.size}",
                        style = MaterialTheme.typography.displayLarge.tabular(),
                        color = Backbench.colors.ink,
                    )
                    Text(
                        " / ${room.connectedCount}",
                        style = MaterialTheme.typography.headlineLarge.tabular(),
                        color = Backbench.colors.inkMuted,
                    )
                }
                Text(
                    stringResource(Res.string.answers_in),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Backbench.colors.inkMuted,
                )
                run.reveal?.let { reveal ->
                    val accuracy = if (total ==
                        0
                    ) {
                        0
                    } else {
                        reveal.counts.getOrElse(reveal.correctIndex) { 0 } * PERCENT / total
                    }
                    Text(
                        stringResource(Res.string.accuracy_value, accuracy),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Backbench.colors.positiveText,
                    )
                }
            }
            val explanation = run.reveal?.explanation
            if (explanation != null && explanation.isNotBlank() && showExplanation) {
                BackbenchCard(
                    Modifier.weight(0.65f),
                    color = Backbench.colors.sunken,
                    contentPadding = PaddingValues(22.dp),
                ) {
                    Row {
                        Icon(
                            Icons.Rounded.Psychology,
                            contentDescription = null,
                            tint = Backbench.colors.brand,
                            modifier = Modifier.size(36.dp),
                        )
                        Spacer(Modifier.size(16.dp))
                        Column {
                            Eyebrow(stringResource(Res.string.key_takeaway))
                            Text(
                                explanation,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Backbench.colors.ink,
                            )
                        }
                    }
                }
            } else {
                Spacer(Modifier.weight(0.65f))
            }
        }
    }
}

/** One answer of the projected quiz: a bar that fills with the share of the class; the correct one turns green. */
@Composable
private fun ResultBar(letter: String, text: String, count: Int, total: Int, showCounts: Boolean, correct: Boolean) {
    val palette = Backbench.colors
    val fraction by animateFloatAsState(
        if (showCounts &&
            total > 0
        ) {
            count / total.toFloat()
        } else {
            0f
        },
        tween(BAR_MILLIS),
        label = "bar",
    )
    val fill = if (correct) palette.brandStrong else palette.sunken
    Surface(
        shape = MaterialTheme.shapes.large,
        color = palette.surface,
        border = BorderStroke(1.dp, if (correct) palette.brandStrong else palette.border),
        modifier = Modifier.fillMaxWidth().heightIn(min = 60.dp),
    ) {
        Box {
            Box(Modifier.matchParentSize()) {
                Box(Modifier.fillMaxWidth(if (correct) 1f else fraction).fillMaxHeight().background(fill))
            }
            Row(
                Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(
                        40.dp,
                    ).background(if (correct) Color.White else palette.raised, MaterialTheme.shapes.medium),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        letter,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (correct) palette.brandStrong else palette.ink,
                    )
                }
                Spacer(Modifier.size(20.dp))
                Text(
                    text,
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontFamily = MaterialTheme.typography.bodyLarge.fontFamily,
                    ),
                    color = if (correct) palette.onBrand else palette.ink,
                    modifier = Modifier.weight(1f),
                )
                if (correct) {
                    StatusPill(
                        stringResource(Res.string.correct_answer).uppercase(),
                        tone = PillTone.Positive,
                        icon = Icons.Rounded.CheckCircle,
                    )
                    Spacer(Modifier.size(16.dp))
                }
                if (showCounts) {
                    val percent = if (total == 0) 0 else count * PERCENT / total
                    Text(
                        stringResource(Res.string.students_option, count, percent),
                        style = MaterialTheme.typography.titleMedium.tabular(),
                        color = if (correct) palette.onBrand else palette.inkMuted,
                    )
                }
            }
        }
    }
}

@Composable
private fun PulsePresenter(room: RoomState) {
    val pulse = room.pulse
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(28.dp)) {
        Eyebrow(room.session.course + " · " + room.topic)
        Text(
            stringResource(Res.string.presenter_pulse),
            style = MaterialTheme.typography.displayMedium,
            color = Backbench.colors.ink,
        )
        val answers = pulse?.responses?.values?.toList().orEmpty()
        PulseAnswer.entries.forEach { answer ->
            val count = answers.count { it == answer }
            val color = when (answer) {
                PulseAnswer.GotIt -> Backbench.colors.positive
                PulseAnswer.KindOf -> Backbench.colors.lost
                PulseAnswer.Lost -> Backbench.colors.coral
            }
            val fraction by animateFloatAsState(
                if (answers.isEmpty()) 0f else count / answers.size.toFloat(),
                tween(BAR_MILLIS),
                label = "pulse",
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    pulseLabel(answer),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Backbench.colors.ink,
                    modifier = Modifier.widthIn(min = 220.dp),
                )
                Box(
                    Modifier.weight(
                        1f,
                    ).heightIn(min = 48.dp).background(Backbench.colors.sunken, MaterialTheme.shapes.medium),
                ) {
                    Box(
                        Modifier.fillMaxWidth(
                            fraction,
                        ).heightIn(min = 48.dp).background(color, MaterialTheme.shapes.medium),
                    )
                }
                Spacer(Modifier.size(20.dp))
                // Fixed width so every bar track ends at the same place whatever the count.
                Text(
                    "$count",
                    style = MaterialTheme.typography.displaySmall.tabular(),
                    color = Backbench.colors.ink,
                    textAlign = TextAlign.End,
                    modifier = Modifier.widthIn(min = 72.dp),
                )
            }
        }
        Text(
            stringResource(Res.string.responses_locked, answers.size, room.connectedCount),
            style = MaterialTheme.typography.titleLarge.tabular(),
            color = Backbench.colors.inkMuted,
        )
    }
}

private val MONO = TextStyle(fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold)
private const val MILLIS_PER_SECOND = 1_000L
private const val PERCENT = 100
private const val BAR_MILLIS = 700
