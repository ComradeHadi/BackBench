package dev.backbench.server.ai

import ai.koog.prompt.dsl.prompt
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.executor.model.executeStructured
import ai.koog.prompt.llm.LLModel
import kotlinx.serialization.KSerializer

/** A language model that answers with typed, structured data. */
interface StructuredLlm {
    /** A human-readable model name for the status pill. */
    val modelName: String

    /** Asks the model and parses the answer into [serializer]'s type. Throws when the model fails. */
    suspend fun <T> ask(system: String, user: String, serializer: KSerializer<T>, examples: List<T>): T
}

/** [StructuredLlm] on top of a Koog [PromptExecutor], using Koog's structured output support. */
class KoogStructuredLlm(private val executor: PromptExecutor, private val model: LLModel) : StructuredLlm {
    override val modelName: String get() = model.id

    override suspend fun <T> ask(system: String, user: String, serializer: KSerializer<T>, examples: List<T>): T {
        val request =
            prompt("backbench") {
                system(system)
                user(user)
            }
        return executor.executeStructured(request, model, serializer, examples).getOrThrow().data
    }
}
