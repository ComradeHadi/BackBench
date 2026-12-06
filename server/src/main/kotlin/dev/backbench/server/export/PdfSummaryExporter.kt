package dev.backbench.server.export

import dev.backbench.core.host.SessionRecord
import dev.backbench.core.host.SummaryExporter
import dev.backbench.core.summary.SessionSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.pdfbox.pdmodel.PDDocument
import org.apache.pdfbox.pdmodel.PDPage
import org.apache.pdfbox.pdmodel.PDPageContentStream
import org.apache.pdfbox.pdmodel.common.PDRectangle
import org.apache.pdfbox.pdmodel.font.PDFont
import org.apache.pdfbox.pdmodel.font.PDType0Font
import java.awt.Color
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Writes the session summary as a one-to-two page PDF report with the lost-meter timeline. */
class PdfSummaryExporter(private val zone: ZoneId = ZoneId.systemDefault()) : SummaryExporter {
    override suspend fun exportPdf(record: SessionRecord, path: String) = withContext(Dispatchers.IO) {
        PDDocument().use { document ->
            val fonts =
                Fonts(
                    load(document, "inter_regular.ttf"),
                    load(document, "inter_semibold.ttf"),
                    load(document, "fraunces_medium.ttf"),
                )
            PdfWriter(document, fonts).render(
                record,
                SessionSummary.of(
                    record.state,
                    record.endedAtMillis ?: System.currentTimeMillis(),
                ),
            )
            document.save(File(path))
        }
    }

    private fun load(document: PDDocument, name: String): PDFont {
        val stream = requireNotNull(javaClass.classLoader.getResourceAsStream("fonts/$name")) { "Missing font $name" }
        return stream.use { PDType0Font.load(document, it) }
    }

    private class Fonts(val regular: PDFont, val bold: PDFont, val serif: PDFont)

    private inner class PdfWriter(private val document: PDDocument, private val fonts: Fonts) {
        private lateinit var stream: PDPageContentStream
        private var y = 0f

        fun render(record: SessionRecord, summary: SessionSummary) {
            newPage()
            val session = record.state.session
            text(session.title, fonts.serif, TITLE_SIZE)
            text(
                "${session.course} · ${session.lecturerName} · ${format(session.startedAtMillis)}",
                fonts.regular,
                SMALL,
                MUTED,
            )
            gap()
            text(
                "Duration ${summary.durationMillis / MILLIS_PER_MINUTE} min   ·   " +
                    "Peak ${summary.peakConnected} students   ·   " +
                    "${summary.questionCount} questions (${summary.answeredCount} answered)   ·   " +
                    "Quiz accuracy ${summary.averageAccuracyPercent?.let { "$it%" } ?: "n/a"}",
                fonts.bold,
                BODY,
            )
            gap()
            heading("Lost-meter timeline")
            timeline(summary)
            summary.spikes.forEach {
                text(
                    "• ${format(it.sample.atMillis, TIME)} · ${it.sample.percent}% lost · ${it.topic}",
                    fonts.regular,
                    BODY,
                )
            }
            gap()
            heading("Top questions")
            summary.topQuestions.forEach {
                val status = if (it.question.isAnswered) "answered" else "open"
                wrapped("• ${it.question.text} (${it.question.votes} votes, $status)")
            }
            if (summary.quizResults.isNotEmpty()) {
                gap()
                heading("Quiz performance")
                summary.quizResults.forEachIndexed { index, result ->
                    val accuracy = (result.accuracy * PERCENT).roundToInt()
                    wrapped("Q${index + 1}: ${result.prompt} — $accuracy% correct (${result.answered} answers)")
                }
            }
            if (record.recapTakeaways.isNotEmpty()) {
                gap()
                heading(record.recapHeadline ?: "Recap")
                record.recapTakeaways.forEach { wrapped("• $it") }
            }
            stream.close()
        }

        private fun newPage() {
            if (::stream.isInitialized) stream.close()
            val page = PDPage(PDRectangle.A4)
            document.addPage(page)
            stream = PDPageContentStream(document, page)
            y = page.mediaBox.height - MARGIN
        }

        private fun ensure(space: Float) {
            if (y - space < MARGIN) newPage()
        }

        private fun heading(value: String) = text(value, fonts.bold, HEADING)

        private fun gap() {
            y -= GAP
        }

        private fun text(value: String, font: PDFont, size: Float, color: Color = INK) {
            ensure(size * LINE)
            stream.beginText()
            stream.setNonStrokingColor(color)
            stream.setFont(font, size)
            stream.newLineAtOffset(MARGIN, y - size)
            stream.showText(printable(value, font))
            stream.endText()
            y -= size * LINE
        }

        private fun wrapped(value: String) {
            val width = PDRectangle.A4.width - 2 * MARGIN
            val lines = mutableListOf(StringBuilder())
            value.split(' ').forEach { word ->
                val candidate = if (lines.last().isEmpty()) word else "${lines.last()} $word"
                if (fonts.regular.getStringWidth(printable(candidate, fonts.regular)) / FONT_UNITS * BODY > width) {
                    lines += StringBuilder(word)
                } else {
                    lines.last().apply {
                        clear()
                        append(candidate)
                    }
                }
            }
            lines.forEach { text(it.toString(), fonts.regular, BODY) }
        }

        private fun timeline(summary: SessionSummary) {
            ensure(CHART_HEIGHT + GAP)
            val samples = summary.timeline
            val left = MARGIN
            val width = PDRectangle.A4.width - 2 * MARGIN
            val bottom = y - CHART_HEIGHT
            stream.setStrokingColor(BORDER)
            stream.addRect(left, bottom, width, CHART_HEIGHT)
            stream.stroke()
            if (samples.size >= 2) {
                val start = samples.first().atMillis
                val span = (samples.last().atMillis - start).coerceAtLeast(1).toFloat()
                val maxPercent = maxOf(samples.maxOf { it.percent }, MIN_SCALE).toFloat()
                stream.setStrokingColor(BRAND)
                stream.setLineWidth(LINE_WIDTH)
                samples.forEachIndexed { index, sample ->
                    val px = left + (sample.atMillis - start) / span * width
                    val py = bottom + sample.percent / maxPercent * (CHART_HEIGHT - CHART_PADDING)
                    if (index == 0) stream.moveTo(px, py) else stream.lineTo(px, py)
                }
                stream.stroke()
            }
            y = bottom - GAP
        }

        private fun printable(value: String, font: PDFont): String = value.filter { char ->
            runCatching { font.encode(char.toString()) }.isSuccess
        }

        private fun format(millis: Long, pattern: DateTimeFormatter = DATE_TIME): String =
            pattern.format(Instant.ofEpochMilli(millis).atZone(zone))
    }

    private companion object {
        const val MARGIN = 48f
        const val TITLE_SIZE = 22f
        const val HEADING = 13f
        const val BODY = 10.5f
        const val SMALL = 9.5f
        const val LINE = 1.45f
        const val GAP = 10f
        const val CHART_HEIGHT = 120f
        const val CHART_PADDING = 10f
        const val LINE_WIDTH = 1.5f
        const val MIN_SCALE = 20
        const val FONT_UNITS = 1000f
        const val PERCENT = 100
        const val MILLIS_PER_MINUTE = 60_000
        val INK = Color(0x1C, 0x1F, 0x26)
        val MUTED = Color(0x5B, 0x61, 0x70)
        val BORDER = Color(0xE8, 0xE5, 0xDD)
        val BRAND = Color(0x1F, 0x6F, 0x5C)
        val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm")
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    }
}
