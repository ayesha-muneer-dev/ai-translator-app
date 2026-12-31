package com.aitranslatorpro.main_feature.presentation.section_screens

import com.aitranslatorpro.utilis.setFlag
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.fragment.app.setFragmentResultListener
import com.aitranslatorpro.main_feature.presentation.selection_screens.ChooseLanguageFragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentMultiTranslatorBinding
import com.aitranslatorpro.databinding.ItemMultiChipBinding
import com.aitranslatorpro.databinding.ItemMultiResultBinding
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.view_model.MultiResult
import com.aitranslatorpro.main_feature.domain.view_model.MultiTranslatorViewModel
import com.aitranslatorpro.utilis.TextSpeaker
import com.aitranslatorpro.utilis.VoiceInput
import com.aitranslatorpro.utilis.bindCharCounter
import com.aitranslatorpro.utilis.copyToClipboard
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.openChooseLanguage
import com.aitranslatorpro.utilis.toast
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/** Multi Translator: translates one text into several languages at once. */
class MultiTranslatorFragment : Fragment() {

    private val viewModel: MultiTranslatorViewModel by viewModel()
    private var speaker: TextSpeaker? = null

    private val voice = VoiceInput(this, { viewModel.source.value.locale }) { text ->
        binding.etSourceText.setText(text)
        binding.etSourceText.setSelection(text.length)
        translate()
    }

    private var _binding: FragmentMultiTranslatorBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentMultiTranslatorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        speaker = TextSpeaker(requireContext())
        setupActions()
        observeViewModel()
        // Keep the background edge-to-edge and pad the content below/above the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener { navigateBack() }
        binding.btnSourceLanguage.setOnClickListener { openChooseLanguage(true) }
        binding.btnMicrophone.setOnClickListener { voice.start() }
        binding.etSourceText.bindCharCounter(binding.tvCharCounter, 2000)
        binding.btnClear.setOnClickListener {
            binding.etSourceText.text.clear()
            viewModel.clear()
        }
        binding.btnSelectLanguages.setOnClickListener { pickLanguages() }
        parentFragmentManager.setFragmentResultListener(
            ChooseLanguageFragment.RESULT_MULTI, viewLifecycleOwner
        ) { _, bundle ->
            val code = bundle.getString(ChooseLanguageFragment.KEY_CODE)
            TranslationLanguage.entries.firstOrNull { it.code == code }?.let(viewModel::addTarget)
        }
        binding.btnTranslate.setOnClickListener { translate() }
    }

    private fun translate() {
        val text = binding.etSourceText.text.toString()
        when {
            text.isBlank() -> toast(R.string.translation_error_empty)
            viewModel.targets.value.none { it != viewModel.source.value } ->
                toast(R.string.multi_pick_none)
            else -> viewModel.translate(text)
        }
    }

    private fun pickLanguages() {
        openChooseLanguage(true, multi = true)
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.source.collect {
                        binding.tvSourceLanguage.text = it.localizedName
                        binding.ivSourceFlag.setFlag(it)
                    }
                }
                launch { viewModel.targets.collect(::showChips) }
                launch { viewModel.results.collect(::showResults) }
                launch {
                    viewModel.loading.collect {
                        binding.btnTranslate.isEnabled = !it && viewModel.targets.value.isNotEmpty()
                        binding.btnTranslate.alpha = if (it || viewModel.targets.value.isEmpty()) 0.45f else 1f
                    }
                }
            }
        }
    }

    private fun showChips(targets: List<TranslationLanguage>) {
        val count = targets.size
        binding.tvTranslateLabel.text =
            if (count > 1) getString(R.string.multi_translate_n, count) else getString(R.string.multi_translate_button)
        binding.btnTranslate.isEnabled = count > 0 && !viewModel.loading.value
        binding.btnTranslate.alpha = if (count > 0) 1f else 0.45f
        binding.chipContainer.removeAllViews()
        targets.forEach { language ->
            val chip = ItemMultiChipBinding.inflate(layoutInflater, binding.chipContainer, false)
            chip.ivFlag.setFlag(language)
            chip.tvName.text = language.localizedName
            chip.root.setOnClickListener { viewModel.removeTarget(language) }
            binding.chipContainer.addView(chip.root)
        }
    }

    private fun showResults(results: List<MultiResult>) {
        binding.resultsContainer.removeAllViews()
        results.forEach { result ->
            val card = ItemMultiResultBinding.inflate(layoutInflater, binding.resultsContainer, false)
            card.ivFlag.setFlag(result.language)
            card.tvName.text = result.language.localizedName
            val text = result.text
            card.tvResult.text = text ?: getString(
                if (result.failed) R.string.multi_failed else R.string.multi_translating
            )
            card.btnCopy.setOnClickListener { if (text != null) copyToClipboard(text) }
            card.btnListen.setOnClickListener {
                if (text != null && speaker?.speak(text, result.language.displayName) != true) {
                    toast(R.string.toast_speech_not_ready)
                }
            }
            binding.resultsContainer.addView(card.root)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        voice.release()
        speaker?.shutdown()
        speaker = null
        _binding = null
    }
}
