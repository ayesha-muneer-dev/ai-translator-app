package com.aitranslatorpro.main_feature.presentation.section_screens

import com.aitranslatorpro.utilis.setFlag
import android.os.Bundle
import org.koin.android.ext.android.inject
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import com.aitranslatorpro.utilis.decodeBitmap
import com.aitranslatorpro.main_feature.domain.repository.TextRecognitionRepository
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.PickVisualMediaRequest
import android.net.Uri
import com.aitranslatorpro.utilis.VoiceInput
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import androidx.core.widget.doAfterTextChanged
import com.aitranslatorpro.utilis.openChooseLanguage
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentTextTranslatorBinding
import com.aitranslatorpro.main_feature.domain.entity.TranslationError
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.entity.TranslationState
import com.aitranslatorpro.main_feature.domain.view_model.TextTranslatorViewModel
import com.aitranslatorpro.utilis.TextSpeaker
import com.aitranslatorpro.utilis.bindCharCounter
import com.aitranslatorpro.utilis.copyToClipboard
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.navigateTo
import com.aitranslatorpro.utilis.shareText
import com.aitranslatorpro.utilis.toast
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/**
 * Text Translator screen. It only shows the state held by [TextTranslatorViewModel]
 * and forwards the user's actions to it.
 */
class TextTranslatorFragment : Fragment() {

    private val viewModel: TextTranslatorViewModel by viewModel()

    private var speaker: TextSpeaker? = null

    /** How the text in the input box got there; saved with the translation. */
    private var inputKind = SavedKind.TEXT
    private var settingText = false

    private val recognizer: TextRecognitionRepository by inject()

