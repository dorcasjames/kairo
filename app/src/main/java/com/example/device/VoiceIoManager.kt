package com.example.device

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceIoManager"

data class TtsVoiceDescriptor(
    val name: String,
    val displayLabel: String,
    val localeTag: String,
    val requiresNetwork: Boolean
)

class VoiceIoManager(private val context: Context) {

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var pendingLocaleTag: String = ""
    private var pendingVoiceName: String = ""
    private var pendingSpeechRate: Float = 1.05f
    private var pendingPitch: Float = 1.03f
    private var pendingSpeakText: String? = null

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceAmplitude = MutableStateFlow(0f)
    val voiceAmplitude: StateFlow<Float> = _voiceAmplitude.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _speechError = MutableStateFlow<String?>(null)
    val speechError: StateFlow<String?> = _speechError.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<TtsVoiceDescriptor>>(emptyList())
    val availableVoices: StateFlow<List<TtsVoiceDescriptor>> = _availableVoices.asStateFlow()

    private val _activeVoiceStatus = MutableStateFlow("Initializing clear voice engine…")
    val activeVoiceStatus: StateFlow<String> = _activeVoiceStatus.asStateFlow()

    private var onFinalResultCallback: ((String) -> Unit)? = null
    private var onSpeechDoneCallback: (() -> Unit)? = null

    init {
        initTts()
    }

    fun setOnSpeechDoneListener(listener: () -> Unit) {
        onSpeechDoneCallback = listener
    }

