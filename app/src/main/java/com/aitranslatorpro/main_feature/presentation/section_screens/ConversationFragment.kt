package com.aitranslatorpro.main_feature.presentation.section_screens

import android.graphics.Color
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.core.widget.ImageViewCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResultListener
import androidx.lifecycle.lifecycleScope
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentConversationBinding
import com.aitranslatorpro.databinding.ItemConversationIncomingBinding
import com.aitranslatorpro.databinding.ItemConversationOutgoingBinding
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.repository.SavedTranslationRepository
import com.aitranslatorpro.main_feature.domain.repository.TranslationRepository
import com.aitranslatorpro.main_feature.presentation.selection_screens.ChooseLanguageFragment
import com.aitranslatorpro.utilis.TextSpeaker
import com.aitranslatorpro.utilis.VoiceInput
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.navigateTo
import com.aitranslatorpro.utilis.setFlag
import com.aitranslatorpro.utilis.toast
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject

/**
 * Talking Translator: two people, two languages. Tap a microphone, speak, and the
 * translation appears as a message and is read out loud in the other language.
 */
class ConversationFragment : Fragment() {

    private val repository: TranslationRepository by inject()
    private val savedRepository: SavedTranslationRepository by inject()

    private var _binding: FragmentConversationBinding? = null
    private val binding get() = _binding!!

    private var from = TranslationLanguage.ENGLISH
    private var to = TranslationLanguage.SPANISH
    private var speaker: TextSpeaker? = null

    /** One spoken line. [translation] is null while it is still being translated. */
    private data class Message(
        val spokenIn: TranslationLanguage,
        val translatedTo: TranslationLanguage,
        val source: String,
        var translation: String?,
        val fromSide: Boolean,
        var saved: Boolean = false
    )

    private val messages = mutableListOf<Message>()

