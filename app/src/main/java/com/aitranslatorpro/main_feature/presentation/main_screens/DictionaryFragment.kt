package com.aitranslatorpro.main_feature.presentation.main_screens

import android.os.Bundle
import com.aitranslatorpro.utilis.VoiceInput
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.core.widget.TextViewCompat
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentDictionaryBinding
import com.aitranslatorpro.databinding.ItemDictionaryDefinitionBinding
import com.aitranslatorpro.databinding.ItemDictionaryRecentBinding
import com.aitranslatorpro.main_feature.domain.entity.DictionaryEntry
import com.aitranslatorpro.main_feature.domain.entity.DictionaryError
import com.aitranslatorpro.main_feature.domain.entity.DictionaryState
import com.aitranslatorpro.main_feature.domain.entity.DictionaryTab
import com.aitranslatorpro.main_feature.domain.view_model.DictionaryViewModel
import com.aitranslatorpro.utilis.TextSpeaker
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.showMicPermissionDialog
import com.aitranslatorpro.utilis.toast
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/** Dictionary: looks a word up online and shows definitions, synonyms and antonyms. */
class DictionaryFragment : Fragment() {

    private val viewModel: DictionaryViewModel by viewModel()

    private var speaker: TextSpeaker? = null

    private val voice = VoiceInput(this, { java.util.Locale.ENGLISH }) { text ->
        binding.etSearch.setText(text)
        binding.etSearch.setSelection(text.length)
        search(text)
    }
    private var shownEntry: DictionaryEntry? = null

