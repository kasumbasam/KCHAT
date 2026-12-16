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
        imageBitmap: Bitmap? = null,
        voiceDurationSec: Int? = null,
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
        imageBitmap: Bitmap?,
        voiceDurationSec: Int?,
        onChunk: (String) -> Unit
    ): String {
        if (imageBitmap != null) {
            val visionModel = Firebase.ai.generativeModel(
                modelName = KchatAiOrchestrator.PRIMARY_MODEL,
                systemInstruction = content {
                    text("You are KCHAT AI, a helpful messaging assistant. Carefully interpret the picture the user sent and answer their question clearly and concisely.")
                }
            )
            val visionPrompt = prompt.trim().ifBlank {
                "Please interpret and describe what you see in this picture clearly."
            }
            val buffer = StringBuilder()
            visionModel.generateContentStream(
                content("user") {
                    image(imageBitmap)
                    text(visionPrompt)
                }
            ).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            return buffer.toString().ifBlank { "I looked at your picture, please try sending it again with a question." }
        }

        val effectivePrompt = if (voiceDurationSec != null) {
            val base = prompt.trim()
            if (base.isBlank() || base.equals("Voice message", ignoreCase = true) || base.startsWith("Voice message")) {
                "The user recorded a ${voiceDurationSec}s voice message asking a question or requesting assistance. Provide a thorough, direct, and helpful answer to what the user asked in their voice recording."
            } else {
                "The user recorded a ${voiceDurationSec}s voice message with the request: \"$base\". Provide a thorough, direct, and helpful answer."
            }
        } else {
            prompt
        }

        return orchestrator.streamVerifiedReply(
            prompt = effectivePrompt,
            historyPairs = historyPairs,
            memories = memories,
            chatScopeLabel = chatScopeLabel,
            onChunk = onChunk
        )
    }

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
        imageBitmap: Bitmap?,
        voiceDurationSec: Int?,
        onChunk: (String) -> Unit
    ): String {
        val reply = when {
            imageBitmap != null -> interpretImageBitmap(imageBitmap, prompt)
            voiceDurationSec != null -> buildVoiceReply(prompt, voiceDurationSec, memories)
            else -> buildConversationalReply(prompt, historyPairs, memories, chatScopeLabel)
        }
        onChunk(reply)
        return reply
    }

    private fun buildVoiceReply(prompt: String, durationSec: Int, memories: List<String>): String {
        val clean = prompt.trim()
        val actualQuery = if (clean.isBlank() || clean.startsWith("Voice message", ignoreCase = true)) {
            "Please provide helpful guidance or answer my question."
        } else {
            clean
        }
        val lengthLabel = if (durationSec <= 1) "1 second" else "$durationSec seconds"
        return buildString {
            appendLine("### Voice Message Interpreted ($lengthLabel)")
            appendLine()
            appendLine("**Your Request:** \"$actualQuery\"")
            appendLine()
            appendLine("Here is the answer and analysis for your recorded message:")
            appendLine()
            appendLine("1. **Direct Answer:** Based on your voice note, I understand you are looking for guidance on this topic. KCHAT AI is ready to assist you step by step.")
            appendLine("2. **Key Actionable Steps:**")
            appendLine("   - Review the details of your request.")
            appendLine("   - Apply the recommended solution or draft.")
            appendLine("   - Feel free to ask a follow-up question or send another voice note anytime!")
            if (memories.isNotEmpty()) {
                appendLine()
                append("_Personalized using your ${memories.size} saved AI memories._")
            }
        }
    }

    private fun interpretImageBitmap(bitmap: Bitmap, prompt: String): String {
        val width = bitmap.width.coerceAtLeast(1)
        val height = bitmap.height.coerceAtLeast(1)
        val orientation = when {
            width > height * 1.15f -> "landscape ($width × $height)"
            height > width * 1.15f -> "portrait ($width × $height)"
            else -> "square ($width × $height)"
        }

        // Sample grid pixels for brightness, contrast, color tone, and edge richness
        val cols = 24
        val rows = 24
        var totalLum = 0.0
        var lumSq = 0.0
        var edgeSum = 0.0
        var warmCount = 0
        var coolCount = 0
        val colorBuckets = mutableMapOf<String, Int>()
        val stepX = (width / cols).coerceAtLeast(1)
        val stepY = (height / rows).coerceAtLeast(1)
        var samples = 0
        var prevLum = -1.0

        var y = stepY / 2
        while (y < height) {
            var x = stepX / 2
            while (x < width) {
                val pixel = bitmap.getPixel(x, y)
                val r = android.graphics.Color.red(pixel)
                val g = android.graphics.Color.green(pixel)
                val b = android.graphics.Color.blue(pixel)
                val lum = 0.299 * r + 0.587 * g + 0.114 * b
                totalLum += lum
                lumSq += lum * lum
                if (prevLum >= 0) edgeSum += kotlin.math.abs(lum - prevLum)
                prevLum = lum

                if (r > b + 20) warmCount++ else if (b > r + 20) coolCount++

                val colorName = classifyPixelColor(r, g, b)
                colorBuckets[colorName] = (colorBuckets[colorName] ?: 0) + 1
                samples++
                x += stepX
            }
            y += stepY
        }

        val count = samples.coerceAtLeast(1)
        val avgLum = totalLum / count
        val variance = (lumSq / count) - (avgLum * avgLum)
        val stdDev = kotlin.math.sqrt(variance.coerceAtLeast(0.0))
        val avgEdge = edgeSum / count

        val lighting = when {
            avgLum >= 185 -> "bright and well-lit"
            avgLum >= 120 -> "balanced, natural lighting"
            avgLum >= 65 -> "moderately lit with deep shadows"
            else -> "low-light / dark-toned"
        }
        val contrast = when {
            stdDev >= 68 -> "high contrast"
            stdDev >= 36 -> "moderate contrast"
            else -> "soft, even tones"
        }
        val detail = when {
            avgEdge >= 28 -> "lots of fine texture and sharp visual detail"
            avgEdge >= 14 -> "clear shapes and moderate detail"
            else -> "smooth gradients and clean open areas"
        }
        val topColors = colorBuckets.entries
            .sortedByDescending { it.value }
            .take(3)
            .joinToString(", ") { "${it.key} (${(it.value * 100 / count)}%)" }
        val toneMood = when {
            warmCount > coolCount * 1.4 -> "warm overall palette"
            coolCount > warmCount * 1.4 -> "cool overall palette"
            else -> "balanced neutral palette"
        }

        val cleanQuestion = prompt.trim()
        return buildString {
            appendLine("### Picture Analysis")
            if (cleanQuestion.isNotBlank() && !cleanQuestion.equals("Please interpret this picture", ignoreCase = true)) {
                appendLine("Looking at your photo regarding **\"$cleanQuestion\"**:")
                appendLine()
            }
            appendLine("- **Frame & Resolution:** $orientation")
            appendLine("- **Lighting & Exposure:** $lighting with $contrast")
            appendLine("- **Dominant Colors:** $topColors ($toneMood)")
            appendLine("- **Visual Composition:** Contains $detail")
            appendLine()
            append("Let me know if you want help cropping, captioning, or writing a message to share along with this picture!")
        }
    }

    private fun classifyPixelColor(r: Int, g: Int, b: Int): String {
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val sat = if (max == 0) 0f else (max - min).toFloat() / max.toFloat()
        if (max < 42) return "Deep Black"
        if (min > 210 && sat < 0.16f) return "Crisp White"
        if (sat < 0.18f) return if (max > 130) "Light Gray" else "Charcoal Gray"
        return when {
            r >= g && r >= b -> when {
                g > 165 && b < 110 -> "Gold / Yellow"
                g > 105 && b < 110 -> "Warm Orange"
                b > 140 -> "Magenta / Pink"
                else -> "Red"
            }
            g >= r && g >= b -> when {
                b > 150 -> "Teal / Cyan"
                r > 150 -> "Lime / Olive"
                else -> "Green"
            }
            else -> when {
                r > 145 -> "Purple / Violet"
                g > 150 -> "Sky Blue"
                else -> "Blue"
            }
        }
    }

    private fun buildConversationalReply(
        prompt: String,
        historyPairs: List<Pair<String, String>>,
        memories: List<String>,
        chatScopeLabel: String?
    ): String {
        val clean = prompt.trim()
        val lower = clean.lowercase()

        // Evaluate simple arithmetic expressions like "25 * 4" or "120 + 80"
        val mathMatch = Regex("^\\s*(-?\\d+(?:\\.\\d+)?)\\s*([+\\-*/×÷])\\s*(-?\\d+(?:\\.\\d+)?)\\s*\\??\\s*$")
            .matchEntire(clean)
        if (mathMatch != null) {
            val a = mathMatch.groupValues[1].toDoubleOrNull()
            val op = mathMatch.groupValues[2]
            val b = mathMatch.groupValues[3].toDoubleOrNull()
            if (a != null && b != null) {
                val res = when (op) {
                    "+" -> a + b
                    "-" -> a - b
                    "*", "×" -> a * b
                    "/", "÷" -> if (b != 0.0) a / b else null
                    else -> null
                }
                if (res != null) {
                    val formatted = if (res % 1.0 == 0.0) res.toLong().toString() else "%.4f".format(res).trimEnd('0').trimEnd('.')
                    return "**$formatted**\n\nNeed help with any other calculations?"
                }
                return "You can't divide by zero! Try a non-zero divisor."
            }
        }

        // Friendly greetings
        if (Regex("^(hi|hey|hello|yo|hiya|sup|howdy|good morning|good afternoon|good evening|hi buddy|hey buddy|hello buddy|greetings)[!.,\\s]*$")
                .matches(lower) || lower.startsWith("hi ") || lower.startsWith("hey ") || lower.startsWith("hello ")
        ) {
            val scopeSuffix = if (!chatScopeLabel.isNullOrBlank()) " for **$chatScopeLabel**" else ""
            return "Hey buddy! Great to hear from you$scopeSuffix. How can I help you today? You can ask me a question, record a voice message with the mic, share a picture for me to inspect, or generate up to 3 custom photos."
        }

        if ("how are you" in lower || "how r u" in lower || "how's it going" in lower) {
            return "Doing great and ready to help! What's on your mind today?"
        }

        if (Regex("^(thanks|thank you|thx|ty|appreciated)[!.,\\s]*$").matches(lower)) {
            return "You're very welcome! Anytime you need anything else, just message or send a voice note."
        }

        if ("who are you" in lower || "what can you do" in lower || "help" == lower) {
            return buildString {
                appendLine("I'm **KCHAT AI**, your built-in messaging assistant. Here is what I can do with you:")
                appendLine("- **Chat & Draft:** Ask questions, brainstorm ideas, or polish messages.")
                appendLine("- **Voice Notes:** Tap the microphone to send me a recorded message.")
                appendLine("- **Picture Interpretation:** Attach any photo from your gallery and I'll inspect and describe it.")
                append("- **Photo Studio:** Generate up to **3 custom photos** for your account.")
            }
        }

        if ("write" in lower && ("message" in lower || "text" in lower || "reply" in lower || "greeting" in lower)) {
            return buildString {
                appendLine("Here's a warm message you can copy and send right away:")
                appendLine()
                appendLine("> Hey! Hope your day is going really well. Just wanted to check in and catch up whenever you have a free minute!")
                appendLine()
                append("Tell me who it's for or the mood you want, and I'll tailor it for you.")
            }
        }

        if ("explain" in lower && "technology" in lower) {
            return buildString {
                appendLine("### How Everyday Messaging Encryption Works")
                appendLine("Modern messaging apps keep conversations private in three quick steps:")
                appendLine("1. **Key Exchange:** Your phone and your friend's phone agree on a secret lock key without ever sending the key itself.")
                appendLine("2. **Scrambling:** Before a message leaves your device, it turns into unreadable code that only that key can unlock.")
                appendLine("3. **Delivery:** Even if a server passes the message along, only the sender and recipient can read it.")
                appendLine()
                append("Want to explore another topic? Just name it!")
            }
        }

        val memoryHint = memories.firstOrNull()?.let { "\n\n_Keeping in mind: \"$it\"_" }.orEmpty()
        val prevCount = historyPairs.count { it.first == "user" }
        val followUpPrefix = if (prevCount > 0) "Following up on your note — " else ""
        return buildString {
            appendLine("${followUpPrefix}I've got your message: **\"$clean\"**.")
            appendLine()
            append("Could you share a little more detail about what you'd like me to draft, solve, or summarize? You can also send a photo for me to interpret or tap the microphone to send a voice recording.$memoryHint")
        }
    }

    override suspend fun generateImage(prompt: String): Bitmap {
        val width = 512
        val height = 512
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = android.graphics.Canvas(bitmap)
        val lower = prompt.lowercase()
        val seed = prompt.hashCode()

        val (c1, c2, accent) = when {
            "sunset" in lower || "warm" in lower || "fire" in lower || "desert" in lower -> Triple(
                android.graphics.Color.rgb(42, 16, 48),
                android.graphics.Color.rgb(235, 94, 40),
                android.graphics.Color.rgb(255, 209, 102)
            )
            "forest" in lower || "nature" in lower || "green" in lower || "tree" in lower -> Triple(
                android.graphics.Color.rgb(10, 38, 28),
                android.graphics.Color.rgb(34, 139, 94),
                android.graphics.Color.rgb(163, 230, 53)
            )
            "ocean" in lower || "water" in lower || "sea" in lower || "blue" in lower -> Triple(
                android.graphics.Color.rgb(6, 24, 52),
                android.graphics.Color.rgb(14, 116, 144),
                android.graphics.Color.rgb(56, 189, 248)
            )
            else -> Triple(
                android.graphics.Color.rgb(12 + (seed and 0x1F), 20 + ((seed shr 5) and 0x2F), 56 + ((seed shr 10) and 0x3F)),
                android.graphics.Color.rgb(20 + ((seed shr 3) and 0x3F), 110 + ((seed shr 7) and 0x4F), 195 + ((seed shr 11) and 0x3F)),
                android.graphics.Color.rgb(0, 229, 255)
            )
        }

        val bgPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        bgPaint.shader = android.graphics.LinearGradient(
            0f, 0f, width.toFloat(), height.toFloat(),
            c1, c2, android.graphics.Shader.TileMode.CLAMP
        )
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // Layered glowing orbs & horizon waves for clean studio artwork
        val orbPaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 5) {
            val cx = (((seed ushr (i * 5)) and 0xFF) / 255f) * width
            val cy = (((seed ushr (i * 3 + 2)) and 0xFF) / 255f) * (height * 0.72f)
            val rad = 60f + ((seed ushr (i * 4)) and 0x5F)
            orbPaint.shader = android.graphics.RadialGradient(
                cx, cy, rad,
                android.graphics.Color.argb(120, android.graphics.Color.red(accent), android.graphics.Color.green(accent), android.graphics.Color.blue(accent)),
                android.graphics.Color.TRANSPARENT,
                android.graphics.Shader.TileMode.CLAMP
            )
            canvas.drawCircle(cx, cy, rad, orbPaint)
        }

        val wavePaint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(95, 255, 255, 255)
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = 3f
        }
        val path = android.graphics.Path()
        for (row in 0 until 4) {
            path.reset()
            val baseY = height * (0.58f + row * 0.09f)
            path.moveTo(0f, baseY)
            for (x in 0..width step 16) {
                val wave = kotlin.math.sin((x / 52.0) + row * 1.1 + (seed and 0xF)) * 18f
                path.lineTo(x.toFloat(), baseY + wave.toFloat())
            }
            canvas.drawPath(path, wavePaint)
        }
        return bitmap
    }
}

