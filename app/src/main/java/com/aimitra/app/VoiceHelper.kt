package com.aimitra.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import java.util.Locale

class VoiceHelper(
    private val context: Context,
    private val onText: (String) -> Unit,
    private val onProblem: (String) -> Unit,
    private val onListening: (Boolean) -> Unit
) {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("hi", "IN")
                tts?.setSpeechRate(0.95f)
                pickFemaleVoice()
                ttsReady = true
            }
        }
    }

    // Female Hindi voice choose karta hai; na mile to pitch badha deta hai
    private fun pickFemaleVoice() {
        val voices = tts?.voices?.filter { it.locale.language == "hi" } ?: emptyList()
        val female = voices.firstOrNull { it.name.contains("hia") }
            ?: voices.firstOrNull { it.name.contains("hid") }
            ?: voices.firstOrNull { it.name.contains("female", true) }
        if (female != null) {
            tts?.voice = female
            tts?.setPitch(1.0f)
        } else {
            tts?.setPitch(1.3f)
        }
    }

    fun startListening() {
        stopSpeaking()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onProblem("Is phone par bolne wali service nahi mili")
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { onListening(true) }
            override fun onResults(results: Bundle?) {
                onListening(false)
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                if (!text.isNullOrBlank()) onText(text)
            }
            override fun onError(error: Int) {
                onListening(false)
                onProblem("Suna nahi gaya, dobara try karo (code $error)")
            }
            override fun onEndOfSpeech() { onListening(false) }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
        }
        recognizer?.startListening(intent)
    }

    fun speak(text: String) {
        if (!ttsReady || text.isBlank()) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "aimitra")
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun release() {
        recognizer?.destroy()
        tts?.stop()
        tts?.shutdown()
    }
}
