package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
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

private const val TAG = "GeminiAiRepository"
private const val PRIMARY_TIMEOUT_MS = 28_000L
private const val FALLBACK_TIMEOUT_MS = 32_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiStreamUpdate(
    val text: String,
    val sources: List<GroundingSource> = emptyList(),
    val modelUsed: String = ""
)

class GeminiAiRepository {

    // Google Search Grounding model: gemini-helium with Google Search tool
    private val searchModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-helium",
            tools = listOf(Tool.googleSearch()),
            systemInstruction = content {
                text(
                    "You are the Masters Education research assistant. Provide accurate, up-to-date, " +
                        "well-structured educational answers grounded in current web search results. " +
                        "Keep explanations crisp, helpful, and appropriate for school administrators, " +
                        "teachers, students, and parents."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.LOW
                }
            }
        )
    }

    // High Thinking model: gemini-4-carbon with ThinkingLevel.HIGH and NO maxOutputTokens
    private val deepThinkingModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-carbon",
            systemInstruction = content {
                text(
                    "You are the Masters Education senior academic strategist and tutor. Think deeply " +
                        "and carefully step-by-step to solve complex problems, design comprehensive lesson " +
                        "plans, craft policy analyses, and give clear, inspiring explanations tailored to " +
                        "the user's role."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.HIGH
                }
            }
        )
    }

    // Fast automatic failover for transient errors (429 / 503 / timeout) only
    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            systemInstruction = content {
                text(
                    "You are the Masters Education assistant. Give clear, concise, practical " +
                        "educational answers tailored to the user's school role."
                )
            },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig {
                    thinkingLevel = ThinkingLevel.MINIMAL
                }
            }
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_REGEX.containsMatchIn(message) ||
                TRANSIENT_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    suspend fun streamSearchGrounded(
        role: UserRole,
        query: String,
        onUpdate: (AiStreamUpdate) -> Unit
    ): Result<AiStreamUpdate> {
        val rolePrompt = "Role context: ${role.displayName} (${role.tagline}).\nQuestion: $query"
        return executeWithFailover(
            primary = searchModel,
            primaryLabel = "gemini-helium • Search",
            fallback = fallbackModel,
            fallbackLabel = "gemini-3.5-flash-lite • Fallback",
            prompt = rolePrompt,
            onUpdate = onUpdate
        )
    }

    suspend fun streamDeepThinking(
        role: UserRole,
        query: String,
        onUpdate: (AiStreamUpdate) -> Unit
    ): Result<AiStreamUpdate> {
        val rolePrompt = "Role context: ${role.displayName} (${role.tagline}).\nComplex Query: $query"
        return executeWithFailover(
            primary = deepThinkingModel,
            primaryLabel = "gemini-4-carbon • High Think",
            fallback = fallbackModel,
            fallbackLabel = "gemini-3.5-flash-lite • Fallback",
            prompt = rolePrompt,
            onUpdate = onUpdate
        )
    }

    private suspend fun executeWithFailover(
        primary: GenerativeModel,
        primaryLabel: String,
        fallback: GenerativeModel,
        fallbackLabel: String,
        prompt: String,
        onUpdate: (AiStreamUpdate) -> Unit
    ): Result<AiStreamUpdate> {
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) {
                collectStream(primary, primaryLabel, prompt, onUpdate)
            }
            return if (result.text.isNotBlank()) {
                Result.success(result)
            } else {
                Result.failure(IllegalStateException("Model returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "$primaryLabel timed out; trying fallback", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                Log.e(TAG, "$primaryLabel failed (non-transient)", e)
                return Result.failure(e)
            }
            Log.w(TAG, "$primaryLabel hit transient failure; trying fallback", e)
        }

        return try {
            val fallbackResult = withTimeout(FALLBACK_TIMEOUT_MS) {
                collectStream(fallback, fallbackLabel, prompt, onUpdate)
            }
            if (fallbackResult.text.isNotBlank()) {
                Result.success(fallbackResult)
            } else {
                Result.failure(IllegalStateException("Fallback model returned an empty response."))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Fallback model timed out", e)
            Result.failure(IllegalStateException("Request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Fallback model failed", e)
            Result.failure(e)
        }
    }

    private suspend fun collectStream(
        model: GenerativeModel,
        modelLabel: String,
        prompt: String,
        onUpdate: (AiStreamUpdate) -> Unit
    ): AiStreamUpdate {
        val textBuffer = StringBuilder()
        val sourcesMap = linkedMapOf<String, GroundingSource>()

        model.generateContentStream(prompt).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                textBuffer.append(delta)
            }
            // Extract Google Search grounding web sources when present
            chunk.candidates.forEach { candidate ->
                val chunks = candidate.groundingMetadata?.groundingChunks.orEmpty()
                chunks.forEach { groundingChunk ->
                    val web = groundingChunk.web
                    val uri = web?.uri
                    val title = web?.title
                    if (!uri.isNullOrBlank()) {
                        sourcesMap[uri] = GroundingSource(
                            title = title?.takeIf { it.isNotBlank() } ?: uri,
                            url = uri
                        )
                    }
                }
            }
            if (textBuffer.isNotEmpty()) {
                onUpdate(
                    AiStreamUpdate(
                        text = textBuffer.toString(),
                        sources = sourcesMap.values.toList(),
                        modelUsed = modelLabel
                    )
                )
            }
        }

        return AiStreamUpdate(
            text = textBuffer.toString(),
            sources = sourcesMap.values.toList(),
            modelUsed = modelLabel
        )
    }
}