    private val voiceFrom = VoiceInput(this, { from.locale }) { handleSpeech(it, true) }
    private val voiceTo = VoiceInput(this, { to.locale }) { handleSpeech(it, false) }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentConversationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        savedInstanceState?.let {
            from = byCode(it.getString(KEY_FROM)) ?: from
            to = byCode(it.getString(KEY_TO)) ?: to
        }
        speaker = TextSpeaker(requireContext())
        setupNavigation()
        showLanguages()
        renderMessages()
        // Keep the background edge-to-edge and pad the content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout() or WindowInsetsCompat.Type.ime()
            )
            v.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun byCode(code: String?) = TranslationLanguage.entries.firstOrNull { it.code == code }

    private fun setupNavigation() {
        binding.btnBack.setOnClickListener { navigateBack() }
        wireVoice(voiceFrom, true)
        wireVoice(voiceTo, false)
        binding.btnSpeakEnglish.setOnClickListener {
            if (voiceFrom.isListening) voiceFrom.stop() else voiceFrom.start()
        }
        binding.btnSpeakSpanish.setOnClickListener {
            if (voiceTo.isListening) voiceTo.stop() else voiceTo.start()
        }
        binding.btnLangFrom.setOnClickListener { pick(RESULT_FROM) }
        binding.btnLangTo.setOnClickListener { pick(RESULT_TO) }
        parentFragmentManager.setFragmentResultListener(RESULT_FROM, viewLifecycleOwner) { _, b ->
            byCode(b.getString(ChooseLanguageFragment.KEY_CODE))?.let { from = it; showLanguages() }
        }
        parentFragmentManager.setFragmentResultListener(RESULT_TO, viewLifecycleOwner) { _, b ->
            byCode(b.getString(ChooseLanguageFragment.KEY_CODE))?.let { to = it; showLanguages() }
        }
    }

    /** Shows what is being heard live and which microphone is active. */
    private fun wireVoice(voice: VoiceInput, fromSide: Boolean) {
        voice.onPartial = { text ->
            if (_binding != null) {
                binding.tvLive.text = text
                binding.tvLive.visibility = View.VISIBLE
            }
        }
        voice.onListening = { on -> if (_binding != null) showListening(on, fromSide) }
    }

    private fun showListening(on: Boolean, fromSide: Boolean) {
        val other = if (fromSide) binding.btnSpeakSpanish else binding.btnSpeakEnglish
        val label = if (fromSide) binding.tvTapFrom else binding.tvTapTo
        label.setText(if (on) R.string.conversation_listening else R.string.conversation_tap_english)
        other.alpha = if (on) 0.4f else 1f
        other.isEnabled = !on
        binding.tvLive.text = ""
        if (!on) binding.tvLive.visibility = View.GONE
    }

    private fun pick(resultKey: String) {
        navigateTo(
            R.id.chooseLanguageFragment,
            bundleOf(ChooseLanguageFragment.ARG_RESULT_KEY to resultKey)
        )
    }

    private fun showLanguages() {
        binding.ivFlagFrom.setFlag(from)
        binding.tvLangFrom.text = from.localizedName
        binding.ivFlagTo.setFlag(to)
        binding.tvLangTo.text = to.localizedName
    }

    /** Adds the heard line right away, then translates it and reads the result out loud. */
    private fun handleSpeech(text: String, fromSide: Boolean) {
        val spokenIn = if (fromSide) from else to
        val target = if (fromSide) to else from
        if (spokenIn == target) {
            toast(R.string.conversation_same_language)
            return
        }
        val message = Message(spokenIn, target, text, null, fromSide)
        messages += message
        renderMessages()
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                message.translation = repository.translate(text, spokenIn, target) {
                    toast(R.string.translation_downloading_model)
                }
                renderMessages()
                play(message)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                messages -= message
                renderMessages()
                toast(R.string.multi_failed)
            }
        }
    }

    private fun play(message: Message) {
        val translation = message.translation ?: return
        if (speaker?.speak(translation, message.translatedTo.displayName) != true) {
            toast(R.string.toast_speech_not_ready)
        }
    }

    private fun save(message: Message, button: ImageButton) {
        val translation = message.translation ?: return
        viewLifecycleOwner.lifecycleScope.launch {
            val saved = savedRepository.save(
                sourceText = message.source,
                translatedText = translation,
                sourceLanguage = message.spokenIn.displayName,
                targetLanguage = message.translatedTo.displayName,
                kind = SavedKind.VOICE
            )
            message.saved = true
            tintHeart(button, true, message.fromSide)
            toast(if (saved) R.string.translation_saved else R.string.translation_already_saved)
        }
    }

    private fun tintHeart(button: ImageButton, saved: Boolean, incoming: Boolean) {
        val color = when {
            saved -> Color.parseColor("#FFE5484D")
            incoming -> requireContext().getColor(R.color.conversation_speaker_incoming)
            else -> Color.WHITE
        }
        ImageViewCompat.setImageTintList(button, android.content.res.ColorStateList.valueOf(color))
    }

    private fun renderMessages() {
        val hasMessages = messages.isNotEmpty()
        binding.emptyState.root.visibility = if (hasMessages) View.GONE else View.VISIBLE
        binding.scrollMessages.visibility = if (hasMessages) View.VISIBLE else View.GONE
        binding.messagesContainer.removeAllViews()
        messages.forEach { m ->
            val translation = m.translation ?: getString(R.string.conversation_translating)
            val ready = m.translation != null
            if (m.fromSide) {
                val item = ItemConversationIncomingBinding.inflate(layoutInflater, binding.messagesContainer, false)
                item.tvBadge.text = m.spokenIn.code.uppercase()
                item.tvSource.text = m.source
                item.tvTranslation.text = translation
                item.actions.visibility = if (ready) View.VISIBLE else View.GONE
                item.btnPlay.setOnClickListener { play(m) }
                item.btnSave.setOnClickListener { save(m, item.btnSave) }
                tintHeart(item.btnSave, m.saved, true)
                binding.messagesContainer.addView(item.root)
            } else {
                val item = ItemConversationOutgoingBinding.inflate(layoutInflater, binding.messagesContainer, false)
                item.tvBadge.text = m.spokenIn.code.uppercase()
                item.tvSource.text = m.source
                item.tvTranslation.text = translation
                item.actions.visibility = if (ready) View.VISIBLE else View.GONE
                item.btnPlay.setOnClickListener { play(m) }
                item.btnSave.setOnClickListener { save(m, item.btnSave) }
                tintHeart(item.btnSave, m.saved, false)
                binding.messagesContainer.addView(item.root)
            }
        }
        binding.scrollMessages.post { _binding?.scrollMessages?.fullScroll(View.FOCUS_DOWN) }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(KEY_FROM, from.code)
        outState.putString(KEY_TO, to.code)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        voiceFrom.release()
        voiceTo.release()
        speaker?.shutdown()
        speaker = null
        _binding = null
    }

    private companion object {
        const val RESULT_FROM = "conversation_from"
        const val RESULT_TO = "conversation_to"
        const val KEY_FROM = "from"
        const val KEY_TO = "to"
    }
}
