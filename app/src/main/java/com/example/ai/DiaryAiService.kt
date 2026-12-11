package com.example.ai

import android.util.Log
import com.example.data.JournalEntry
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "DiaryAiService"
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

data class DailyInsightData(
    val headline: String,
    val insight: String,
    val patternNote: String,
    val suggestedPrompt: String
)

data class EntryReflectionData(
    val reflection: String,
    val detectedMood: String,
    val suggestedTags: List<String>,
    val harmonyScore: Int,
    val relatedEntryIds: List<Long>,
    val connectionReason: String
)

sealed interface AiLoadState<out T> {
    data object Idle : AiLoadState<Nothing>
    data object Loading : AiLoadState<Nothing>
    data class Success<T>(val data: T) : AiLoadState<T>
    data class Error(val message: String) : AiLoadState<Nothing>
}

class DiaryAiService {

    private val insightSchema = Schema.obj(
        properties = mapOf(
            "headline" to Schema.string(description = "Warm 4-7 word insight headline"),
            "insight" to Schema.string(description = "Gentle 2-3 sentence observation about Farhan's recent writing patterns and emotional rhythm"),
            "patternNote" to Schema.string(description = "Short 1-sentence pattern highlight referencing mood or time of day"),
            "suggestedPrompt" to Schema.string(description = "One serene open-ended journaling prompt inspired by recent entries")
        )
    )

    private val reflectionSchema = Schema.obj(
        properties = mapOf(
            "reflection" to Schema.string(description = "Warm, empathetic 2-3 sentence reflection on Farhan's draft"),
            "detectedMood" to Schema.enumeration(
                values = listOf("Reflective", "Calm", "Creative", "Grateful", "Peaceful", "Productive"),
                description = "Primary emotional tone of the entry"
            ),
            "suggestedTags" to Schema.array(
                items = Schema.string(),
                description = "2 to 4 concise single-word topic tags without # prefix"
            ),
            "harmonyScore" to Schema.integer(description = "Estimated emotional harmony score from 50 to 98"),
            "relatedEntryIds" to Schema.array(
                items = Schema.integer(),
                description = "Up to 3 numeric IDs of past entries that resonate thematically with this draft"
            ),
            "connectionReason" to Schema.string(description = "1 concise sentence explaining the Neural Resonance connection to past entries")
        )
    )

    private fun insightConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = insightSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private fun reflectionConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = reflectionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryInsightModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = insightConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text("You are Farhan's thoughtful, serene personal journaling companion. Speak gently, avoid clichés, and base every observation strictly on his actual entries.")
            }
        )
    }

    private val fallbackInsightModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = insightConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text("You are Farhan's thoughtful, serene personal journaling companion. Speak gently, avoid clichés, and base every observation strictly on his actual entries.")
            }
        )
    }

    private val primaryReflectionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = reflectionConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text("You are Farhan's reflective diary companion. Offer warm, concise insight and identify genuine thematic threads connecting his new reflection to past entries.")
            }
        )
    }

    private val fallbackReflectionModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = reflectionConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text("You are Farhan's reflective diary companion. Offer warm, concise insight and identify genuine thematic threads connecting his new reflection to past entries.")
            }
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
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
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
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun generateDailyInsight(entries: List<JournalEntry>): DailyInsightData {
        val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        val summaryText = entries.take(10).joinToString("\n\n") { entry ->
            val preview = entry.content.replace("\n", " ").take(240)
            "ID=${entry.id} | ${sdf.format(Date(entry.timestamp))} | Mood=${entry.mood} | Harmony=${entry.harmonyScore}% | Tags=${entry.tagsCsv} | Title=\"${entry.title}\" | Body=\"$preview\""
        }

        val prompt = """
            Analyze Farhan's recent journal entries below and create a calm, personal "Insight of the Day":
            $summaryText
        """.trimIndent()

        val jsonString = runWithFallback(primaryInsightModel, fallbackInsightModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty insight response.")
        }

        val obj = JSONObject(jsonString)
        return DailyInsightData(
            headline = obj.optString("headline", "Quiet Patterns in Your Week"),
            insight = obj.optString("insight", ""),
            patternNote = obj.optString("patternNote", ""),
            suggestedPrompt = obj.optString("suggestedPrompt", "What quiet moment brought you clarity today?")
        )
    }

    suspend fun analyzeReflectionAndConnections(
        title: String,
        body: String,
        selectedMood: String,
        currentTags: List<String>,
        pastEntries: List<JournalEntry>
    ): EntryReflectionData {
        val pastContext = pastEntries.take(15).joinToString("\n") { entry ->
            val snippet = entry.content.replace("\n", " ").take(180)
            "ID=${entry.id} | Title=\"${entry.title}\" | Mood=${entry.mood} | Tags=${entry.tagsCsv} | Snippet=\"$snippet\""
        }

        val prompt = """
            Farhan is writing a journal reflection:
            Title: "$title"
            Selected Mood: $selectedMood
            Current Tags: ${currentTags.joinToString(", ")}
            Draft Content:
            $body

            Past Journal Entries for Neural Resonance matching:
            $pastContext

            Provide a thoughtful reflection, mood assessment, up to 4 concise tags, harmonyScore (50-98), and pick up to 3 matching past entry IDs from the list above (or empty array if none apply).
        """.trimIndent()

        val jsonString = runWithFallback(primaryReflectionModel, fallbackReflectionModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI returned an empty reflection response.")
        }

        val obj = JSONObject(jsonString)
        val tagsArr = obj.optJSONArray("suggestedTags")
        val suggestedTags = buildList {
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    val tag = tagsArr.optString(i).trim().removePrefix("#")
                    if (tag.isNotBlank()) add(tag)
                }
            }
        }
        val validPastIds = pastEntries.map { it.id }.toSet()
        val idsArr = obj.optJSONArray("relatedEntryIds")
        val relatedIds = buildList {
            if (idsArr != null) {
                for (i in 0 until idsArr.length()) {
                    val id = idsArr.optLong(i, -1L)
                    if (id in validPastIds) add(id)
                }
            }
        }.distinct()

        return EntryReflectionData(
            reflection = obj.optString("reflection", ""),
            detectedMood = obj.optString("detectedMood", selectedMood),
            suggestedTags = suggestedTags,
            harmonyScore = obj.optInt("harmonyScore", 82).coerceIn(50, 98),
            relatedEntryIds = relatedIds,
            connectionReason = obj.optString("connectionReason", "")
        )
    }
}
