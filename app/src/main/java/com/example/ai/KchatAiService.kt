package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.asImageOrNull
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout

class KchatAiService {

    companion object {
        private const val TAG = "KchatAiService"
        private const val PRIMARY_MODEL = "gemini-4-hydrogen"
        private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
        private const val IMAGE_MODEL = "gemini-nano-banana-2.1"
    }

    private fun buildSystemPrompt(memories: List<String>, chatScopeLabel: String?): String {
        val memBlock = if (memories.isNotEmpty()) {
            "\nSaved user preferences & memories:\n" + memories.joinToString("\n") { "- $it" }
        } else ""
        val scopeNote = if (!chatScopeLabel.isNullOrBlank()) {
            "\nCurrent context: Private @KCHAT AI helper inside chat '$chatScopeLabel'. Keep replies concise, helpful, and directly usable."
        } else {
            "\nYou are KCHAT AI, a fast, thoughtful assistant built into the KCHAT messaging app. Be clear, warm, and concise."
        }
        return "You are KCHAT AI.$scopeNote$memBlock"
    }

    private fun primaryModel(systemPrompt: String): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = PRIMARY_MODEL,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )

    private fun fallbackModel(systemPrompt: String): GenerativeModel =
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = FALLBACK_MODEL,
            systemInstruction = content { text(systemPrompt) },
            generationConfig = generationConfig {
                temperature = 0.7f
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )

    private val wallpaperModel: GenerativeModel by lazy {
        Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = IMAGE_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private suspend fun <T> runWithFallback(
        primaryBlock: suspend () -> T,
        fallbackBlock: suspend () -> T
    ): T {
        return try {
            withTimeout(25_000L) { primaryBlock() }
        } catch (e: TimeoutCancellationException) {
            Log.w(TAG, "Primary model timed out, switching to fallback", e)
            withTimeout(35_000L) { fallbackBlock() }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            val msg = e.message.orEmpty()
            val retryable = msg.contains("429") || msg.contains("503") || msg.contains("504") ||
                msg.contains("UNAVAILABLE", ignoreCase = true) ||
                msg.contains("RESOURCE_EXHAUSTED", ignoreCase = true) ||
                msg.contains("quota", ignoreCase = true) ||
                msg.contains("overloaded", ignoreCase = true)
            if (retryable) {
                Log.w(TAG, "Primary model failed with retryable error ($msg), switching to fallback", e)
                withTimeout(35_000L) { fallbackBlock() }
            } else {
                throw e
            }
        }
    }

    suspend fun streamAssistantReply(
        prompt: String,
        historyPairs: List<Pair<String, String>>,
        memories: List<String>,
        chatScopeLabel: String? = null,
        onChunk: (String) -> Unit
    ): String {
        val sys = buildSystemPrompt(memories, chatScopeLabel)
        val inputHistory = historyPairs.takeLast(12).map { (role, text) ->
            content(role = if (role == "model") "model" else "user") {
                text(text)
            }
        }

        suspend fun executeStream(model: GenerativeModel): String {
            val chat = model.startChat(history = inputHistory)
            val sb = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val part = chunk.text
                if (!part.isNullOrEmpty()) {
                    sb.append(part)
                    onChunk(sb.toString())
                }
            }
            val finalStr = sb.toString().trim()
            if (finalStr.isEmpty()) {
                val single = chat.sendMessage(prompt).text.orEmpty().trim()
                if (single.isNotEmpty()) {
                    onChunk(single)
                    return single
                }
                throw IllegalStateException("Empty response from KCHAT AI.")
            }
            return finalStr
        }

        return runWithFallback(
            primaryBlock = { executeStream(primaryModel(sys)) },
            fallbackBlock = { executeStream(fallbackModel(sys)) }
        )
    }

    suspend fun generateWallpaper(prompt: String): Bitmap {
        val cleanPrompt = prompt.trim().ifBlank { "Deep obsidian and cyan aurora abstract art" }
        val fullPrompt = "Seamless dark-friendly mobile chat wallpaper background, atmospheric, clean composition, no text or watermarks: $cleanPrompt"
        val response = withTimeout(60_000L) {
            wallpaperModel.generateContent(fullPrompt)
        }
        val bitmap = response.candidates.firstOrNull()
            ?.content?.parts?.firstNotNullOfOrNull { it.asImageOrNull() }
            ?: throw IllegalStateException("No wallpaper image returned by AI.")
        return bitmap
    }
}