    private var _binding: FragmentDictionaryBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDictionaryBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        speaker = TextSpeaker(requireContext())
        setupNavigation()
        setupSearch()
        observeViewModel()
        // Keep the background edge-to-edge and pad the content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(bars.left, bars.top, bars.right, 0)
            insets
        }
    }

    private fun setupNavigation() {
        binding.btnVoiceSearch.setOnClickListener { voice.start() }
    }

    private fun setupSearch() {
        binding.etSearch.imeOptions = EditorInfo.IME_ACTION_SEARCH
        binding.etSearch.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                search(binding.etSearch.text.toString())
                true
            } else {
                false
            }
        }
        binding.etSearch.doAfterTextChanged {
            if (it.isNullOrBlank()) viewModel.clear()
        }
        binding.tabDefinitions.setOnClickListener { viewModel.selectTab(DictionaryTab.DEFINITIONS) }
        binding.tabSynonyms.setOnClickListener { viewModel.selectTab(DictionaryTab.SYNONYMS) }
        binding.tabAntonyms.setOnClickListener { viewModel.selectTab(DictionaryTab.ANTONYMS) }
        binding.btnPlayWord.setOnClickListener {
            val word = shownEntry?.word.orEmpty()
            if (speaker?.speak(word, "English") != true) toast(R.string.toast_speech_not_ready)
        }
    }

    private fun search(word: String) {
        if (word.isBlank()) {
            toast(R.string.dictionary_enter_word)
            return
        }
        hideKeyboard()
        viewModel.search(word)
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect { render(it) } }
                launch { viewModel.tab.collect { showTab(it) } }
                launch { viewModel.recentWords.collect { showRecent(it) } }
            }
        }
    }

    private fun render(state: DictionaryState) {
        val recent = viewModel.recentWords.value
        binding.progress.visibility = if (state is DictionaryState.Loading) View.VISIBLE else View.GONE
        binding.recentState.root.visibility =
            if (state is DictionaryState.Idle && recent.isNotEmpty()) View.VISIBLE else View.GONE
        binding.emptyState.root.visibility = when {
            state is DictionaryState.Idle && recent.isEmpty() -> View.VISIBLE
            state is DictionaryState.Error && state.error == DictionaryError.NOT_FOUND -> View.VISIBLE
            else -> View.GONE
        }
        binding.resultState.visibility = if (state is DictionaryState.Result) View.VISIBLE else View.GONE

        val message = when (state) {
            is DictionaryState.Error -> when (state.error) {
                DictionaryError.NOT_FOUND -> getString(R.string.dictionary_not_found, state.word)
                DictionaryError.NO_INTERNET -> getString(R.string.dictionary_error_no_internet)
                DictionaryError.FAILED -> getString(R.string.dictionary_error_failed)
            }
            else -> null
        }
        binding.tvStatus.visibility = if (message == null) View.GONE else View.VISIBLE
        binding.tvStatus.text = message

        if (state is DictionaryState.Result) {
            shownEntry = state.entry
            binding.tvWord.text = state.entry.word
            binding.tvPhonetic.text = state.entry.phonetic
            binding.tvPhonetic.visibility =
                if (state.entry.phonetic.isBlank()) View.GONE else View.VISIBLE
            showEntries(state.entry, viewModel.tab.value)
        }
    }

    private fun showTab(tab: DictionaryTab) {
        styleTab(binding.tabDefinitions, tab == DictionaryTab.DEFINITIONS)
        styleTab(binding.tabSynonyms, tab == DictionaryTab.SYNONYMS)
        styleTab(binding.tabAntonyms, tab == DictionaryTab.ANTONYMS)
        shownEntry?.let { showEntries(it, tab) }
    }

    private fun styleTab(tab: TextView, active: Boolean) {
        tab.setBackgroundResource(
            if (active) R.drawable.bg_dictionary_tab_active else R.drawable.bg_dictionary_tab
        )
        TextViewCompat.setTextAppearance(
            tab,
            if (active) R.style.TextAppearance_App_DictionaryTab_Active
            else R.style.TextAppearance_App_DictionaryTab
        )
        tab.elevation = if (active) resources.getDimension(R.dimen.dictionary_tab_elevation) else 0f
    }

    private fun showRecent(words: List<String>) {
        val list = binding.recentState.recentList
        list.removeAllViews()
        words.forEach { word ->
            val row = ItemDictionaryRecentBinding.inflate(layoutInflater, list, false)
            row.tvRecentWord.text = word
            row.root.setOnClickListener {
                binding.etSearch.setText(word)
                binding.etSearch.setSelection(word.length)
                search(word)
            }
            list.addView(row.root)
        }
        render(viewModel.state.value)
    }

    private fun showEntries(entry: DictionaryEntry, tab: DictionaryTab) {
        val container = binding.entriesContainer
        container.removeAllViews()
        var first = true
        var any = false
        for (meaning in entry.meanings) {
            val words = when (tab) {
                DictionaryTab.DEFINITIONS -> emptyList()
                DictionaryTab.SYNONYMS -> meaning.synonyms
                DictionaryTab.ANTONYMS -> meaning.antonyms
            }
            if (tab != DictionaryTab.DEFINITIONS && words.isEmpty()) continue
            any = true
            if (!first) {
                layoutInflater.inflate(R.layout.item_dictionary_divider, container, true)
            }
            first = false
            val pos = layoutInflater.inflate(R.layout.item_dictionary_pos, container, false) as TextView
            pos.text = meaning.partOfSpeech.replaceFirstChar { it.uppercase() }
            container.addView(pos)
            if (tab == DictionaryTab.DEFINITIONS) {
                meaning.definitions.take(MAX_DEFINITIONS).forEachIndexed { index, def ->
                    val row = ItemDictionaryDefinitionBinding.inflate(layoutInflater, container, false)
                    row.tvNumber.text = (index + 1).toString()
                    row.tvDefinition.text = def.text
                    row.tvExample.visibility = if (def.example == null) View.GONE else View.VISIBLE
                    row.tvExample.text = def.example?.let { "“$it”" }
                    container.addView(row.root)
                }
            } else {
                val line = layoutInflater.inflate(R.layout.item_dictionary_words, container, false) as TextView
                line.text = words.take(MAX_WORDS).joinToString(", ")
                container.addView(line)
            }
        }
        if (!any) {
            val line = layoutInflater.inflate(R.layout.item_dictionary_words, container, false) as TextView
            line.setText(
                if (tab == DictionaryTab.SYNONYMS) R.string.dictionary_no_synonyms
                else R.string.dictionary_no_antonyms
            )
            container.addView(line)
        }
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(InputMethodManager::class.java)
        imm.hideSoftInputFromWindow(binding.etSearch.windowToken, 0)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        voice.release()
        speaker?.shutdown()
        speaker = null
        shownEntry = null
        _binding = null
    }

    private companion object {
        const val MAX_DEFINITIONS = 4
        const val MAX_WORDS = 12
    }
}