    private val pickImage = registerForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) readImage(uri) }

    private val voice = VoiceInput(this, { viewModel.sourceLanguage.value.locale }) { text ->
        setInput(text, SavedKind.VOICE)
        viewModel.translate(text)
    }

    /** True while the result card shows a real translation (not a status or error message). */
    private var showingResult = true
    private var resultTextColor = 0

    private var _binding: FragmentTextTranslatorBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTextTranslatorBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        resultTextColor = binding.tvTranslatedText.currentTextColor
        setupNavigation()
        setupActions()
        observeViewModel()
        handleArguments(savedInstanceState)
        // Keep the background edge-to-edge and pad the content below/above the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun setupNavigation() {
        binding.btnBack.setOnClickListener { navigateBack() }
        binding.btnSourceLanguage.setOnClickListener { openChooseLanguage(true) }
        binding.btnTargetLanguage.setOnClickListener { openChooseLanguage(false) }
        binding.btnMicrophone.setOnClickListener { voice.start() }
        binding.btnCamera.setOnClickListener { navigateTo(R.id.cameraFragment) }
        binding.btnGallery.setOnClickListener {
            pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }

    private fun setupActions() {
        binding.etSourceText.bindCharCounter(binding.tvCharCounter, 5000)
        binding.etSourceText.doAfterTextChanged { if (!settingText) inputKind = SavedKind.TEXT }
        speaker = TextSpeaker(requireContext())

        binding.btnTranslate.setOnClickListener {
            viewModel.translate(binding.etSourceText.text.toString())
        }
        binding.btnSwapLanguages.setOnClickListener { swap() }
        binding.btnFavorite.setOnClickListener { saveTranslation() }
        binding.btnCopy.setOnClickListener {
            copyToClipboard(currentResult())
        }
        binding.btnShare.setOnClickListener {
            shareText(currentResult())
        }
        binding.btnListen.setOnClickListener {
            val spoken = speaker?.speak(currentResult(), viewModel.targetLanguage.value.displayName)
            if (spoken != true) toast(R.string.toast_speech_not_ready)
        }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch { viewModel.sourceLanguage.collect(::showSourceLanguage) }
                launch { viewModel.targetLanguage.collect(::showTargetLanguage) }
            }
        }
    }

    /** Reads the text in a gallery picture and translates it. */
    private fun readImage(uri: Uri) {
        toast(R.string.camera_reading_text)
        viewLifecycleOwner.lifecycleScope.launch {
            val bitmap = withContext(Dispatchers.IO) { requireContext().decodeBitmap(uri) }
            val text = try {
                bitmap?.let { recognizer.recognize(it, 0) }.orEmpty()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                null
            }
            when {
                text == null -> toast(R.string.camera_failed)
                text.isBlank() -> toast(R.string.camera_no_text)
                else -> {
                    val input = text.take(5000)
                    setInput(input, SavedKind.CAMERA)
                    viewModel.translate(input)
                }
            }
        }
    }

    /** Fills the input box from voice or camera without marking it as typed text. */
    private fun setInput(text: String, kind: SavedKind) {
        settingText = true
        binding.etSourceText.setText(text)
        binding.etSourceText.setSelection(text.length)
        settingText = false
        inputKind = kind
    }

    /** Text handed over by Home / Camera: show it and translate it straight away. */
    private fun handleArguments(savedInstanceState: Bundle?) {
        val text = arguments?.getString(ARG_TEXT)
        if (savedInstanceState != null || text.isNullOrBlank()) return
        val kind = SavedKind.entries.firstOrNull { it.name == arguments?.getString(ARG_KIND) }
            ?: SavedKind.TEXT
        setInput(text, kind)
        viewModel.translate(text)
    }

    private fun saveTranslation() {
        viewModel.saveCurrent(binding.etSourceText.text.toString(), inputKind) { saved ->
            when (saved) {
                true -> toast(R.string.translation_saved)
                false -> toast(R.string.translation_already_saved)
                null -> toast(R.string.translation_nothing_to_save)
            }
        }
    }

    /** Swaps the languages; the old translation becomes the new text to translate. */
    private fun swap() {
        val previousResult = currentResult()
        viewModel.swapLanguages()
        if (previousResult.isNotBlank()) {
            binding.etSourceText.setText(previousResult)
        }
        binding.tvTranslatedText.text = ""
    }

    private fun showSourceLanguage(language: TranslationLanguage) {
        binding.tvSourceLanguage.text = language.localizedName
        binding.tvInputLanguage.text = language.localizedName
        binding.ivSourceFlag.setFlag(language)
    }

    private fun showTargetLanguage(language: TranslationLanguage) {
        binding.tvTargetLanguage.text = language.localizedName
        binding.tvResultLanguage.text = language.localizedName
        binding.ivTargetFlag.setFlag(language)
    }

    private fun render(state: TranslationState) {
        val loading = state is TranslationState.Loading
        binding.btnTranslate.isEnabled = !loading
        binding.btnTranslate.alpha = if (loading) LOADING_ALPHA else 1f
        binding.progressTranslate.visibility = if (loading) View.VISIBLE else View.GONE
        binding.ivTranslateArrow.visibility = if (loading) View.GONE else View.VISIBLE

        when (state) {
            TranslationState.Idle -> Unit
            is TranslationState.Loading -> showStatus(
                if (state.downloadingModel) R.string.translation_downloading_model
                else R.string.translation_translating,
                R.color.translation_status
            )
            is TranslationState.Success -> {
                showingResult = true
                binding.tvTranslatedText.setTextColor(resultTextColor)
                binding.tvTranslatedText.text = state.text
            }
            is TranslationState.Error -> showStatus(
                when (state.error) {
                    TranslationError.EMPTY_INPUT -> R.string.translation_error_empty
                    TranslationError.NO_INTERNET -> R.string.translation_error_no_internet
                    TranslationError.FAILED -> R.string.translation_error_failed
                },
                R.color.translation_error
            )
        }
    }

    private fun showStatus(messageId: Int, colorId: Int) {
        showingResult = false
        binding.tvTranslatedText.setTextColor(ContextCompat.getColor(requireContext(), colorId))
        binding.tvTranslatedText.setText(messageId)
    }

    /** The translated text, or empty while a status/error message is showing. */
    private fun currentResult(): String =
        if (showingResult) binding.tvTranslatedText.text.toString() else ""

    override fun onDestroyView() {
        super.onDestroyView()
        voice.release()
        speaker?.shutdown()
        speaker = null
        _binding = null
    }

    companion object {
        const val ARG_TEXT = "text"
        const val ARG_KIND = "kind"

        private const val LOADING_ALPHA = 0.7f
    }
}
