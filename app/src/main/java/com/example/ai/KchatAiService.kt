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
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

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

class FirebaseAiRepository : AiRepository {

    companion object {
        private const val TAG = "KchatFirebaseAI"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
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
    }

    private fun buildTextModel(modelName: String, level: ThinkingLevel, systemPrompt: Content): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val imageModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-nano-banana-2.1",
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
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

    override suspend fun streamAssistantReply(
        prompt: String,
        historyPairs: List<Pair<String, String>>,
        memories: List<String>,
        chatScopeLabel: String?,
        onChunk: (String) -> Unit
    ): String {
        val systemText = buildString {
            append("You are KCHAT AI, a helpful, concise, friendly messaging assistant built inside KCHAT.")
            if (!chatScopeLabel.isNullOrBlank()) {
                append(" Context: assisting privately inside chat \"$chatScopeLabel\".")
            }
            if (memories.isNotEmpty()) {
                append(" User preferences & memories: ")
                append(memories.joinToString("; ") { it.take(200) })
                append(".")
            }
        }
        val systemInstruction = content { text(systemText) }
        val primaryModel = buildTextModel("gemini-4-hydrogen", ThinkingLevel.LOW, systemInstruction)
        val fallbackModel = buildTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, systemInstruction)

        val history = historyPairs.takeLast(12).map { (role, text) ->
            val cleanRole = if (role == "model") "model" else "user"
            content(cleanRole) { text(text) }
        }

        suspend fun runStream(model: GenerativeModel): String {
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onChunk(buffer.toString())
                }
            }
            return buffer.toString().ifBlank { "I didn't receive a response. Please try again." }
        }

        return try {
            withTimeout(PRIMARY_TIMEOUT_MS) { runStream(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallbackModel) }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "Firebase AI non-transient error", e)
                throw e
            }
            Log.w(TAG, "Primary model transient failure; falling back to gemini-3.5-flash-lite", e)
            withTimeout(FALLBACK_TIMEOUT_MS) { runStream(fallbackModel) }
        }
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
