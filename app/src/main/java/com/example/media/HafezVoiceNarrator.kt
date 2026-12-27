package com.example.media

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.data.model.HafezPoem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class NarratorState(
    val isReady: Boolean = false,
    val persianVoiceAvailable: Boolean = false,
    val isPlaying: Boolean = false,
    val currentVerseIndex: Int = -1,
    val repeatCurrentVerse: Boolean = false,
    val activePoemId: String? = null,
    val statusNote: String? = null
)

class HafezVoiceNarrator(context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var activePoem: HafezPoem? = null
    private var speechRate: Float = 0.88f
    private var volume: Float = 1.0f

    private val _state = MutableStateFlow(NarratorState())
    val state: StateFlow<NarratorState> = _state.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val faLocale = Locale("fa", "IR")
            val result = tts?.setLanguage(faLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
            val persianOk = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED

            if (!persianOk) {
                // Fallback gracefully to system default so controls remain responsive
                tts?.setLanguage(Locale.getDefault())
            }

            tts?.setSpeechRate(speechRate)
            tts?.setPitch(0.95f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    handleVerseFinished(utteranceId)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _state.value = _state.value.copy(isPlaying = false)
                }
            })

            _state.value = _state.value.copy(
                isReady = true,
                persianVoiceAvailable = persianOk,
                statusNote = if (persianOk) null
                else "بسته صوتی فارسی روی این دستگاه نصب نیست؛ صدای پیش‌فرض دستگاه استفاده می‌شود."
            )
        } else {
            _state.value = _state.value.copy(
                isReady = false,
                statusNote = "سرویس تبدیل متن به گفتار روی این دستگاه در دسترس نیست."
            )
        }
    }

    fun updateSettings(rate: Float, vol: Float) {
        speechRate = rate.coerceIn(0.6f, 1.35f)
        volume = vol.coerceIn(0f, 1f)
        tts?.setSpeechRate(speechRate)
    }

    fun toggleRepeatVerse() {
        _state.value = _state.value.copy(repeatCurrentVerse = !_state.value.repeatCurrentVerse)
    }

    fun playPoem(poem: HafezPoem, startIndex: Int = 0) {
        if (!_state.value.isReady) return
        activePoem = poem
        val clamped = startIndex.coerceIn(0, (poem.verses.size - 1).coerceAtLeast(0))
        _state.value = _state.value.copy(
            activePoemId = poem.id,
            currentVerseIndex = clamped,
            isPlaying = true
        )
        speakVerse(poem, clamped)
    }

    fun pause() {
        tts?.stop()
        _state.value = _state.value.copy(isPlaying = false)
    }

    fun stop() {
        tts?.stop()
        _state.value = _state.value.copy(
            isPlaying = false,
            currentVerseIndex = -1
        )
    }

    private fun speakVerse(poem: HafezPoem, index: Int) {
        val couplet = poem.verses.getOrNull(index) ?: run {
            _state.value = _state.value.copy(isPlaying = false, currentVerseIndex = -1)
            return
        }
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume)
        }
        val utteranceId = "${poem.id}_$index"
        val spoken = "${couplet.firstHemistich}. ${couplet.secondHemistich}"
        tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    private fun handleVerseFinished(utteranceId: String?) {
        val poem = activePoem ?: return
        val current = _state.value
        if (!current.isPlaying || utteranceId == null) return

        val index = current.currentVerseIndex
        if (current.repeatCurrentVerse && index in poem.verses.indices) {
            speakVerse(poem, index)
            return
        }
        val next = index + 1
        if (next < poem.verses.size) {
            _state.value = current.copy(currentVerseIndex = next)
            speakVerse(poem, next)
        } else {
            _state.value = current.copy(isPlaying = false, currentVerseIndex = -1)
        }
    }

    fun release() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
        }
    }
}
