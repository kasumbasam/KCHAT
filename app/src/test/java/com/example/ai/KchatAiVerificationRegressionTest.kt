package com.example.ai

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.Instant

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class KchatAiVerificationRegressionTest {

    private val fixedNowMillis = Instant.parse("2026-12-15T10:00:00Z").toEpochMilli()

    private class FakeHttpClient(
        private val handler: (String) -> HttpFetchResult
    ) : HttpGetClient {
        val requestedUrls = mutableListOf<String>()
        override suspend fun get(url: String, timeoutMs: Int): HttpFetchResult {
            requestedUrls += url
            return handler(url)
        }
    }

    private data class RecordedCall(
        val modelName: String,
        val useLowThinking: Boolean,
        val systemPrompt: String,
        val historyPairs: List<Pair<String, String>>,
        val userMessage: String,
        val enableSearchGrounding: Boolean
    )

    private class FakeAiBackend(
        private val responder: (RecordedCall) -> AiModelResult
    ) : AiTextBackend {
        val calls = mutableListOf<RecordedCall>()
        override suspend fun generateGroundedStream(
            modelName: String,
            useLowThinking: Boolean,
            systemPrompt: String,
            historyPairs: List<Pair<String, String>>,
            userMessage: String,
            enableSearchGrounding: Boolean,
            onTextDelta: (String) -> Unit
        ): AiModelResult {
            val call = RecordedCall(
                modelName = modelName,
                useLowThinking = useLowThinking,
                systemPrompt = systemPrompt,
                historyPairs = historyPairs,
                userMessage = userMessage,
                enableSearchGrounding = enableSearchGrounding
            )
            calls += call
            val result = responder(call)
            onTextDelta(result.text)
            return result
        }
    }

    private fun rssFeed(vararg items: Triple<String, String, Pair<String, String>>): String {
        val itemXml = items.joinToString("\n") { (title, url, pubAndDate) ->
            val (publisher, pubDate) = pubAndDate
            """
            <item>
              <title>$title - $publisher</title>
              <link>$url</link>
              <pubDate>$pubDate</pubDate>
              <source url="https://example.org">$publisher</source>
              <description>Verified report from $publisher</description>
            </item>
            """.trimIndent()
        }
        return """<?xml version="1.0" encoding="UTF-8"?><rss version="2.0"><channel>$itemXml</channel></rss>"""
    }

    @Test
    fun `is Jose Chameleone alive triggers live multi-source verification and attaches real sources`() = runTest {
        val http = FakeHttpClient { url ->
            when {
                url.contains("news.google.com") -> HttpFetchResult(
                    200,
                    rssFeed(
                        Triple(
                            "Jose Chameleone speaks to fans after recovery",
                            "https://www.monitor.co.ug/uganda/lifestyle/entertainment/chameleone-recovery",
                            "Daily Monitor" to "Thu, 10 Dec 2026 09:00:00 GMT"
                        ),
                        Triple(
                            "Ugandan singer Jose Chameleone returns to studio",
                            "https://www.bbc.com/news/world-africa-chameleone-2026",
                            "BBC News" to "Fri, 11 Dec 2026 14:30:00 GMT"
                        )
                    )
                )
                url.contains("wikipedia.org/w/api.php") -> HttpFetchResult(
                    200,
                    """{"query":{"search":[{"title":"Jose Chameleone"}]}}"""
                )
                url.contains("wikipedia.org/api/rest_v1/page/summary") -> HttpFetchResult(
                    200,
                    """{
                        "title":"Jose Chameleone",
                        "description":"Ugandan Afrobeat musician",
                        "extract":"Joseph Mayanja, known professionally as Jose Chameleone, is a Ugandan musician.",
                        "timestamp":"2026-12-12T08:00:00Z",
                        "content_urls":{"desktop":{"page":"https://en.wikipedia.org/wiki/Jose_Chameleone"}}
                    }"""
                )
                else -> HttpFetchResult(404, "")
            }
        }
        val backend = FakeAiBackend { call ->
            assertTrue(call.enableSearchGrounding)
            assertTrue(call.systemPrompt.contains("2026-12-15"))
            assertTrue(call.systemPrompt.contains("Daily Monitor"))
            assertTrue(call.systemPrompt.contains("BBC News"))
            AiModelResult(
                text = "**Jose Chameleone** (Joseph Mayanja) is reported alive as of recent December 2026 coverage."
            )
        }

        val orchestrator = KchatAiOrchestrator(
            verifier = LiveWebVerifier(httpClient = http, clockMillis = { fixedNowMillis }),
            backend = backend,
            isTransientError = { false }
        )

        val streamed = mutableListOf<String>()
        val reply = orchestrator.streamVerifiedReply(
            prompt = "Is Jose Chameleone alive?",
            historyPairs = emptyList(),
            memories = emptyList(),
            onChunk = { streamed += it }
        )

        assertTrue(http.requestedUrls.any { it.contains("news.google.com") })
        assertTrue(http.requestedUrls.any { it.contains("wikipedia.org") })
        assertTrue(reply.contains("### Sources"))
        assertTrue(reply.contains("https://www.monitor.co.ug/uganda/lifestyle/entertainment/chameleone-recovery"))
        assertTrue(reply.contains("https://www.bbc.com/news/world-africa-chameleone-2026"))
        assertEquals(reply, streamed.last())
    }

    @Test
    fun `what happened to Jose Chameleone recently flags older reports and does not present them as current`() = runTest {
        val http = FakeHttpClient { url ->
            if (url.contains("news.google.com")) {
                HttpFetchResult(
                    200,
                    rssFeed(
                        Triple(
                            "Jose Chameleone hospitalized in Kampala",
                            "https://www.newvision.co.ug/news/chameleone-2025-report",
                            "New Vision" to "Mon, 10 Feb 2025 10:00:00 GMT"
                        )
                    )
                )
            } else {
                HttpFetchResult(404, "")
            }
        }
        val backend = FakeAiBackend { call ->
            assertTrue(call.systemPrompt.contains("RECENCY WARNING"))
            assertTrue(call.systemPrompt.contains("OLDER REPORT"))
            AiModelResult(
                text = "Based on an earlier report from February 2025, Jose Chameleone was hospitalized in Kampala. No newer developments were retrieved."
            )
        }

        val orchestrator = KchatAiOrchestrator(
            verifier = LiveWebVerifier(httpClient = http, clockMillis = { fixedNowMillis }),
            backend = backend,
            isTransientError = { false }
        )

        val reply = orchestrator.streamVerifiedReply(
            prompt = "What happened to Jose Chameleone recently?",
            historyPairs = emptyList(),
            memories = emptyList(),
            onChunk = {}
        )

        assertTrue(reply.contains("2025-02-10"))
        assertTrue(reply.contains("older", ignoreCase = true))
        assertTrue(reply.contains("https://www.newvision.co.ug/news/chameleone-2025-report"))
    }

    @Test
    fun `latest developments in Uganda retrieves multi-source news and cites verified links`() = runTest {
        val http = FakeHttpClient { url ->
            if (url.contains("news.google.com")) {
                HttpFetchResult(
                    200,
                    rssFeed(
                        Triple(
                            "Uganda parliament debates infrastructure budget",
                            "https://www.monitor.co.ug/uganda/news/budget-2026",
                            "Daily Monitor" to "Mon, 14 Dec 2026 07:00:00 GMT"
                        ),
                        Triple(
                            "East Africa trade summit opens in Kampala",
                            "https://www.reuters.com/world/africa/kampala-summit-2026",
                            "Reuters" to "Tue, 15 Dec 2026 06:00:00 GMT"
                        )
                    )
                )
            } else {
                HttpFetchResult(404, "")
            }
        }
        val backend = FakeAiBackend { call ->
            assertTrue(call.enableSearchGrounding)
            AiModelResult(
                text = "Recent developments in Uganda include parliamentary budget debates and the East Africa trade summit in Kampala."
            )
        }

        val orchestrator = KchatAiOrchestrator(
            verifier = LiveWebVerifier(httpClient = http, clockMillis = { fixedNowMillis }),
            backend = backend,
            isTransientError = { false }
        )

        val reply = orchestrator.streamVerifiedReply(
            prompt = "What are the latest developments in Uganda?",
            historyPairs = emptyList(),
            memories = emptyList(),
            onChunk = {}
        )

        assertTrue(reply.contains("Daily Monitor"))
        assertTrue(reply.contains("Reuters"))
        assertTrue(reply.contains("https://www.reuters.com/world/africa/kampala-summit-2026"))
    }

    @Test
    fun `who is current president of Uganda strips fabricated citations while preserving verified grounding links`() = runTest {
        val http = FakeHttpClient { HttpFetchResult(0, "", "offline") }
        val backend = FakeAiBackend {
            AiModelResult(
                text = "Yoweri Museveni is the current president of Uganda according to [Invented Blog](https://fake-invented-news.example/uganda) and official records.",
                groundingSources = listOf(
                    VerifiedSource(
                        title = "statehouse.go.ug",
                        url = "https://www.statehouse.go.ug/president",
                        publisher = "statehouse.go.ug",
                        sourceKind = SourceKind.SEARCH_GROUNDING
                    )
                )
            )
        }

        val orchestrator = KchatAiOrchestrator(
            verifier = LiveWebVerifier(httpClient = http, clockMillis = { fixedNowMillis }),
            backend = backend,
            isTransientError = { false }
        )

        val reply = orchestrator.streamVerifiedReply(
            prompt = "Who is the current president of Uganda?",
            historyPairs = emptyList(),
            memories = emptyList(),
            onChunk = {}
        )

        assertFalse(reply.contains("https://fake-invented-news.example"))
        assertTrue(reply.contains("https://www.statehouse.go.ug/president"))
    }

    @Test
    fun `what happened today blocks ungrounded guesses when verification is unavailable`() = runTest {
        val http = FakeHttpClient { HttpFetchResult(0, "", "No internet") }
        val backend = FakeAiBackend {
            // Simulate an ungrounded model inventing today's news without any groundingChunks
            AiModelResult(
                text = "Today, December 15, a major fictional summit took place in Geneva.",
                groundingSources = emptyList()
            )
        }

        val orchestrator = KchatAiOrchestrator(
            verifier = LiveWebVerifier(httpClient = http, clockMillis = { fixedNowMillis }),
            backend = backend,
            isTransientError = { false }
        )

        val reply = orchestrator.streamVerifiedReply(
            prompt = "What happened today?",
            historyPairs = emptyList(),
            memories = emptyList(),
            onChunk = {}
        )

        assertFalse(reply.contains("fictional summit"))
        assertTrue(reply.contains("Unable to verify", ignoreCase = true))
        assertTrue(reply.contains("2026-12-15"))
    }

    private class TransientBackendException(message: String) : RuntimeException(message)

    @Test
    fun `fallback model never bypasses grounding or verification safeguards on primary failure`() = runTest {
        val http = FakeHttpClient { HttpFetchResult(0, "", "Offline") }
        val backend = FakeAiBackend { call ->
            if (call.modelName == KchatAiOrchestrator.PRIMARY_MODEL) {
                throw TransientBackendException("Primary timed out")
            }
            // Fallback model ALSO receives grounding=true, and if it still returns unverified claims without sources, guard blocks it!
            AiModelResult(
                text = "Yes, he is definitely alive and released a song yesterday.",
                groundingSources = emptyList()
            )
        }

        val orchestrator = KchatAiOrchestrator(
            verifier = LiveWebVerifier(httpClient = http, clockMillis = { fixedNowMillis }),
            backend = backend,
            isTransientError = { it is TransientBackendException }
        )

        val reply = orchestrator.streamVerifiedReply(
            prompt = "Is Jose Chameleone alive?",
            historyPairs = emptyList(),
            memories = emptyList(),
            onChunk = {}
        )

        assertEquals(2, backend.calls.size)
        assertEquals(KchatAiOrchestrator.PRIMARY_MODEL, backend.calls[0].modelName)
        assertEquals(KchatAiOrchestrator.FALLBACK_MODEL, backend.calls[1].modelName)
        assertTrue("Fallback must keep Search grounding enabled", backend.calls[1].enableSearchGrounding)
        assertTrue("Fallback must receive verification system prompt", backend.calls[1].systemPrompt.contains("STRICT FACTUAL ACCURACY"))
        assertFalse("Ungrounded fallback guess must be blocked", reply.contains("released a song yesterday"))
        assertTrue(reply.contains("Unable to verify current status", ignoreCase = true))
    }

    @Test
    fun `follow-up question in history still triggers live verification`() = runTest {
        val classification = TimeSensitiveQueryClassifier.classify(
            prompt = "Are you sure? What are the sources?",
            historyPairs = listOf(
                "user" to "Is Jose Chameleone alive?",
                "model" to "Checking recent reports..."
            )
        )
        assertTrue(classification.requiresLiveVerification)
        assertEquals(QueryVerificationType.ALIVE_OR_DECEASED, classification.type)
    }
}
