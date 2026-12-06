package dev.backbench.server.ai

import dev.backbench.core.ai.AiMode
import dev.backbench.core.ai.HeuristicQuestionClusterer
import dev.backbench.core.ai.HeuristicQuizGenerator
import dev.backbench.core.ai.HeuristicRecapWriter
import dev.backbench.core.ai.QuestionClusterer
import dev.backbench.core.ai.QuizGenerator
import dev.backbench.core.ai.QuizRequest
import dev.backbench.core.ai.RecapDraft
import dev.backbench.core.ai.RecapInput
import dev.backbench.core.ai.RecapWriter
import dev.backbench.core.host.AiControl
import dev.backbench.core.host.AiPreference
import dev.backbench.core.host.AiStatus
import dev.backbench.core.host.CloudProvider
import dev.backbench.core.host.HostSettings
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionCluster
import dev.backbench.core.model.QuizQuestion
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.slf4j.LoggerFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/** How long each AI task may take before Backbench falls back to the offline heuristics. */
data class AiTimeouts(
    val detect: Duration = 3.seconds,
    val cluster: Duration = 10.seconds,
    val quiz: Duration = 45.seconds,
    val recap: Duration = 30.seconds,
)

/**
 * Picks the best available AI mode (local Ollama, cloud, or the built-in heuristics) and runs every
 * request with a timeout. Any error or timeout falls back to [AiMode.Basic] for that request, so the
 * lecturer is never blocked by a model.
 */
class AiRouter(
    private val scope: CoroutineScope,
    private val settings: StateFlow<HostSettings>,
    private val cloudKey: () -> String?,
    private val local: suspend (url: String, model: String) -> StructuredLlm? = LlmFactory::ollama,
    private val cloud: (CloudProvider, String, String) -> StructuredLlm = LlmFactory::cloud,
    private val timeouts: AiTimeouts = AiTimeouts(),
) : AiControl,
    QuestionClusterer,
    QuizGenerator,
    RecapWriter {
    private val mutableStatus = MutableStateFlow(AiStatus())
    private var active: StructuredLlm? = null
    private val heuristicClusterer = HeuristicQuestionClusterer()
    private val heuristicQuiz = HeuristicQuizGenerator()
    private val heuristicRecap = HeuristicRecapWriter()

    override val status: StateFlow<AiStatus> = mutableStatus.asStateFlow()

    /** Re-detects the mode whenever an AI-related setting changes. */
    fun start() {
        scope.launch {
            settings
                .map { listOf(it.aiPreference, it.ollamaUrl, it.ollamaModel, it.cloudProvider, it.cloudModel) }
                .distinctUntilChanged()
                .collect { detect() }
        }
    }

    override fun refresh() {
        scope.launch { detect() }
    }

    /** Chooses the AI mode according to the preference and what is reachable right now. */
    suspend fun detect() {
        val current = settings.value
        val localLlm = if (current.aiPreference in LOCAL_FIRST) tryLocal(current) else null
        val key = cloudKey()?.takeIf { it.isNotBlank() }
        val (mode, llm) =
            when {
                localLlm != null -> {
                    AiMode.Local to localLlm
                }

                current.aiPreference in CLOUD_ALLOWED && key != null -> {
                    AiMode.Cloud to cloud(current.cloudProvider, key, current.cloudModel)
                }

                else -> {
                    AiMode.Basic to null
                }
            }
        active = llm
        mutableStatus.update { it.copy(mode = mode, model = llm?.modelName) }
        log.info("AI mode: {} ({})", mode, llm?.modelName ?: "heuristics")
    }

    override suspend fun cluster(questions: List<Question>): List<QuestionCluster> =
        run(timeouts.cluster, { LlmQuestionClusterer(it).cluster(questions) }) { heuristicClusterer.cluster(questions) }

    override suspend fun generate(request: QuizRequest): List<QuizQuestion> =
        run(timeouts.quiz, { LlmQuizGenerator(it).generate(request).ifEmpty { error("No valid questions") } }) {
            heuristicQuiz.generate(request)
        }

    override suspend fun write(input: RecapInput): RecapDraft =
        run(timeouts.recap, { LlmRecapWriter(it).write(input) }) { heuristicRecap.write(input) }

    private suspend fun tryLocal(current: HostSettings): StructuredLlm? {
        val result =
            withTimeoutOrNull(timeouts.detect) { runCatching { local(current.ollamaUrl, current.ollamaModel) } }
        val error = result?.exceptionOrNull()
        if (error is CancellationException) throw error
        if (result == null ||
            error != null
        ) {
            log.info("Ollama not available at {}: {}", current.ollamaUrl, error?.message ?: "timeout")
        }
        return result?.getOrNull()
    }

    private suspend fun <T> run(timeout: Duration, ai: suspend (StructuredLlm) -> T, fallback: suspend () -> T): T {
        val llm = active ?: return fallback()
        mutableStatus.update { it.copy(busy = true) }
        try {
            val result = withTimeoutOrNull(timeout) { runCatching { ai(llm) } }
            val error = result?.exceptionOrNull()
            if (error is CancellationException) throw error
            if (result != null && error == null) {
                mutableStatus.update { it.copy(lastFallback = null) }
                return result.getOrThrow()
            }
            val reason = error?.message ?: "timed out after $timeout"
            log.warn("AI request failed, using Basic mode instead: {}", reason)
            mutableStatus.update { it.copy(lastFallback = reason) }
            return fallback()
        } finally {
            mutableStatus.update { it.copy(busy = false) }
        }
    }

    private companion object {
        val log = LoggerFactory.getLogger(AiRouter::class.java)
        val LOCAL_FIRST = setOf(AiPreference.Auto, AiPreference.Local)
        val CLOUD_ALLOWED = setOf(AiPreference.Auto, AiPreference.Cloud)
    }
}
