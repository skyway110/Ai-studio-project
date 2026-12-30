package com.example.media

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.data.model.HafezPoem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

data class NarratorState(
    val isReady: Boolean = false,
    val persianVoiceAvailable: Boolean = false,
    val isTimedMode: Boolean = false,
    val isPlaying: Boolean = false,
    val currentVerseIndex: Int = -1,
    val repeatCurrentVerse: Boolean = false,
    val activePoemId: String? = null,
    val statusNote: String? = null
)

class HafezVoiceNarrator(context: Context) : TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var tts: TextToSpeech? = TextToSpeech(appContext, this)
    private var activePoem: HafezPoem? = null
    private var speechRate: Float = DEFAULT_RATE
    private var volume: Float = 1.0f
    private var advanceJob: Job? = null
    private var currentUtteranceId: String? = null
    private var isInitialized = false
    private var initFailed = false

    private val _state = MutableStateFlow(NarratorState())
    val state: StateFlow<NarratorState> = _state.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            initFailed = false
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                override fun onDone(utteranceId: String?) {
                    scope.launch {
                        handleVerseFinished(utteranceId)
                    }
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    scope.launch {
                        handleVerseError(utteranceId)
                    }
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    scope.launch {
                        handleVerseError(utteranceId)
                    }
                }
            })
            configurePersianVoice()
        } else {
            isInitialized = false
            initFailed = true
            _state.value = _state.value.copy(
                isReady = false,
                persianVoiceAvailable = false,
                isTimedMode = true,
                statusNote = NOTE_ENGINE_UNAVAILABLE
            )
        }
    }

    private fun configurePersianVoice(): Boolean {
        val engine = tts ?: return false
        val persianVoice = findBestPersianVoice(engine)
        val persianOk: Boolean = if (persianVoice != null) {
            val voiceResult = runCatching { engine.setVoice(persianVoice) }.getOrDefault(TextToSpeech.ERROR)
            if (voiceResult == TextToSpeech.SUCCESS) {
                true
            } else {
                trySetPersianLocale(engine)
            }
        } else {
            trySetPersianLocale(engine)
        }

        if (persianOk) {
            runCatching {
                engine.setSpeechRate(speechRate)
                engine.setPitch(0.95f)
            }
        }

        _state.value = _state.value.copy(
            isReady = true,
            persianVoiceAvailable = persianOk,
            isTimedMode = !persianOk,
            statusNote = if (persianOk) null else NOTE_MISSING_PERSIAN_VOICE
        )
        return persianOk
    }

    private fun findBestPersianVoice(engine: TextToSpeech): Voice? {
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()
        val persianVoices = voices.filter { voice ->
            val lang = voice.locale?.language?.lowercase(Locale.ROOT).orEmpty()
            lang in PERSIAN_LANGUAGE_CODES
        }
        if (persianVoices.isEmpty()) return null
        return persianVoices.firstOrNull { !it.isNetworkConnectionRequired && it.quality >= Voice.QUALITY_NORMAL }
            ?: persianVoices.firstOrNull { !it.isNetworkConnectionRequired }
            ?: persianVoices.firstOrNull()
    }

    private fun trySetPersianLocale(engine: TextToSpeech): Boolean {
        val candidates = listOf(Locale("fa", "IR"), Locale("fa"))
        for (locale in candidates) {
            val availability = runCatching { engine.isLanguageAvailable(locale) }
                .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
            if (availability == TextToSpeech.LANG_AVAILABLE ||
                availability == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                availability == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
            ) {
                val res = runCatching { engine.setLanguage(locale) }
                    .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    return true
                }
            }
        }
        return false
    }

    fun recheckPersianVoice() {
        if (isInitialized && tts != null) {
            val wasPersian = _state.value.persianVoiceAvailable
            val nowPersian = configurePersianVoice()
            if (!wasPersian && nowPersian && _state.value.isPlaying) {
                val poem = activePoem ?: return
                val idx = _state.value.currentVerseIndex.coerceAtLeast(0)
                cancelPendingAdvance()
                speakOrTimeVerse(poem, idx)
            }
        } else if (initFailed) {
            runCatching { tts?.shutdown() }
            initFailed = false
            tts = TextToSpeech(appContext, this)
        }
    }

    fun openPersianVoiceSettings(context: Context) {
        val intents = listOf(
            Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA),
            Intent("com.android.settings.TTS_SETTINGS"),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in intents) {
            val launched = runCatching {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
                true
            }.getOrDefault(false)
            if (launched) return
        }
    }

    fun updateSettings(rate: Float, vol: Float) {
        speechRate = rate.coerceIn(MIN_RATE, MAX_RATE)
        volume = vol.coerceIn(0f, 1f)
        if (_state.value.persianVoiceAvailable) {
            runCatching { tts?.setSpeechRate(speechRate) }
        }
    }

    fun toggleRepeatVerse() {
        _state.value = _state.value.copy(repeatCurrentVerse = !_state.value.repeatCurrentVerse)
    }

    fun playPoem(poem: HafezPoem, startIndex: Int = 0) {
        cancelPendingAdvance()
        activePoem = poem
        val clamped = startIndex.coerceIn(0, (poem.verses.size - 1).coerceAtLeast(0))
        val timed = !_state.value.persianVoiceAvailable
        _state.value = _state.value.copy(
            activePoemId = poem.id,
            currentVerseIndex = clamped,
            isPlaying = true,
            isTimedMode = timed
        )
        speakOrTimeVerse(poem, clamped)
    }

    fun pause() {
        cancelPendingAdvance()
        currentUtteranceId = null
        runCatching { tts?.stop() }
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun stop() {
        cancelPendingAdvance()
        currentUtteranceId = null
        runCatching { tts?.stop() }
        _state.value = _state.value.copy(
            isPlaying = false,
            currentVerseIndex = -1
        )
    }

    private fun cancelPendingAdvance() {
        advanceJob?.cancel()
        advanceJob = null
    }

    private fun speakOrTimeVerse(poem: HafezPoem, index: Int) {
        cancelPendingAdvance()
        val couplet = poem.verses.getOrNull(index) ?: run {
            _state.value = _state.value.copy(isPlaying = false, currentVerseIndex = -1)
            return
        }

        val utteranceId = "${poem.id}_${index}_${System.nanoTime()}"
        currentUtteranceId = utteranceId

        if (_state.value.persianVoiceAvailable && tts != null) {
            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
            }
            val spoken = "${couplet.firstHemistich}، ... ${couplet.secondHemistich}"
            val result = runCatching {
                tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
            }.getOrDefault(TextToSpeech.ERROR)
            if (result != TextToSpeech.SUCCESS) {
                scheduleTimedVerse(poem, index, utteranceId)
            }
        } else {
            runCatching { tts?.stop() }
            scheduleTimedVerse(poem, index, utteranceId)
        }
    }

    private fun scheduleTimedVerse(poem: HafezPoem, index: Int, expectedUtteranceId: String) {
        val couplet = poem.verses.getOrNull(index) ?: return
        val baseChars = (couplet.firstHemistich.length + couplet.secondHemistich.length).coerceAtLeast(30)
        val baseMs = (baseChars * 95L).coerceIn(5000L, 9500L)
        val speedFactor = (DEFAULT_RATE / speechRate.coerceIn(MIN_RATE, MAX_RATE)).coerceIn(0.65f, 1.55f)
        val durationMs = (baseMs * speedFactor).toLong().coerceIn(3800L, 12000L)

        advanceJob = scope.launch {
            delay(durationMs)
            if (currentUtteranceId == expectedUtteranceId && _state.value.isPlaying) {
                advanceToNextVerse(poem)
            }
        }
    }

    private fun handleVerseFinished(utteranceId: String?) {
        val poem = activePoem ?: return
        val current = _state.value
        if (!current.isPlaying || utteranceId == null || utteranceId != currentUtteranceId) return

        // Natural breath pause between couplets for calm poetic delivery
        val pauseMs = (1100f / speechRate.coerceIn(0.6f, 1.25f)).toLong().coerceIn(850L, 1800L)
        cancelPendingAdvance()
        advanceJob = scope.launch {
            delay(pauseMs)
            if (utteranceId == currentUtteranceId && _state.value.isPlaying) {
                advanceToNextVerse(poem)
            }
        }
    }

    private fun handleVerseError(utteranceId: String?) {
        val poem = activePoem ?: return
        val current = _state.value
        if (!current.isPlaying || utteranceId == null || utteranceId != currentUtteranceId) return
        // Fall back smoothly to timed reading pace instead of rushing or stalling silently
        scheduleTimedVerse(poem, current.currentVerseIndex, utteranceId)
    }

    private fun advanceToNextVerse(poem: HafezPoem) {
        val current = _state.value
        if (!current.isPlaying) return
        val index = current.currentVerseIndex
        if (current.repeatCurrentVerse && index in poem.verses.indices) {
            speakOrTimeVerse(poem, index)
            return
        }
        val next = index + 1
        if (next < poem.verses.size) {
            _state.value = current.copy(currentVerseIndex = next)
            speakOrTimeVerse(poem, next)
        } else {
            currentUtteranceId = null
            _state.value = current.copy(isPlaying = false, currentVerseIndex = -1)
        }
    }

    fun release() {
        cancelPendingAdvance()
        currentUtteranceId = null
        scope.cancel()
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
        }
    }

    companion object {
        const val MIN_RATE = 0.55f
        const val MAX_RATE = 1.25f
        const val DEFAULT_RATE = 0.82f

        private val PERSIAN_LANGUAGE_CODES = setOf("fa", "pes", "fas")

        private const val NOTE_MISSING_PERSIAN_VOICE =
            "بسته صوتی فارسی روی این دستگاه نصب نیست؛ فعلاً شعرخوانی آرام با زمان‌بندی مطالعه فعال است. برای شنیدن صدای گوینده فارسی، بسته صوتی را نصب کنید."

        private const val NOTE_ENGINE_UNAVAILABLE =
            "موتور گفتار فارسی روی این دستگاه فعال نیست؛ فعلاً شعرخوانی آرام با زمان‌بندی مطالعه فعال است."
    }
}
