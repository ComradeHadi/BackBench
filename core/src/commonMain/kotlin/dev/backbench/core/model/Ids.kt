package dev.backbench.core.model

import kotlinx.serialization.Serializable
import kotlin.jvm.JvmInline

/**
 * Anonymous, per-session identifier of a connected student.
 *
 * The server derives it from the device ID privately, so neither the lecturer nor other
 * students can ever map it back to a device or a person.
 */
@Serializable
@JvmInline
value class MemberId(val value: String)

/** Identifier of a question on the question wall. */
@Serializable
@JvmInline
value class QuestionId(val value: String)

/** Identifier of a quiz question, stable across edits and regeneration. */
@Serializable
@JvmInline
value class QuizQuestionId(val value: String)
