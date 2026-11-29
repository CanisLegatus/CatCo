package com.catco.app.ui

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

class BritishVoice(context: Context) {
    private val handler = Handler(Looper.getMainLooper())
    private var closed = false
    private var speaker: TextToSpeech? = null

    var available by mutableStateOf(false)
        private set

    init {
        speaker = TextToSpeech(context.applicationContext) { status ->
            handler.post {
                if (!closed && status == TextToSpeech.SUCCESS) {
                    val engine = speaker
                    val best = engine?.voices?.filter {
                        it.locale.language == Locale.UK.language &&
                            it.locale.country == Locale.UK.country &&
                            !it.isNetworkConnectionRequired && "notInstalled" !in it.features.orEmpty()
                    }?.maxByOrNull { it.quality }
                    available = best != null && engine?.setVoice(best) == TextToSpeech.SUCCESS
                }
            }
        }
    }

    fun say(word: String) {
        if (available) speaker?.speak(word, TextToSpeech.QUEUE_FLUSH, null, word)
    }

    fun close() {
        closed = true
        speaker?.shutdown()
        speaker = null
    }
}
