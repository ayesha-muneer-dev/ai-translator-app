package com.aitranslatorpro.utilis

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.widget.EditText
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import com.aitranslatorpro.R
import java.text.NumberFormat
import java.util.Locale

fun Fragment.toast(@StringRes messageId: Int) {
    Toast.makeText(requireContext(), messageId, Toast.LENGTH_SHORT).show()
}

/** Copies [text] to the clipboard and tells the user. */
fun Fragment.copyToClipboard(text: CharSequence, @StringRes doneMessage: Int = R.string.toast_copied) {
    if (text.isBlank()) {
        toast(R.string.toast_nothing_to_copy)
        return
    }
    val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("text", text))
    toast(doneMessage)
}

/** Opens the system share sheet with [text]. */
fun Fragment.shareText(text: CharSequence) {
    if (text.isBlank()) {
        toast(R.string.toast_nothing_to_share)
        return
    }
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text.toString())
    }
    startActivity(Intent.createChooser(intent, getString(R.string.share_chooser_title)))
}

/** Opens this app's store page so the user can rate it. */
fun Fragment.openAppRating() {
    val packageName = requireContext().packageName
    try {
        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")))
    } catch (e: ActivityNotFoundException) {
        try {
            startActivity(
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://play.google.com/store/apps/details?id=$packageName")
                )
            )
        } catch (e: ActivityNotFoundException) {
            toast(R.string.toast_store_unavailable)
        }
    }
}

/** Keeps [counter] showing "<length> / <max>" while the user types in this field. */
fun EditText.bindCharCounter(counter: TextView, max: Int) {
    val format = NumberFormat.getIntegerInstance(Locale.US)
    fun update() {
        counter.text = context.getString(
            R.string.char_counter_format,
            format.format(text?.length ?: 0),
            format.format(max)
        )
    }
    filters = filters + android.text.InputFilter.LengthFilter(max)
    doAfterTextChanged { update() }
    update()
}

/** Swaps the language names and flags of the two language pills. */
fun swapLanguages(
    sourceName: TextView,
    targetName: TextView,
    sourceFlag: ImageView,
    targetFlag: ImageView
) {
    val name = sourceName.text
    sourceName.text = targetName.text
    targetName.text = name
    val flag = sourceFlag.drawable
    sourceFlag.setImageDrawable(targetFlag.drawable)
    targetFlag.setImageDrawable(flag)
}

/** Reads text aloud with the device's text-to-speech engine. */
class TextSpeaker(context: Context) {

    private var ready = false
    private var pending: Pair<CharSequence, CharSequence>? = null
    private var tts: TextToSpeech? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ready = status == TextToSpeech.SUCCESS
            if (ready) {
                tts?.setAudioAttributes(
                    android.media.AudioAttributes.Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                pending?.let { (text, language) ->
                    pending = null
                    speak(text, language)
                }
            }
        }
    }

    /**
     * Reads [text] aloud in [languageName]. Waits for the engine if it is still starting.
     * @return false when [text] is blank, the engine failed, or it has no voice for that language.
     */
    fun speak(text: CharSequence, languageName: CharSequence): Boolean {
        val engine = tts
        if (engine == null || text.isBlank()) return false
        if (!ready) {
            pending = text to languageName
            return true
        }
        val result = engine.setLanguage(localeFor(languageName.toString()))
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) return false
        return engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "speak") == TextToSpeech.SUCCESS
    }

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    private fun localeFor(name: String): Locale =
        com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage.entries
            .firstOrNull { it.displayName.equals(name.trim(), ignoreCase = true) }?.locale
            ?: Locale.getDefault()
}

/**
 * Shows the "Delete?" popup and runs [onConfirm] only if the user taps Delete.
 * [titleRes] is the question, e.g. "Delete this task?".
 */
fun Fragment.confirmDelete(@StringRes titleRes: Int = R.string.delete_title, onConfirm: () -> Unit) {
    childFragmentManager.setFragmentResultListener(
        com.aitranslatorpro.core.component.ConfirmDeleteDialog.RESULT_KEY,
        viewLifecycleOwner
    ) { _, _ -> onConfirm() }
    com.aitranslatorpro.core.component.ConfirmDeleteDialog.newInstance(titleRes)
        .show(childFragmentManager, com.aitranslatorpro.core.component.ConfirmDeleteDialog.TAG)
}
