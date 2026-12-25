package com.example.ui.util

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

class SpeechController(context: Context) {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    private var isReady = false

    private val _speakingMessageId = MutableStateFlow<Long?>(null)
    val speakingMessageId: StateFlow<Long?> = _speakingMessageId.asStateFlow()

    init {
        tts = TextToSpeech(appContext) { status ->
            isReady = status == TextToSpeech.SUCCESS
            if (isReady) {
                tts?.language = Locale.getDefault()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        _speakingMessageId.value = null
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        _speakingMessageId.value = null
                    }
                })
            }
        }
    }

    fun speak(messageId: Long, text: String, rate: Float = 1.0f) {
        if (!isReady) return
        val cleaned = text
            .replace(Regex("```[\\s\\S]*?```"), "Code block omitted.")
            .replace("[Sample Preview — Connect Firebase AI Logic for live Gemini responses]", "")
            .trim()
        if (cleaned.isEmpty()) return
        tts?.setSpeechRate(rate.coerceIn(0.6f, 1.6f))
        _speakingMessageId.value = messageId
        tts?.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, "wild_msg_$messageId")
    }

    fun stop() {
        tts?.stop()
        _speakingMessageId.value = null
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _speakingMessageId.value = null
    }
}