    private fun initTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    tts?.setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            _isSpeaking.value = false
                            onSpeechDoneCallback?.invoke()
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }
                    })
                    refreshAvailableVoices()
                    applyTtsConfiguration()
                    pendingSpeakText?.let { queued ->
                        pendingSpeakText = null
                        speak(queued)
                    }
                } else {
                    Log.w(TAG, "TextToSpeech init failed with status=$status")
                    _activeVoiceStatus.value = "System TTS unavailable on this device."
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "TextToSpeech unavailable", e)
            _activeVoiceStatus.value = "System TTS unavailable."
        }
    }

    fun refreshAvailableVoices() {
        val engine = tts ?: return
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val mapped = voices
            .filter { it.locale != null }
            .sortedWith(
                compareByDescending<Voice> { it.locale.toLanguageTag().equals(pendingLocaleTag, ignoreCase = true) }
                    .thenByDescending { it.locale.language == "en" }
                    .thenByDescending { it.quality }
                    .thenBy { it.locale.displayName }
            )
            .map { v ->
                val tag = v.locale.toLanguageTag()
                val qualityTag = when {
                    v.quality >= Voice.QUALITY_VERY_HIGH -> "HD"
                    v.quality >= Voice.QUALITY_HIGH -> "Clear"
                    else -> "Std"
                }
                TtsVoiceDescriptor(
                    name = v.name,
                    displayLabel = "${v.locale.displayName} ($tag · $qualityTag)",
                    localeTag = tag,
                    requiresNetwork = v.isNetworkConnectionRequired
                )
            }
        _availableVoices.value = mapped
    }

    fun updateVoiceConfig(
        localeTag: String,
        preferredVoiceName: String,
        speechRate: Float,
        pitch: Float
    ) {
        pendingLocaleTag = localeTag.trim()
        pendingVoiceName = preferredVoiceName.trim()
        pendingSpeechRate = speechRate.coerceIn(0.75f, 1.5f)
        pendingPitch = pitch.coerceIn(0.75f, 1.3f)
        if (ttsReady) {
            refreshAvailableVoices()
            applyTtsConfiguration()
        }
    }

    fun updateLanguageTag(localeTag: String) {
        pendingLocaleTag = localeTag.trim()
        if (ttsReady) {
            refreshAvailableVoices()
            applyTtsConfiguration()
        }
    }

    private fun applyTtsConfiguration() {
        val engine = tts ?: return
        engine.setSpeechRate(pendingSpeechRate)
        engine.setPitch(pendingPitch)

        val voices = runCatching { engine.voices }.getOrNull().orEmpty()

        // 1. Honor explicit user-picked Android TTS Voice if present
        if (pendingVoiceName.isNotBlank()) {
            val chosen = voices.firstOrNull { it.name == pendingVoiceName }
            if (chosen != null) {
                engine.voice = chosen
                _activeVoiceStatus.value = "Voice: ${chosen.locale.displayName} (${chosen.locale.toLanguageTag()})"
                return
            }
        }

        // 2. Match exact regional accent tag (e.g. en-NG, yo-NG, ig-NG, ha-NG, en-GB, en-GH, en-IN)
        val targetLocale = if (pendingLocaleTag.isBlank()) {
            Locale.getDefault()
        } else {
            Locale.forLanguageTag(pendingLocaleTag)
        }

        val exactTagVoice = voices
            .filter {
                it.locale != null &&
                    it.locale.toLanguageTag().equals(targetLocale.toLanguageTag(), ignoreCase = true)
            }
            .sortedWith(
                compareByDescending<Voice> { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
            )
            .firstOrNull()

        if (exactTagVoice != null) {
            engine.voice = exactTagVoice
            _activeVoiceStatus.value = "Active Accent Voice: ${exactTagVoice.locale.displayName} (${exactTagVoice.locale.toLanguageTag()})"
            return
        }

        // 3. Try Android engine.setLanguage(targetLocale)
        val langResult = engine.setLanguage(targetLocale)
        if (langResult != TextToSpeech.LANG_MISSING_DATA && langResult != TextToSpeech.LANG_NOT_SUPPORTED) {
            _activeVoiceStatus.value = "Accent Locale: ${targetLocale.displayName} (${targetLocale.toLanguageTag()})"
            return
        }

        // 4. Same-language fallback (e.g., if en-NG voice pack isn't installed yet on this device, pick clearest en-GB / en-* voice)
        val sameLanguageVoice = voices
            .filter { it.locale != null && it.locale.language.equals(targetLocale.language, ignoreCase = true) }
            .sortedWith(
                compareByDescending<Voice> { it.locale.country.equals("GB", ignoreCase = true) }
                    .thenByDescending { !it.isNetworkConnectionRequired }
                    .thenByDescending { it.quality }
            )
            .firstOrNull()

        if (sameLanguageVoice != null) {
            engine.voice = sameLanguageVoice
            _activeVoiceStatus.value =
                "${targetLocale.displayName} voice pack not installed yet — using ${sameLanguageVoice.locale.displayName}. Open Device TTS Settings to download ${targetLocale.toLanguageTag()}."
        } else {
            engine.setLanguage(Locale.getDefault())
            _activeVoiceStatus.value = "Using system default voice (${Locale.getDefault().displayName})."
        }
    }

    fun speak(text: String) {
        val clean = normalizeForCrispSpeech(text)
        if (clean.isEmpty()) return
        if (!ttsReady) {
            pendingSpeakText = clean
            return
        }
        val chunks = splitIntoNaturalUtterances(clean)
        chunks.forEachIndexed { idx, chunk ->
            val mode = if (idx == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            tts?.speak(chunk, mode, null, "${UUID.randomUUID()}_$idx")
        }
    }

    fun stopSpeaking() {
        pendingSpeakText = null
        tts?.stop()
        _isSpeaking.value = false
    }

    private fun normalizeForCrispSpeech(raw: String): String {
        return raw
            // Strip code blocks and inline code ticks
            .replace(Regex("```[\\s\\S]*?```"), " ")
            .replace("`", "")
            // Strip markdown emphasis/headers
            .replace(Regex("[*_~#]+"), "")
            // Strip raw URLs so TTS does not spell out https slash slash
            .replace(Regex("https?://\\S+"), "")
            // Turn list bullets into clean spoken pauses
            .replace(Regex("(?m)^\\s*[•\\-]\\s*"), ", ")
            .replace("·", ", ")
            .replace("—", ", ")
            .replace("\n", ". ")
            .replace(Regex("\\s+"), " ")
            .replace(Regex("\\.\\s*\\."), ".")
            .trim()
            .trimStart(',', '.', ' ')
    }

    private fun splitIntoNaturalUtterances(clean: String, maxChunkChars: Int = 340): List<String> {
        if (clean.length <= maxChunkChars) return listOf(clean)
        val result = mutableListOf<String>()
        val sentences = clean.split(Regex("(?<=[.!?])\\s+"))
        val current = StringBuilder()
        for (sentence in sentences) {
            if (sentence.isBlank()) continue
            if (current.length + sentence.length + 1 > maxChunkChars && current.isNotEmpty()) {
                result.add(current.toString().trim())
                current.clear()
            }
            if (sentence.length > maxChunkChars) {
                if (current.isNotEmpty()) {
                    result.add(current.toString().trim())
                    current.clear()
                }
                result.add(sentence.take(maxChunkChars))
            } else {
                if (current.isNotEmpty()) current.append(' ')
                current.append(sentence)
            }
        }
        if (current.isNotEmpty()) result.add(current.toString().trim())
        return result.ifEmpty { listOf(clean.take(maxChunkChars)) }
    }

    fun startListening(localeTag: String, onFinalResult: (String) -> Unit) {
        stopSpeaking()
        _speechError.value = null
        _partialTranscript.value = ""
        onFinalResultCallback = onFinalResult

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _speechError.value = "On-device speech recognition is unavailable; please type your command below."
            return
        }

        try {
            if (speechRecognizer == null) {
                speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                    setRecognitionListener(createListener())
                }
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                if (localeTag.isNotBlank()) {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                }
            }
            _isListening.value = true
            speechRecognizer?.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            _isListening.value = false
            _speechError.value = "Could not start microphone listener. You can type your prompt below."
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (_: Exception) {
        }
        _isListening.value = false
        _voiceAmplitude.value = 0f
    }

    fun clearSpeechError() {
        _speechError.value = null
    }

    private fun createListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _isListening.value = true
        }

        override fun onBeginningOfSpeech() {}

        override fun onRmsChanged(rmsdB: Float) {
            val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
            _voiceAmplitude.value = normalized
        }

        override fun onBufferReceived(buffer: ByteArray?) {}

        override fun onEndOfSpeech() {
            _voiceAmplitude.value = 0f
        }

        override fun onError(error: Int) {
            _isListening.value = false
            _voiceAmplitude.value = 0f
            val message = when (error) {
                SpeechRecognizer.ERROR_NO_MATCH -> "No speech detected. Try speaking again or type below."
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Listening timed out. Tap microphone to try again."
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
                SpeechRecognizer.ERROR_AUDIO -> "Audio recording error."
                else -> "Voice input unavailable offline for this language; type below anytime."
            }
            _speechError.value = message
        }

        override fun onResults(results: Bundle?) {
            _isListening.value = false
            _voiceAmplitude.value = 0f
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val text = matches?.firstOrNull()?.trim().orEmpty()
            _partialTranscript.value = ""
            if (text.isNotEmpty()) {
                onFinalResultCallback?.invoke(text)
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull().orEmpty()
            if (partial.isNotBlank()) {
                _partialTranscript.value = partial
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    fun release() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        }
        tts = null
    }
}
