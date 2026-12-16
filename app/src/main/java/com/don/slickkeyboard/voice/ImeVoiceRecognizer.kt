package com.don.slickkeyboard.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer

class ImeVoiceRecognizer(
    private val context: Context,
    private val onStateChanged: (VoiceState) -> Unit,
    private val onPartialText: (String) -> Unit,
    private val onFinalText: (String) -> Unit
) {
    sealed class VoiceState {
        object Idle : VoiceState()
        object Listening : VoiceState()
        data class Error(val message: String) : VoiceState()
    }

    private var speechRecognizer: SpeechRecognizer? = null
    private var isContinuousMode: Boolean = false
    private var userRequestedStop: Boolean = false
    private val mainHandler = Handler(Looper.getMainLooper())

    fun startListening(continuous: Boolean = false) {
        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                onStateChanged(VoiceState.Error("이 기기에서 음성 인식을 사용할 수 없습니다."))
                return@post
            }

            isContinuousMode = continuous
            userRequestedStop = false
            internalStart()
        }
    }

    private fun internalStart() {
        releaseRecognizer()

        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    onStateChanged(VoiceState.Listening)
                }

                override fun onBeginningOfSpeech() {}
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}

                override fun onError(error: Int) {
                    if (userRequestedStop) {
                        onStateChanged(VoiceState.Idle)
                        return
                    }
                    if (isContinuousMode && (error == SpeechRecognizer.ERROR_NO_MATCH || error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT)) {
                        mainHandler.postDelayed({ if (!userRequestedStop) internalStart() }, 150L)
                        return
                    }

                    val msg = when (error) {
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "마이크 권한을 먼저 허용해주세요."
                        SpeechRecognizer.ERROR_NO_MATCH -> "음성을 인식하지 못했습니다."
                        SpeechRecognizer.ERROR_NETWORK -> "네트워크 연결을 확인해주세요."
                        else -> "음성 인식 오류 ($error)"
                    }
                    onStateChanged(VoiceState.Error(msg))
                }

                override fun onResults(results: Bundle?) {
                    val raw = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    val processed = postProcessSpokenKorean(raw)
                    if (processed.isNotEmpty()) {
                        onFinalText(processed)
                    }

                    if (isContinuousMode && !userRequestedStop) {
                        mainHandler.postDelayed({ if (!userRequestedStop) internalStart() }, 150L)
                    } else {
                        onStateChanged(VoiceState.Idle)
                    }
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull().orEmpty()
                    if (partial.isNotEmpty()) {
                        onPartialText(partial)
                    }
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2800L)
            putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
        }

        speechRecognizer?.startListening(intent)
    }

    fun stopListening() {
        userRequestedStop = true
        isContinuousMode = false
        mainHandler.removeCallbacksAndMessages(null)
        if (Looper.myLooper() == Looper.getMainLooper()) {
            releaseRecognizer()
            onStateChanged(VoiceState.Idle)
        } else {
            mainHandler.post {
                releaseRecognizer()
                onStateChanged(VoiceState.Idle)
            }
        }
    }

    private fun releaseRecognizer() {
        try {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        }
        speechRecognizer = null
    }

    private fun postProcessSpokenKorean(raw: String): String {
        return raw
            .replace(Regex("\\s*마침표$"), ".")
            .replace(Regex("\\s*쉼표$"), ",")
            .replace(Regex("\\s*물음표$"), "?")
            .replace(Regex("\\s*느낌표$"), "!")
            .replace(Regex("\\s*줄바꿈$"), "\n")
            .trim()
    }
}
