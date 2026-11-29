package com.example.audio

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

interface BalloonTextToSpeechController {
    fun speak(text: String): Boolean
    fun stop()
    fun shutdown()
}

/** Android TextToSpeech adapter used by the production application. */
class ArabicTtsHelper(context: Context) : BalloonTextToSpeechController {

    private var tts: TextToSpeech? = null
    private var isReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale("ar", "SA"))
                isReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
                tts?.setSpeechRate(0.82f)
                tts?.setPitch(1.03f)
            } else {
                Log.w("ArabicTtsHelper", "TTS init failed with status=$status")
                isReady = false
            }
        }
    }

    override fun speak(text: String): Boolean {
        val engine = tts ?: return false
        if (!isReady) return false
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_${System.currentTimeMillis()}")
        return true
    }

    override fun stop() {
        tts?.stop()
    }

    override fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isReady = false
    }
}
