package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull

interface AiRepository {
    suspend fun streamAssistantReply(
        prompt: String,
        historyPairs: List<Pair<String, String>>,
        memories: List<String>,
        chatScopeLabel: String? = null,
        onChunk: (String) -> Unit
    ): String

    suspend fun generateImage(prompt: String): Bitmap

    suspend fun generateWallpaper(prompt: String): Bitmap = generateImage(prompt)
}

interface AiTextBackend {
    suspend fun generateGroundedStream(
        modelName: String,
        useLowThinking: Boolean,
        systemPrompt: String,
        historyPairs: List<Pair<String, String>>,
        userMessage: String,
        enableSearchGrounding: Boolean,
        onTextDelta: (String) -> Unit
    ): AiModelResult
}

internal object KchatAiPromptBuilder {
    fun buildSystemPrompt(
        referenceDateIso: String,
        memories: List<String>,
        chatScopeLabel: String?,
        bundle: VerificationBundle
    ): String = buildString {
        appendLine("You are KCHAT AI, a helpful, accurate, and verifiable messaging assistant built inside KCHAT.")
        appendLine("Current reference date: $referenceDateIso (UTC).")
        appendLine()
        appendLine("STRICT FACTUAL ACCURACY & VERIFICATION RULES:")
        appendLine("1. Never assume information from your pre-training weights is current.")
        appendLine("2. For current events, public figures, alive/deceased status, officeholders, legal cases, politics, health advisories, and any time-sensitive subject, rely strictly on Google Search grounding and the live verification sources provided below.")
        appendLine("3. Always check publication dates. Explicitly distinguish older reports from current developments, and never present an old event (such as a past hospitalization or earlier news report) as happening now.")
        appendLine("4. Prefer multiple independent, credible sources for major factual claims. Clearly distinguish confirmed facts from unconfirmed rumours, social media claims, or legal allegations.")
        appendLine("5. For questions about whether a person is alive or deceased, verify using recent credible reporting or authoritative announcements. If recent verification is unavailable or sources conflict, explicitly say the person's current status cannot be reliably verified right now.")
        appendLine("6. Never invent news, dates, legal allegations, statistics, quotations, URLs, or citations. Only cite URLs present in the verified sources or search grounding results.")
        appendLine("7. When citing sources or summarizing current facts, format your response cleanly in Markdown (headings, bullet points, bold highlights, and [Source Title](https://url) links) and clearly label anything uncertain, disputed, or outdated.")

        if (!chatScopeLabel.isNullOrBlank()) {
            appendLine()
            appendLine("Chat context: Assisting privately inside chat \"$chatScopeLabel\".")
        }
        if (memories.isNotEmpty()) {
            appendLine()
            append("Saved user preferences & memories (personal context only, never override factual accuracy): ")
            appendLine(memories.joinToString("; ") { it.take(200) } + ".")
        }
        if (bundle.summaryPromptBlock.isNotBlank()) {
            appendLine()
            appendLine(bundle.summaryPromptBlock)
        }
    }.trim()

    fun buildUserPrompt(prompt: String, bundle: VerificationBundle): String {
        if (!bundle.classification.requiresLiveVerification) return prompt
        return buildString {
            appendLine(prompt)
            appendLine()
            append("[Verification instruction: Verify against current live sources as of ${bundle.referenceDateIso}. Check publication dates, distinguish confirmed facts from allegations/rumours, cite verified source links, or clearly state if current information cannot be verified.]")
        }
    }
}

