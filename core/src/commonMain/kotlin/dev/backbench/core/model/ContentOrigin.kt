package dev.backbench.core.model

import kotlinx.serialization.Serializable

/**
 * Who produced a piece of content. Anything not written by a person is rendered with the
 * violet "AI" styling so students and lecturers can always tell the difference.
 */
@Serializable
enum class ContentOrigin {
    /** Written or edited by the lecturer. */
    Human,

    /** Produced by a language model (local or cloud). */
    Ai,

    /** Produced by Backbench's built-in, offline heuristics. */
    Heuristic,
    ;

    /** True for content that was generated rather than written by a person. */
    val isGenerated: Boolean get() = this != Human
}
