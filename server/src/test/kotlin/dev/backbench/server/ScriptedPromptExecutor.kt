package dev.backbench.server

import ai.koog.agents.core.tools.ToolDescriptor
import ai.koog.prompt.Prompt
import ai.koog.prompt.dsl.ModerationResult
import ai.koog.prompt.executor.model.PromptExecutor
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.message.Message
import ai.koog.prompt.message.ResponseMetaInfo
import ai.koog.prompt.streaming.StreamFrame
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/** A Koog [PromptExecutor] that answers with canned responses, standing in for a real model. */
class ScriptedPromptExecutor(private val responses: MutableList<String>) : PromptExecutor() {
    val prompts = mutableListOf<Prompt>()

    override suspend fun execute(prompt: Prompt, model: LLModel, tools: List<ToolDescriptor>): Message.Assistant {
        prompts += prompt
        val text = if (responses.size > 1) responses.removeAt(0) else responses.single()
        return Message.Assistant(text, ResponseMetaInfo.Empty)
    }

    override fun executeStreaming(prompt: Prompt, model: LLModel, tools: List<ToolDescriptor>): Flow<StreamFrame> =
        emptyFlow()

    override suspend fun moderate(prompt: Prompt, model: LLModel): ModerationResult = error("Not used")

    override fun close() = Unit
}
