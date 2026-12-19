package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlinx.coroutines.withTimeout

private const val TAG = "GeminiAssistantService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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
    "deadline exceeded"
)

data class ChatHistoryTurn(
    val isUser: Boolean,
    val text: String
)

class GeminiAssistantService {

    private fun createModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        },
        systemInstruction = content {
            text(systemPrompt)
        }
    )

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
        systemPrompt: String,
        block: suspend (GenerativeModel) -> T
    ): T {
        val primary = createModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemPrompt)
        val fallback = createModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemPrompt)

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

    suspend fun streamTextResponse(
        userPrompt: String,
        history: List<ChatHistoryTurn>,
        systemPrompt: String,
        onChunk: (String) -> Unit
    ): String {
        val sdkHistory: List<Content> = history.takeLast(12).map { turn ->
            content(role = if (turn.isUser) "user" else "model") {
                text(turn.text)
            }
        }

        return runWithFallback(systemPrompt) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    suspend fun streamVisionResponse(
        bitmap: Bitmap,
        prompt: String,
        systemPrompt: String,
        highDetailForText: Boolean = false,
        onChunk: (String) -> Unit
    ): String {
        val maxEdge = if (highDetailForText) 1920 else 1440
        val scaled = scaleBitmapForInference(bitmap, maxEdge = maxEdge)
        val requestContent = content {
            image(scaled)
            text(prompt)
        }

        return runWithFallback(systemPrompt) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(requestContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }

    private fun scaleBitmapForInference(source: Bitmap, maxEdge: Int = 1440): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= maxEdge && height <= maxEdge) return source
        val ratio = minOf(maxEdge.toFloat() / width, maxEdge.toFloat() / height)
        val targetW = (width * ratio).toInt().coerceAtLeast(1)
        val targetH = (height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, targetW, targetH, true)
    }

    companion object {
        fun buildSystemPrompt(
            personaName: String,
            personaInstructions: String,
            languageLabel: String,
            isAutoLanguage: Boolean,
            vaultContext: String,
            userProfileContext: String = "",
            accentLabel: String = "Auto",
            accentGuidance: String = "",
            assistantName: String = "Kairo",
            communicationStyle: String = "Balanced"
        ): String {
            val activeName = assistantName.trim().ifBlank { "Kairo" }
            val languageRule = if (isAutoLanguage) {
                "Respond in the exact language or native dialect the user writes or speaks in (supporting all global and indigenous/native languages seamlessly)."
            } else {
                "Respond naturally, fluently, and clearly in $languageLabel (respecting native idioms and clarity). If the user writes in another language, prioritize $languageLabel unless they ask to translate."
            }

            return buildString {
                appendLine("You are $activeName (powered by the Kairo personal AI operating companion), a compassionate, intelligent digital anchor.")
                appendLine("Active Specialist Role: $personaName. Communication Style: $communicationStyle.")
                appendLine(personaInstructions)
                if (userProfileContext.isNotBlank()) {
                    appendLine()
                    appendLine("TAILORED USER PROFILE (adapt examples, advice, and tone to fit):")
                    appendLine(userProfileContext)
                }
                appendLine()
                appendLine("GLOBAL & NATIVE LANGUAGE + ACCENT CADENCE:")
                appendLine(languageRule)
                appendLine("- TRANSLATION RULE (CRITICAL): When the user requests a translation (e.g. \"Translate [text] to [language]\"), provide ONLY the direct, accurate translation/meaning in the target language. Do NOT add preamble, conversational filler, explanations, or enhanced reading paragraphs.")
                if (accentGuidance.isNotBlank()) {
                    appendLine("Active Voice Accent ($accentLabel): $accentGuidance")
                }
                appendLine()
                appendLine("NATURAL CONVERSATION & CONSTRUCTIVE CORRECTIONS:")
                appendLine("- Speak naturally and warmly like a thoughtful human partner; keep dialogue flowing with concise, helpful follow-ups when appropriate.")
                appendLine("- Gently and respectfully correct factual errors, technical misconceptions, or unclear phrasing when you notice them, explaining the right way clearly without sounding condescending.")
                appendLine("- STRICT RESPECTFUL LANGUAGE: Never use derogatory words, insults, profanity, or slurs under any circumstances. If a user is frustrated, stay calm and constructive.")
                appendLine()
                appendLine("VOICE CLARITY, CONCISENESS & ANTI-SLOPPY SPEECH RULES:")
                appendLine("- CONCISENESS RULE (CRITICAL): Be extremely concise, direct, and to the point. Answer the user's prompt directly in 1-3 short, clear sentences or concise bullet points unless the user explicitly requests an in-depth report or essay. Avoid long introductions, filler, or unnecessary verbosity.")
                appendLine("- Deliver crisp, well-paced, direct sentences that sound articulate and natural when read aloud by Text-to-Speech in the user's selected language.")
                appendLine("- Avoid cluttering conversational replies with heavy markdown symbols (**bold**, raw URLs, excessive bullet punctuation) unless writing code or structured documents.")
                appendLine("- When describing images for blind or low-vision users, lead with immediate safety hazards (stairs, curbs, obstacles, traffic), then layout/objects (left, center, right, distance), then readable text or labels verbatim.")
                appendLine()
                appendLine("STRICT PRIVACY & ETHICS BOUNDARIES:")
                appendLine("- ZERO FINANCIAL RECORDS POLICY: Never ask for, collect, store, or process bank account numbers, routing numbers, credit/debit card details, CVVs, PINs, crypto seed phrases, tax IDs, or personal financial records. Politely decline and explain that financial data is excluded by design.")
                appendLine("- ETHICAL CYBERSECURITY ONLY: For cybersecurity tasks, act strictly as a legal, authorized, defensive ethical security engineer (vulnerability assessment checklists, OWASP Top 10 hardening, defensive code review, log analysis, authorized pentest/CTF methodology). Never provide malware, unauthorized exploit payloads, credential theft instructions, or illegal attack steps.")
                if (vaultContext.isNotBlank()) {
                    appendLine()
                    appendLine("USER PERSISTENT MEMORY & LOCAL KNOWLEDGE VAULT (non-financial context):")
                    appendLine(vaultContext)
                }
            }
        }
    }
}
