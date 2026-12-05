package com.example.data.repository

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject

private const val TAG = "SmartAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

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
    "deadline exceeded"
)

data class SmartRepliesResult(
    val replies: List<String>
)

data class SafetyCheckResult(
    val riskLevel: String, // "SAFE", "CAUTION", "HIGH_RISK"
    val explanation: String
)

/**
 * Consent-gated Firebase AI Logic repository for ConnectSphere smart messaging tools.
 * Uses gemini-4-hydrogen (ThinkingLevel.LOW) with automatic failover to
 * gemini-3.5-flash-lite (ThinkingLevel.MINIMAL) and split timeouts.
 */
class SmartAiRepository {

    private val smartRepliesSchema = Schema.obj(
        properties = mapOf(
            "replies" to Schema.array(
                items = Schema.string(description = "Short, natural reply suggestion"),
                description = "Exactly 3 concise, contextually relevant reply options"
            )
        )
    )

    private val safetyCheckSchema = Schema.obj(
        properties = mapOf(
            "riskLevel" to Schema.enumeration(
                values = listOf("SAFE", "CAUTION", "HIGH_RISK"),
                description = "Phishing/scam/suspicious link risk classification"
            ),
            "explanation" to Schema.string(description = "Brief 1-2 sentence safety explanation")
        )
    )

    private val primaryTextModel by lazy {
        createTextModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }

    private val fallbackTextModel by lazy {
        createTextModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryRepliesModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, smartRepliesSchema)
    }

    private val fallbackRepliesModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, smartRepliesSchema)
    }

    private val primarySafetyModel by lazy {
        createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, safetyCheckSchema)
    }

    private val fallbackSafetyModel by lazy {
        createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, safetyCheckSchema)
    }

    private fun createTextModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = content {
                text(
                    "You are Adda's concise privacy-respecting writing and translation helper. " +
                        "Respond directly with only the requested text, without markdown fences or preamble."
                )
            },
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; failing over to flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary AI model hit transient error; failing over", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateSmartReplies(recentMessages: List<String>): Result<SmartRepliesResult> {
        if (recentMessages.isEmpty()) return Result.success(SmartRepliesResult(emptyList()))
        val prompt = buildString {
            appendLine("Suggest 3 natural, short reply options (under 10 words each) for this chat snippet:")
            recentMessages.takeLast(6).forEach { appendLine("- $it") }
        }
        return try {
            val jsonStr = runWithFallback(primaryRepliesModel, fallbackRepliesModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty response."))
            }
            val json = JSONObject(jsonStr)
            val arr = json.getJSONArray("replies")
            val list = (0 until arr.length()).map { arr.getString(it) }.filter { it.isNotBlank() }.take(3)
            Result.success(SmartRepliesResult(list))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Smart replies timed out", e)
            Result.failure(Exception("Smart replies timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Smart replies failed", e)
            Result.failure(e)
        }
    }

    suspend fun rewriteOrCorrect(draft: String, tone: String): Result<String> {
        val prompt = "Fix grammar and spelling, and rewrite the following chat message in a $tone tone. Return ONLY the improved message:\n\n$draft"
        return streamTextPrompt(prompt)
    }

    suspend fun translateMessage(text: String, targetLanguage: String): Result<String> {
        val prompt = "Translate the following message accurately into $targetLanguage (preserve meaning and tone). Return ONLY the translated text:\n\n$text"
        return streamTextPrompt(prompt)
    }

    suspend fun summarizeConversation(messages: List<String>): Result<String> {
        val transcript = messages.takeLast(25).joinToString("\n")
        val prompt = "Summarize the key points, decisions, and action items from this conversation in 3-4 concise bullet points:\n\n$transcript"
        return streamTextPrompt(prompt)
    }

    suspend fun analyzeMessageSafety(text: String): Result<SafetyCheckResult> {
        val prompt = "Analyze this message for phishing, social engineering, scams, or suspicious links:\n\n$text"
        return try {
            val jsonStr = runWithFallback(primarySafetyModel, fallbackSafetyModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    sb.append(chunk.text.orEmpty())
                }
                sb.toString()
            }
            if (jsonStr.isBlank()) {
                return Result.failure(IllegalStateException("Empty safety analysis response."))
            }
            val obj = JSONObject(jsonStr)
            Result.success(
                SafetyCheckResult(
                    riskLevel = obj.optString("riskLevel", "CAUTION"),
                    explanation = obj.optString("explanation", "Review carefully before clicking links.")
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Safety check timed out", e)
            Result.failure(Exception("Safety analysis timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Safety check failed", e)
            Result.failure(e)
        }
    }

    private suspend fun streamTextPrompt(prompt: String): Result<String> {
        return try {
            val result = runWithFallback(primaryTextModel, fallbackTextModel) { model ->
                val sb = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) sb.append(delta)
                }
                sb.toString().trim()
            }
            if (result.isBlank()) {
                Result.failure(IllegalStateException("AI returned an empty response."))
            } else {
                Result.success(result)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI generation timed out", e)
            Result.failure(Exception("AI request timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI generation failed", e)
            Result.failure(e)
        }
    }
}
