package com.example.data.gemini

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import java.util.UUID

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isError: Boolean = false
)

enum class MessageSender {
    USER, AI, SYSTEM
}

class GeminiChatService {

    companion object {
        private const val TAG = "GeminiChatService"
        private const val PRIMARY_MODEL_NAME = "gemini-3.8-flash"
        private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
        private const val TIMEOUT_MS = 60_000L
        private const val RETRY_BACKOFF_MS = 1_200L
    }

    private fun createModel(modelName: String): GenerativeModel {
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.7f
                topP = 0.95f
            },
            systemInstruction = content {
                text(
                    """
                    You are PlanFlow AI Coach, an intelligent, encouraging, and structured personal productivity assistant.
                    Help the user organize their day, week, month, and year across their numbered planner slots.
                    Provide concise, actionable advice, realistic time estimates, and clear bullet points.
                    Use the live planner context provided with the user's message to tailor your recommendations.
                    """.trimIndent()
                )
            }
        )
    }

    private val primaryModel by lazy { createModel(PRIMARY_MODEL_NAME) }
    private val fallbackModel by lazy { createModel(FALLBACK_MODEL_NAME) }

    internal fun isTransientCapacityError(error: Throwable): Boolean {
        if (error is ServerException || error is QuotaExceededException) return true
        val msg = buildString {
            append(error.message.orEmpty())
            append(' ')
            append(error.cause?.message.orEmpty())
        }.lowercase()
        return msg.contains("high demand") ||
            msg.contains("overloaded") ||
            msg.contains("temporarily unavailable") ||
            msg.contains("try again later") ||
            msg.contains("resource exhausted") ||
            msg.contains("503") ||
            msg.contains("429")
    }

    fun buildSanitizedHistory(history: List<ChatMessage>): List<Content> {
        val validMessages = history
            .filter { it.sender != MessageSender.SYSTEM && !it.isError && it.text.isNotBlank() }
            // Drop any leading model greeting before the first user turn
            .dropWhile { it.sender != MessageSender.USER }

        if (validMessages.isEmpty()) return emptyList()

        // Ensure strict alternation: user -> model -> user -> model, ending on model
        val alternating = mutableListOf<ChatMessage>()
        for (msg in validMessages) {
            val expectedSender = if (alternating.size % 2 == 0) MessageSender.USER else MessageSender.AI
            if (msg.sender == expectedSender) {
                alternating.add(msg)
            } else if (alternating.isNotEmpty() && msg.sender == alternating.last().sender) {
                // Replace consecutive same-role message with the latest one
                alternating[alternating.lastIndex] = msg
            }
        }

        // Chat history passed to startChat before sending a new user turn must end on a model turn
        if (alternating.isNotEmpty() && alternating.last().sender == MessageSender.USER) {
            alternating.removeAt(alternating.lastIndex)
        }

        return alternating.takeLast(10).map { msg ->
            val role = if (msg.sender == MessageSender.USER) "user" else "model"
            content(role = role) {
                text(msg.text)
            }
        }
    }

    private suspend fun streamFromModel(
        targetModel: GenerativeModel,
        sanitizedHistory: List<Content>,
        promptWithContext: String,
        onAccumulated: suspend (String) -> Unit
    ): String {
        val accumulated = StringBuilder()
        val chat = targetModel.startChat(history = sanitizedHistory)
        chat.sendMessageStream(promptWithContext).collect { chunk ->
            val chunkText = chunk.text.orEmpty()
            if (chunkText.isNotEmpty()) {
                accumulated.append(chunkText)
                onAccumulated(accumulated.toString())
            }
        }
        // Fallback to unary sendMessage if stream completed without text chunks
        if (accumulated.isBlank()) {
            val unaryChat = targetModel.startChat(history = sanitizedHistory)
            val unaryResponse = unaryChat.sendMessage(promptWithContext)
            val unaryText = unaryResponse.text.orEmpty()
            if (unaryText.isNotBlank()) {
                accumulated.append(unaryText)
                onAccumulated(unaryText)
            }
        }
        return accumulated.toString()
    }

    fun streamMessage(
        priorHistory: List<ChatMessage>,
        userMessage: String,
        plannerContextSummary: String = ""
    ): Flow<String> = flow {
        val sanitizedHistory = buildSanitizedHistory(priorHistory)
        val promptWithContext = if (plannerContextSummary.isNotBlank()) {
            "[Current Planner Context: $plannerContextSummary]\n\n$userMessage"
        } else {
            userMessage
        }

        val attempts = listOf(
            PRIMARY_MODEL_NAME to { primaryModel },
            FALLBACK_MODEL_NAME to { fallbackModel },
            FALLBACK_MODEL_NAME to { fallbackModel }
        )

        try {
            var finalOutput = ""
            withTimeout(TIMEOUT_MS) {
                var lastError: Exception? = null
                for ((index, attempt) in attempts.withIndex()) {
                    val (modelLabel, modelProvider) = attempt
                    var emittedAny = false
                    try {
                        if (index == 2) {
                            delay(RETRY_BACKOFF_MS)
                        }
                        val text = streamFromModel(
                            targetModel = modelProvider(),
                            sanitizedHistory = sanitizedHistory,
                            promptWithContext = promptWithContext
                        ) { partial ->
                            emittedAny = true
                            emit(partial)
                        }
                        if (text.isNotBlank()) {
                            finalOutput = text
                            lastError = null
                            break
                        } else {
                            lastError = IllegalStateException("AI Coach returned an empty response. Please try again.")
                        }
                    } catch (e: TimeoutCancellationException) {
                        throw e
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        lastError = e
                        val hasMoreAttempts = index < attempts.lastIndex
                        if (!emittedAny && hasMoreAttempts && isTransientCapacityError(e)) {
                            Log.w(TAG, "$modelLabel unavailable (${e.message}); falling back for attempt ${index + 2}")
                            continue
                        }
                        throw e
                    }
                }
                if (finalOutput.isBlank()) {
                    throw (lastError ?: IllegalStateException("AI Coach returned an empty response. Please try again."))
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Firebase AI request timed out", e)
            throw IllegalStateException("Request timed out after 60 seconds. Please check your internet connection and try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI request failed: ${e::class.java.simpleName}: ${e.message}", e)
            throw e
        }
    }

    suspend fun sendMessage(
        priorHistory: List<ChatMessage>,
        userMessage: String,
        plannerContextSummary: String = ""
    ): Result<String> {
        return try {
            var latest = ""
            streamMessage(priorHistory, userMessage, plannerContextSummary).collect { text ->
                latest = text
            }
            if (latest.isBlank()) {
                Result.failure(IllegalStateException("AI Coach returned an empty response."))
            } else {
                Result.success(latest)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "sendMessage failed", e)
            Result.failure(e)
        }
    }
}
