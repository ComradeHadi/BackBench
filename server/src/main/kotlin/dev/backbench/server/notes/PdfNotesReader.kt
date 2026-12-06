package dev.backbench.server.notes

import dev.backbench.core.host.LectureNotes
import dev.backbench.core.host.NotesReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.pdfbox.Loader
import org.apache.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.IOException

/** Reads lecture notes: text is extracted from PDFs with PDFBox; Markdown and text files are read as-is. */
class PdfNotesReader : NotesReader {
    override suspend fun read(path: String): LectureNotes = withContext(Dispatchers.IO) {
        val file = File(path)
        if (!file.isFile) throw IOException("Not a file: ${file.name}")
        if (file.length() > MAX_BYTES) throw IOException("${file.name} is larger than 50 MB")
        when (file.extension.lowercase()) {
            "pdf" -> {
                Loader.loadPDF(file).use { document ->
                    LectureNotes(
                        file.name,
                        normalize(PDFTextStripper().getText(document)),
                        document.numberOfPages,
                        file.length(),
                    )
                }
            }

            in TEXT_EXTENSIONS -> {
                LectureNotes(file.name, normalize(file.readText()), 1, file.length())
            }

            else -> {
                throw IOException("Unsupported file type: .${file.extension}")
            }
        }
    }

    private fun normalize(text: String): String = text
        .replace(HYPHENATED_BREAK, "")
        .replace(Regex("[ \\t]+"), " ")
        .replace(Regex("\\n{3,}"), "\n\n")
        .trim()

    companion object {
        /** File extensions accepted besides PDF. */
        val TEXT_EXTENSIONS = setOf("txt", "md", "markdown", "kt", "java", "py", "c", "cpp", "js")
        private const val MAX_BYTES = 50L * 1024 * 1024
        private val HYPHENATED_BREAK = Regex("-\\n(?=[a-z])")
    }
}
