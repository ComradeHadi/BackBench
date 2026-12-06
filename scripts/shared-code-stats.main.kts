#!/usr/bin/env kotlin
/*
 * Counts Kotlin lines of code per module and source set and prints a Markdown table with the
 * share of code that lives in shared (common) source sets.
 *
 * Run from the repository root:  kotlin scripts/shared-code-stats.main.kts
 *
 * A line counts when it is not blank and not a comment-only line. Test source sets are listed
 * separately and are not part of the production percentage.
 */
import java.io.File

data class Row(val module: String, val sourceSet: String, val lines: Int) {
    val isTest: Boolean get() = sourceSet.contains("Test", ignoreCase = true) || sourceSet == "test"

    /** Code written once for every platform (commonMain / webMain are shared; JVM-only modules are not). */
    val isShared: Boolean get() = sourceSet == "commonMain"
}

val root = File(".").canonicalFile
val modules = listOf("core", "client", "ui", "server", "desktopApp", "androidApp", "webApp")

fun countLines(file: File): Int {
    var inBlock = false
    return file.readLines().count { raw ->
        val line = raw.trim()
        when {
            inBlock -> {
                if (line.contains("*/")) inBlock = false
                false
            }
            line.startsWith("/*") -> {
                inBlock = !line.contains("*/")
                false
            }
            line.isEmpty() || line.startsWith("//") || line.startsWith("*") -> false
            else -> true
        }
    }
}

val rows = modules.flatMap { module ->
    val src = File(root, "$module/src")
    src.listFiles().orEmpty().filter { it.isDirectory }.sortedBy { it.name }.mapNotNull { sourceSet ->
        val lines = sourceSet.walkTopDown().filter { it.extension == "kt" }.sumOf(::countLines)
        if (lines == 0) null else Row(module, sourceSet.name, lines)
    }
}

val production = rows.filterNot { it.isTest }
val shared = production.filter { it.isShared }.sumOf { it.lines }
val total = production.sumOf { it.lines }
val swift = File(root, "iosApp").walkTopDown().filter { it.extension == "swift" }.sumOf(::countLines)

println("| Module | Source set | Kotlin lines | Shared |")
println("|---|---|---:|:---:|")
rows.forEach { row ->
    val mark = when {
        row.isTest -> "test"
        row.isShared -> "yes"
        else -> "no"
    }
    println("| `${row.module}` | `${row.sourceSet}` | ${row.lines} | $mark |")
}
println()
println("**Production Kotlin:** $total lines, of which **$shared in `commonMain`** " +
    "(**${"%.1f".format(shared * 100.0 / total)}% shared** across Android, iOS, desktop and web).")
println()
println("Test Kotlin: ${rows.filter { it.isTest }.sumOf { it.lines }} lines. Swift (iOS entry point): $swift lines.")
