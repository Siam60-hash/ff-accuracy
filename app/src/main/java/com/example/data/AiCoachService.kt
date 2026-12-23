package com.example.data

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

private const val TAG = "AiCoachService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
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

data class CoachAnalysisResult(
    val focusArea: String,
    val summary: String,
    val weaknesses: List<String>,
    val trainingPlan: List<String>,
    val actionableTips: List<String>,
    val inputSnapshot: String
)

class AiCoachService {

    private val coachSchema = Schema.obj(
        properties = mapOf(
            "focusArea" to Schema.string(description = "Primary 2-4 word training focus area"),
            "summary" to Schema.string(description = "Honest 2-3 sentence performance diagnosis strictly based on the provided player-entered and app-tracked stats"),
            "weaknesses" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 concrete weaknesses identified from the numbers"
            ),
            "trainingPlan" to Schema.array(
                items = Schema.string(),
                description = "4 to 6 structured drill steps with durations and rep targets"
            ),
            "actionableTips" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 specific Free Fire tactical and mechanical adjustments"
            )
        )
    )

    private val coachSystemInstruction = content {
        text(
            """
            You are FF_PRO AI Coach, a candid Free Fire esports performance analyst.
            Analyze ONLY the player-entered statistics and in-app aim-trainer/scrim telemetry provided in the prompt.
            NEVER pretend to have access to live Free Fire gameplay, replay files, servers, hidden MMR, or automatic in-game sensitivity modifiers.
            Never invent fake numbers or claim data wasn't provided — if a metric is missing, note it clearly and advise tracking it.
            Give crisp, practical, pro-level coaching tailored to the player's role, rank, device specs, and stats.
            """.trimIndent()
        )
    }

    private fun coachConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = coachSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = coachConfig(ThinkingLevel.LOW),
            systemInstruction = coachSystemInstruction
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = coachConfig(ThinkingLevel.MINIMAL),
            systemInstruction = coachSystemInstruction
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun analyzePlayerStats(
        statsPrompt: String,
        inputSnapshot: String
    ): CoachAnalysisResult {
        val jsonString = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(statsPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }
        if (jsonString.isBlank()) {
            throw IllegalStateException("AI Coach returned an empty response.")
        }
        val json = JSONObject(jsonString)
        val weaknessesArr = json.optJSONArray("weaknesses")
        val planArr = json.optJSONArray("trainingPlan")
        val tipsArr = json.optJSONArray("actionableTips")

        return CoachAnalysisResult(
            focusArea = json.optString("focusArea", "Aim Consistency").take(80),
            summary = json.optString("summary", "").take(1200),
            weaknesses = weaknessesArr?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
            }.orEmpty(),
            trainingPlan = planArr?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
            }.orEmpty(),
            actionableTips = tipsArr?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
            }.orEmpty(),
            inputSnapshot = inputSnapshot.take(1000)
        )
    }
}
