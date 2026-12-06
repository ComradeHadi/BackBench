package dev.backbench.server

import ai.koog.prompt.executor.ollama.client.OllamaModels
import dev.backbench.core.ai.AiMode
import dev.backbench.core.ai.QuizRequest
import dev.backbench.core.ai.RecapInput
import dev.backbench.core.host.AiPreference
import dev.backbench.core.host.HostSettings
import dev.backbench.core.model.ContentOrigin
import dev.backbench.core.model.Question
import dev.backbench.core.model.QuestionId
import dev.backbench.core.rules.QuizScoring
import dev.backbench.server.ai.AiRouter
import dev.backbench.server.ai.AiTimeouts
import dev.backbench.server.ai.KoogStructuredLlm
import dev.backbench.server.ai.LlmQuestionClusterer
import dev.backbench.server.ai.LlmQuizGenerator
import dev.backbench.server.ai.LlmRecapWriter
import dev.backbench.server.ai.StructuredLlm
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.KSerializer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class AiTest {
    private val model = OllamaModels.Meta.LLAMA_3_2

    private fun koog(vararg responses: String) =
        KoogStructuredLlm(ScriptedPromptExecutor(responses.toMutableList()), model)

    private val questions =
        listOf(
            Question(QuestionId("a"), "Why does recursion need a base case?", 1),
            Question(QuestionId("b"), "What happens without a base case?", 2),
            Question(QuestionId("c"), "Is the heap faster than the stack?", 3),
        )

    private val notes =
        """
        Each recursive call pushes a new activation record onto the call stack.
        When the base case evaluates to true, recursion stops and the stack unwinds by popping frames in LIFO order.
        Without a base case the recursion continues until the stack overflows and the program crashes.
        Tail recursion lets a compiler reuse the current activation record instead of allocating a new frame.
        The heap stores dynamically allocated objects, while the stack stores frames for active calls.
        """.trimIndent()

    @Test
    fun koogClusterOutputIsParsedAndValidated() = runTest {
        val llm =
            koog(
                """{"groups":[{"summary":"Why recursion needs a base case","questionNumbers":[1,2,2,9]},""" +
                    """{"summary":"x","questionNumbers":[3]}]}""",
            )
        val clusters = LlmQuestionClusterer(llm).cluster(questions)
        val cluster = clusters.single()
        assertEquals(listOf("a", "b"), cluster.questionIds.map { it.value }.sorted())
        assertEquals(ContentOrigin.Ai, cluster.origin)
    }

    @Test
    fun koogQuizOutputIsRepairedAndInvalidQuestionsAreRetried() = runTest {
        val invalid = """{"questions":[{"prompt":"Broken?","options":["a","b"],"correctIndex":0,"explanation":""}]}"""
        val valid = """{"questions":[
            {"prompt":"What stops recursion?",
             "options":["A) The base case","B) The heap","C) A loop","D) The compiler"],
             "correctIndex":0,"explanation":"The base case returns without recursing."},
            {"prompt":"What order do frames pop in?","options":["FIFO","LIFO","Random","Sorted"],"correctIndex":1,"explanation":"Stacks are LIFO."}
        ]}"""
        val generated = LlmQuizGenerator(koog(invalid, valid)).generate(QuizRequest(notes, "Recursion", count = 2))
        assertEquals(2, generated.size)
        assertEquals("The base case", generated.first().options.first())
        generated.forEach { assertTrue(QuizScoring.validate(it).isEmpty()) }
        assertTrue(generated.all { it.origin == ContentOrigin.Ai })
    }

    @Test
    fun koogRecapIsTrimmed() = runTest {
        val llm =
            koog("""{"headline":"Recursion","takeaways":["One."," ","Two.","Three.","Four.","Five.","Six."]}""")
        val draft =
            LlmRecapWriter(
                llm,
            ).write(
                RecapInput("CS", "Recursion", listOf("Stack"), emptyList(), emptyList(), emptyList(), emptyList()),
            )
        assertEquals(5, draft.takeaways.size)
        assertEquals(ContentOrigin.Ai, draft.origin)
    }

    @Test
    fun routerUsesLocalModelWhenOllamaIsAvailable() = runTest {
        val router =
            router(local = {
                    _,
                    _,
                ->
                koog("""{"groups":[{"summary":"Base cases","questionNumbers":[1,2]}]}""")
            })
        router.detect()
        assertEquals(AiMode.Local, router.status.value.mode)
        assertEquals(ContentOrigin.Ai, router.cluster(questions).single().origin)
    }

    @Test
    fun routerFallsBackToBasicOnErrors() = runTest {
        val router = router(local = { _, _ -> koog("not json at all") })
        router.detect()
        val clusters = router.cluster(questions)
        assertTrue(clusters.all { it.origin == ContentOrigin.Heuristic })
        assertNotNull(router.status.value.lastFallback)
        val quiz = router.generate(QuizRequest(notes, "Recursion"))
        assertEquals(3, quiz.size)
        assertTrue(quiz.all { it.origin == ContentOrigin.Heuristic })
    }

    @Test
    fun routerFallsBackWhenTheModelIsTooSlow() = runTest {
        val slow =
            object : StructuredLlm {
                override val modelName = "slow"

                override suspend fun <T> ask(
                    system: String,
                    user: String,
                    serializer: KSerializer<T>,
                    examples: List<T>,
                ): T = awaitCancellation()
            }
        val router = router(local = { _, _ -> slow }, timeouts = AiTimeouts(cluster = 1.seconds))
        router.detect()
        assertTrue(router.cluster(questions).all { it.origin == ContentOrigin.Heuristic })
        assertTrue(
            router.status.value.lastFallback
                .orEmpty()
                .contains("timed out"),
        )
    }

    @Test
    fun routerUsesBasicWhenNothingIsAvailableAndCloudWhenKeyIsSet() = runTest {
        val unavailable = router(local = { _, _ -> error("connection refused") })
        unavailable.detect()
        assertEquals(AiMode.Basic, unavailable.status.value.mode)
        val cloud = router(local = { _, _ -> null }, key = "sk-test", cloud = koog("{}"))
        cloud.detect()
        assertEquals(AiMode.Cloud, cloud.status.value.mode)
        val basicOnly = router(local = { _, _ -> koog("{}") }, preference = AiPreference.Basic)
        basicOnly.detect()
        assertEquals(AiMode.Basic, basicOnly.status.value.mode)
    }

    private fun kotlinx.coroutines.test.TestScope.router(
        local: suspend (String, String) -> StructuredLlm?,
        key: String? = null,
        cloud: StructuredLlm = koog("{}"),
        preference: AiPreference = AiPreference.Auto,
        timeouts: AiTimeouts = AiTimeouts(),
    ) = AiRouter(
        scope = backgroundScope,
        settings = MutableStateFlow(HostSettings(aiPreference = preference)),
        cloudKey = { key },
        local = local,
        cloud = { _, _, _ -> cloud },
        timeouts = timeouts,
    )
}
