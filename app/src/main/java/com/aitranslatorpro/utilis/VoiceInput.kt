package com.aitranslatorpro.utilis

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import com.aitranslatorpro.R
import com.aitranslatorpro.core.component.MicPermissionDialog
import java.util.Locale

/**
 * Speech-to-text for a fragment. [start] makes sure the microphone permission is granted
 * (showing the permission popup if not), listens once, and hands the heard text to [onText].
 * Call [release] from the fragment's onDestroyView.
 */
class VoiceInput(
    private val fragment: Fragment,
    private val locale: () -> Locale,
    private val onText: (String) -> Unit
) {

    /** Optional: live text while the person is still speaking. */
    var onPartial: ((String) -> Unit)? = null

    /** Optional: true when listening starts, false when it ends. When set, no "listening" toast is shown. */
    var onListening: ((Boolean) -> Unit)? = null

    var isListening = false
        private set

    /** Stops listening and delivers what was heard so far. */
    fun stop() {
        recognizer?.stopListening()
    }

    private fun setListening(on: Boolean) {
        if (isListening == on) return
        isListening = on
        onListening?.invoke(on)
    }


    private var recognizer: SpeechRecognizer? = null

    fun start() {
        val context = fragment.requireContext()
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            fragment.toast(R.string.voice_not_available)
            return
        }
        if (hasPermission(context)) {
            listen(context)
        } else {
            askPermission()
        }
    }

    fun release() {
        recognizer?.destroy()
        recognizer = null
        setListening(false)
    }

    private fun hasPermission(context: Context) = ContextCompat.checkSelfPermission(
        context, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    private fun askPermission() {
        val fm = fragment.childFragmentManager
        fm.setFragmentResultListener(
            MicPermissionDialog.RESULT_KEY,
            fragment.viewLifecycleOwner
        ) { _, result ->
            if (result.getBoolean(MicPermissionDialog.KEY_GRANTED)) {
                listen(fragment.requireContext())
            }
        }
        fragment.showMicPermissionDialog()
    }

    private fun listen(context: Context) {
        release()
        val speech = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = speech
        speech.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                setListening(false)
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isBlank()) fragment.toast(R.string.voice_no_match) else onText(text)
            }

            override fun onError(error: Int) {
                setListening(false)
                val message = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> R.string.voice_no_match
                    SpeechRecognizer.ERROR_NETWORK,
                    SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> R.string.voice_network_error
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> R.string.toast_mic_denied
                    else -> R.string.voice_failed
                }
                if (fragment.isAdded) fragment.toast(message)
            }

            override fun onReadyForSpeech(params: Bundle?) {
                setListening(true)
                if (onListening == null && fragment.isAdded) fragment.toast(R.string.voice_listening)
            }

            override fun onBeginningOfSpeech() = Unit
            override fun onRmsChanged(rmsdB: Float) = Unit
            override fun onBufferReceived(buffer: ByteArray?) = Unit
            override fun onEndOfSpeech() = Unit
            override fun onPartialResults(partialResults: Bundle?) {
                val text = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    .orEmpty()
                if (text.isNotBlank()) onPartial?.invoke(text)
            }
            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale().toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        speech.startListening(intent)
    }
}
