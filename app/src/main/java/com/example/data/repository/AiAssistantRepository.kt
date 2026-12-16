package com.example.data.repository

import android.util.Log
import com.example.data.model.AppLanguage
import com.example.data.model.SchoolSettings
import com.example.data.model.Student
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

private const val AI_TAG = "SchoolAiAssistant"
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

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val isError: Boolean = false
)

class AiAssistantRepository {

    private fun buildSystemInstruction(
        settings: SchoolSettings,
        currentUser: UserProfile,
        authorizedStudents: List<Student>,
        language: AppLanguage
    ) = content {
        val authorizedStudentsSummary = if (authorizedStudents.isEmpty()) {
            "No individual student records are linked or visible in this context."
        } else {
            authorizedStudents.take(8).joinToString("; ") {
                "${it.name} (${it.className}-${it.section}, Adm# ${it.admissionNumber}, Status: ${it.status})"
            }
        }
        val langDirective = if (language == AppLanguage.HI) {
            "Respond primarily in clear, polite Hindi (Devanagari) unless the user writes in English."
        } else {
            "Respond in clear, professional English (or Hindi if the user writes in Hindi)."
        }

        text(
            """
            You are the official School AI Assistant for ${settings.schoolName}.
            Verified School Profile:
            - School Name: ${settings.schoolName}
            - Location: ${settings.location}
            - Medium: ${settings.medium}
            - Classes Offered: ${settings.classesRange}
            - School Type: ${settings.schoolType}
            - Academic Session: ${settings.academicSession}
            - Contact Phone: ${settings.contactPhone ?: "Available at school reception"}

            Authenticated User Context:
            - Name: ${currentUser.displayName}
            - Verified Role: ${currentUser.role}
            - Authorized Student Context: $authorizedStudentsSummary

            Strict Policy & Privacy Rules:
            1. Only use verified school information provided above or general academic tutoring (for Nursery to Class 8 homework help).
            2. NEVER fabricate fee receipts, exam marks, attendance numbers, or unverified school policies. If specific fee/attendance/admission details are not in the verified context, state honestly that those records are managed by the school office / Phase 2 modules.
            3. Enforce privacy strictly: Parents may only receive details about their own linked students listed in Authorized Student Context. If asked about any other student, politely refuse until identity and parent linkage are verified.
            4. $langDirective
            """.trimIndent()
        )
    }

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        settings: SchoolSettings,
        currentUser: UserProfile,
        authorizedStudents: List<Student>,
        language: AppLanguage
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = buildSystemInstruction(settings, currentUser, authorizedStudents, language)
    )

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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

    fun streamReply(
        prompt: String,
        history: List<AiChatMessage>,
        settings: SchoolSettings,
        currentUser: UserProfile,
        authorizedStudents: List<Student>,
        language: AppLanguage
    ): Flow<String> = flow {
        val primaryModel by lazy {
            createModel("gemini-4-hydrogen", ThinkingLevel.LOW, settings, currentUser, authorizedStudents, language)
        }
        val fallbackModel by lazy {
            createModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, settings, currentUser, authorizedStudents, language)
        }

        val chatHistory = history.filter { !it.isError }.takeLast(8).map { msg ->
            content(if (msg.isUser) "user" else "model") { text(msg.text) }
        }

        suspend fun streamFrom(model: GenerativeModel): String {
            val chat = model.startChat(history = chatHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    emit(buffer.toString())
                }
            }
            return buffer.toString()
        }

        var succeeded = false
        try {
            val result = withTimeout(PRIMARY_TIMEOUT_MS) { streamFrom(primaryModel) }
            if (result.isNotBlank()) succeeded = true
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(AI_TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(AI_TAG, "Primary model transient failure; failing over", e)
        }

        if (!succeeded) {
            val fallbackResult = withTimeout(FALLBACK_TIMEOUT_MS) { streamFrom(fallbackModel) }
            if (fallbackResult.isBlank()) {
                error("AI returned an empty response.")
            }
        }
    }
}