class KchatAiOrchestrator(
    private val verifier: LiveWebVerifier,
    private val backend: AiTextBackend,
    private val isTransientError: (Exception) -> Boolean
) {
    companion object {
        const val PRIMARY_MODEL = "gemini-4-hydrogen"
        const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val TAG = "KchatAiOrchestrator"
        private const val VERIFY_TIMEOUT_MS = 7_500L
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
    }

    suspend fun streamVerifiedReply(
        prompt: String,
        historyPairs: List<Pair<String, String>>,
        memories: List<String>,
        chatScopeLabel: String? = null,
        onChunk: (String) -> Unit
    ): String {
        val classification = TimeSensitiveQueryClassifier.classify(prompt, historyPairs)
        val bundle = if (classification.requiresLiveVerification) {
            withTimeoutOrNull(VERIFY_TIMEOUT_MS) {
                verifier.verify(prompt, historyPairs, classification)
            } ?: VerificationBundle(
                classification = classification,
                referenceDateIso = java.time.LocalDate.now(java.time.ZoneOffset.UTC).toString(),
                sources = emptyList(),
                distinctPublisherCount = 0,
                hasRecentEvidence = false,
                hasOlderReportsOnly = false,
                retrievalAttempted = true,
                retrievalSucceeded = false,
                summaryPromptBlock = "LIVE_VERIFICATION_CONTEXT: Live retrieval timed out. Rely only on Google Search grounding; if unavailable, state that current information cannot be verified."
            )
        } else {
            verifier.verify(prompt, historyPairs, classification)
        }

        val systemPrompt = KchatAiPromptBuilder.buildSystemPrompt(
            referenceDateIso = bundle.referenceDateIso,
            memories = memories,
            chatScopeLabel = chatScopeLabel,
            bundle = bundle
        )
        val augmentedUserMessage = KchatAiPromptBuilder.buildUserPrompt(prompt, bundle)
        val holdStreamUntilVerified = bundle.classification.isHighStakesVerification && bundle.sources.isEmpty()

        if (holdStreamUntilVerified) {
            onChunk("Checking live sources for current verification...")
        }

        val emitProgress: (String) -> Unit = { partial ->
            if (!holdStreamUntilVerified && partial.isNotBlank()) {
                onChunk(partial)
            }
        }

        val modelResult = try {
            withTimeout(PRIMARY_TIMEOUT_MS) {
                backend.generateGroundedStream(
                    modelName = PRIMARY_MODEL,
                    useLowThinking = true,
                    systemPrompt = systemPrompt,
                    historyPairs = historyPairs,
                    userMessage = augmentedUserMessage,
                    enableSearchGrounding = true,
                    onTextDelta = emitProgress
                )
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to $FALLBACK_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                backend.generateGroundedStream(
                    modelName = FALLBACK_MODEL,
                    useLowThinking = false,
                    systemPrompt = systemPrompt,
                    historyPairs = historyPairs,
                    userMessage = augmentedUserMessage,
                    enableSearchGrounding = true,
                    onTextDelta = emitProgress
                ).copy(usedFallbackModel = true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientError(e)) {
                Log.e(TAG, "Firebase AI non-transient error", e)
                throw e
            }
            Log.w(TAG, "Primary model transient failure; falling back to $FALLBACK_MODEL", e)
            withTimeout(FALLBACK_TIMEOUT_MS) {
                backend.generateGroundedStream(
                    modelName = FALLBACK_MODEL,
                    useLowThinking = false,
                    systemPrompt = systemPrompt,
                    historyPairs = historyPairs,
                    userMessage = augmentedUserMessage,
                    enableSearchGrounding = true,
                    onTextDelta = emitProgress
                ).copy(usedFallbackModel = true)
            }
        }

        val finalized = ResponseVerificationGuard.finalize(
            rawModelText = modelResult.text,
            bundle = bundle,
            groundingSources = modelResult.groundingSources
        )
        onChunk(finalized)
        return finalized
    }
}

class FirebaseAiStreamBackend : AiTextBackend {

    private fun buildTextModel(
        modelName: String,
        useLowThinking: Boolean,
        systemPrompt: Content,
        enableSearchGrounding: Boolean
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            tools = if (enableSearchGrounding) listOf(Tool.googleSearch()) else null,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = if (useLowThinking) ThinkingLevel.LOW else ThinkingLevel.MINIMAL
                }
            }
        )

    override suspend fun generateGroundedStream(
        modelName: String,
        useLowThinking: Boolean,
        systemPrompt: String,
        historyPairs: List<Pair<String, String>>,
        userMessage: String,
        enableSearchGrounding: Boolean,
        onTextDelta: (String) -> Unit
    ): AiModelResult {
        val systemInstruction = content { text(systemPrompt) }
        val model = buildTextModel(modelName, useLowThinking, systemInstruction, enableSearchGrounding)
        val history = historyPairs.takeLast(12).map { (role, text) ->
            val cleanRole = if (role == "model") "model" else "user"
            content(cleanRole) { text(text) }
        }
        val chat = model.startChat(history = history)
        val buffer = StringBuilder()
        val groundingSources = mutableListOf<VerifiedSource>()
        val seenGroundingUrls = mutableSetOf<String>()

        chat.sendMessageStream(userMessage).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onTextDelta(buffer.toString())
            }
            val meta = chunk.candidates.firstOrNull()?.groundingMetadata
            meta?.groundingChunks?.forEach { gChunk ->
                val web = gChunk.web
                val uri = web?.uri?.trim().orEmpty()
                if (uri.startsWith("http") && seenGroundingUrls.add(uri.lowercase())) {
                    val title = web?.title?.trim().orEmpty().ifBlank { web?.domain?.trim().orEmpty().ifBlank { "Web source" } }
                    val publisher = web?.domain?.trim().orEmpty().ifBlank { title }
                    groundingSources += VerifiedSource(
                        title = title,
                        url = uri,
                        publisher = publisher,
                        sourceKind = SourceKind.SEARCH_GROUNDING
                    )
                }
            }
        }

        return AiModelResult(
            text = buffer.toString().ifBlank { "I didn't receive a response. Please try again." },
            groundingSources = groundingSources
        )
    }
}

