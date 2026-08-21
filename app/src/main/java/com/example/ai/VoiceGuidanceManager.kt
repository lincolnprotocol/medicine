package com.example.ai

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

class VoiceGuidanceManager(context: Context) : TextToSpeech.OnInitListener {

    private var tts: TextToSpeech? = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.w("VoiceGuidanceManager", "Language US is not supported or missing data")
            } else {
                isInitialized = true
                tts?.setSpeechRate(0.92f) // slightly slower for senior clarity
                tts?.setPitch(1.05f)
            }
        } else {
            Log.e("VoiceGuidanceManager", "TextToSpeech initialization failed: $status")
        }
    }

    fun speak(text: String, queueMode: Int = TextToSpeech.QUEUE_FLUSH) {
        if (isInitialized) {
            tts?.speak(text, queueMode, null, "HavenVoice_${System.currentTimeMillis()}")
        }
    }

    fun speakDoseInstruction(medicationName: String, dosage: String, instruction: String) {
        val message = "Time to take your medication: $medicationName, dosage: $dosage. Instructions: $instruction. Please position your camera to verify swallowing."
        speak(message)
    }

    fun speakVerificationSuccess(medicationName: String) {
        val message = "Verification confirmed! Great job taking your $medicationName. Your Guardian Angel has been updated."
        speak(message)
    }

    fun stop() {
        tts?.stop()
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        isInitialized = false
    }
}
