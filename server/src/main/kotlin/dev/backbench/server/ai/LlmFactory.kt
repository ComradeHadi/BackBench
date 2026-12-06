package dev.backbench.server.ai

import ai.koog.prompt.executor.clients.anthropic.AnthropicLLMClient
import ai.koog.prompt.executor.clients.anthropic.AnthropicModels
import ai.koog.prompt.executor.clients.openai.OpenAILLMClient
import ai.koog.prompt.executor.clients.openai.OpenAIModels
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.executor.ollama.client.OllamaClient
import ai.koog.prompt.executor.ollama.client.toLLModel
import ai.koog.prompt.llm.LLModel
import dev.backbench.core.host.CloudProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URI

/** Builds Koog-backed models for the local (Ollama) and cloud modes. */
object LlmFactory {
    /**
     * Connects to Ollama at [baseUrl] and returns [modelName] if it is installed, otherwise the first
     * installed model. Throws when Ollama is not running; returns `null` when no model is installed.
     */
    suspend fun ollama(baseUrl: String, modelName: String): StructuredLlm? {
        ensureReachable(baseUrl)
        val client = OllamaClient(baseUrl = baseUrl)
        val cards = client.getModels()
        val card =
            cards.firstOrNull { it.name == modelName || it.name.substringBefore(':') == modelName.substringBefore(':') }
                ?: cards.firstOrNull()
                ?: return null
        return KoogStructuredLlm(MultiLLMPromptExecutor(client), card.toLLModel())
    }

    /** Fails fast with a short message when nothing listens at [baseUrl], instead of a long client stack trace. */
    private suspend fun ensureReachable(baseUrl: String) = withContext(Dispatchers.IO) {
        val uri = URI(baseUrl)
        Socket().use {
            it.connect(
                InetSocketAddress(
                    uri.host,
                    if (uri.port >
                        0
                    ) {
                        uri.port
                    } else {
                        DEFAULT_OLLAMA_PORT
                    },
                ),
                PROBE_MILLIS,
            )
        }
    }

    private const val DEFAULT_OLLAMA_PORT = 11434
    private const val PROBE_MILLIS = 500

    /** A cloud model reached with the lecturer's own [apiKey]. */
    fun cloud(provider: CloudProvider, apiKey: String, modelName: String): StructuredLlm {
        val (client, defaultModel) =
            when (provider) {
                CloudProvider.OpenAi -> OpenAILLMClient(apiKey = apiKey) to OpenAIModels.Chat.GPT4oMini
                CloudProvider.Anthropic -> AnthropicLLMClient(apiKey = apiKey) to AnthropicModels.Haiku_4_5
            }
        val model =
            if (modelName.isBlank()) {
                defaultModel
            } else {
                LLModel(
                    defaultModel.provider,
                    modelName,
                    defaultModel.capabilities,
                    defaultModel.contextLength,
                    defaultModel.maxOutputTokens,
                )
            }
        return KoogStructuredLlm(MultiLLMPromptExecutor(client), model)
    }
}