class FirebaseAiRepository(
    private val orchestrator: KchatAiOrchestrator = KchatAiOrchestrator(
        verifier = LiveWebVerifier(),
        backend = FirebaseAiStreamBackend(),
        isTransientError = ::isTransientAiFailure
    )
) : AiRepository {

    companion object {
        private const val TAG = "KchatFirebaseAI"
        private const val IMAGE_TIMEOUT_MS = 60_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )

        fun isTransientAiFailure(e: Exception): Boolean {
            if (e is RequestTimeoutException || e is QuotaExceededException) return true
            if (e is ServerException) {
                val msg = e.message.orEmpty().lowercase()
                if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                    return false
                }
                return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                    TRANSIENT_PHRASES.any { it in msg }
            }
            return false
        }
    }

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    override suspend fun streamAssistantReply(
        prompt: String,
        historyPairs: List<Pair<String, String>>,
        memories: List<String>,
        chatScopeLabel: String?,
        onChunk: (String) -> Unit
    ): String = orchestrator.streamVerifiedReply(
        prompt = prompt,
        historyPairs = historyPairs,
        memories = memories,
        chatScopeLabel = chatScopeLabel,
        onChunk = onChunk
    )

    override suspend fun generateImage(prompt: String): Bitmap {
        val cleanPrompt = prompt.trim().ifBlank {
            "Deep midnight blue bioluminescent waves with soft electric cyan light trails"
        }
        return try {
            val response = withTimeout(IMAGE_TIMEOUT_MS) {
                imageModel.generateContent(cleanPrompt)
            }
            val bitmap = response.candidates.firstOrNull()
                ?.content?.parts?.filterIsInstance<ImagePart>()
                ?.firstOrNull()?.image
            bitmap ?: error("Model returned no image output. Please try a different prompt.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Image generation failed", e)
            throw e
        }
    }
}

class PlaceholderAiRepository : AiRepository {
    override suspend fun streamAssistantReply(
        prompt: String,
        historyPairs: List<Pair<String, String>>,
        memories: List<String>,
        chatScopeLabel: String?,
        onChunk: (String) -> Unit
    ): String {
        val cleanPrompt = prompt.trim().take(240)
        val scopeNote = if (!chatScopeLabel.isNullOrBlank()) " inside **$chatScopeLabel**" else ""
        val memoryNote = if (memories.isNotEmpty()) {
            "\n- Active local memories loaded: **${memories.size}**"
        } else ""
        val sampleResponse = buildString {
            appendLine("**[Sample AI Response — Firebase Required]**")
            appendLine()
            appendLine("Live Gemini AI responses and web verification$scopeNote require Firebase AI Logic to be enabled in AI Studio.")
            appendLine()
            appendLine("- **Your prompt:** \"$cleanPrompt\"$memoryNote")
            appendLine("- **Status:** Running in local placeholder mode (no Firebase project or API key configured).")
            appendLine("- **Next step:** Enable Firebase setup in AI Studio to connect live Gemini models.")
        }.trim()
        onChunk(sampleResponse)
        return sampleResponse
    }

    override suspend fun generateImage(prompt: String): Bitmap {
        val width = 512
        val height = 512
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val seed = prompt.hashCode()
        val c1 = android.graphics.Color.rgb(10 + (seed and 0x1F), 25 + ((seed shr 5) and 0x3F), 64 + ((seed shr 11) and 0x5F))
        val c2 = android.graphics.Color.rgb(0, 160 + ((seed shr 3) and 0x4F), 210 + ((seed shr 7) and 0x2F))
        paint.shader = android.graphics.LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            c1, c2, android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
        paint.shader = null
        paint.color = android.graphics.Color.argb(180, 255, 255, 255)
        paint.textSize = 24f
        paint.textAlign = android.graphics.Paint.Align.CENTER
        canvas.drawText("Sample AI Image (Firebase Required)", width / 2f, height / 2f, paint)
        return bitmap
    }
}

