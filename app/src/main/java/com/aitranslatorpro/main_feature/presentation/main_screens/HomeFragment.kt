package com.aitranslatorpro.main_feature.presentation.main_screens

import com.aitranslatorpro.utilis.setFlag
import android.os.Bundle
import org.koin.androidx.viewmodel.ext.android.viewModel
import kotlinx.coroutines.launch
import com.aitranslatorpro.utilis.VoiceInput
import com.aitranslatorpro.main_feature.presentation.section_screens.TextTranslatorFragment
import com.aitranslatorpro.main_feature.domain.view_model.LanguagePairViewModel
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.Lifecycle
import androidx.core.os.bundleOf
import com.aitranslatorpro.utilis.openChooseLanguage
import com.aitranslatorpro.utilis.navigateTo
import com.aitranslatorpro.R
import com.aitranslatorpro.core.config.RemoteConfigManager
import org.koin.android.ext.android.inject
import androidx.core.view.isVisible
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.aitranslatorpro.databinding.FragmentHomeBinding

/**
 * Home screen. UI only: no click handling or translation logic is wired up yet.
 */
class HomeFragment : Fragment() {

    private val pairViewModel: LanguagePairViewModel by viewModel()
    private val remoteConfig: RemoteConfigManager by inject()

    private val voice = VoiceInput(this, { pairViewModel.languages.value.first.locale }) { text ->
        openTranslator(text, SavedKind.VOICE)
    }

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupNavigation()
        setupActions()

        // Keep the background edge-to-edge and pad the content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            binding.scrollContent.updatePadding(
                left = bars.left,
                top = bars.top,
                right = bars.right,
                // The bottom bar already sits above the system navigation bar.
                bottom = 0
            )
            insets
        }
    }

    private fun setupNavigation() {
        binding.btnSourceLanguage.setOnClickListener { openChooseLanguage(true) }
        binding.btnTargetLanguage.setOnClickListener { openChooseLanguage(false) }
        binding.cardAiChat.setOnClickListener { navigateTo(R.id.chatBotPickerFragment) }
        binding.cardTalkingTranslator.setOnClickListener { navigateTo(R.id.conversationFragment) }
        binding.cardCamera.setOnClickListener { navigateTo(R.id.cameraFragment) }
        binding.cardDictionary.setOnClickListener { navigateTo(R.id.dictionaryFragment) }
        binding.cardDocumentTranslator.setOnClickListener { navigateTo(R.id.documentTranslatorFragment) }
        binding.cardPhrases.setOnClickListener { navigateTo(R.id.phrasebookFragment) }
    }

    private fun setupActions() {
        binding.btnSwapLanguages.setOnClickListener { pairViewModel.swap() }
        binding.btnVoiceInput.setOnClickListener { voice.start() }
        binding.btnSend.setOnClickListener {
            openTranslator(binding.etMessage.text.toString(), SavedKind.TEXT)
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    remoteConfig.flags.collect { flags ->
                        binding.cardAiChat.isVisible = flags.aiChat
                        binding.cardTalkingTranslator.isVisible = flags.talkingTranslator
                        binding.cardCamera.isVisible = flags.cameraTranslator
                        binding.cardDictionary.isVisible = flags.dictionary
                        binding.cardDocumentTranslator.isVisible = flags.documentTranslator
                        binding.cardPhrases.isVisible = flags.phrasebook
                    }
                }
                pairViewModel.languages.collect { (source, target) ->
                    binding.tvSourceLanguage.text = source.localizedName
                    binding.ivSourceFlag.setFlag(source)
                    binding.tvTargetLanguage.text = target.localizedName
                    binding.ivTargetFlag.setFlag(target)
                }
            }
        }
    }

    /** Opens the Text translator with [text] filled in and translated right away. */
    private fun openTranslator(text: String, kind: SavedKind) {
        val args = if (text.isBlank()) null else bundleOf(
            TextTranslatorFragment.ARG_TEXT to text.trim(),
            TextTranslatorFragment.ARG_KIND to kind.name
        )
        navigateTo(R.id.textTranslatorFragment, args)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        voice.release()
        _binding = null
    }
}
