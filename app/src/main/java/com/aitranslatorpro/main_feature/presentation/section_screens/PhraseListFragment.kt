package com.aitranslatorpro.main_feature.presentation.section_screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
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
import com.aitranslatorpro.databinding.FragmentPhraseListBinding
import com.aitranslatorpro.databinding.ItemPhraseBinding
import com.aitranslatorpro.main_feature.domain.entity.PhraseCategory
import com.aitranslatorpro.main_feature.domain.entity.PhraseItem
import com.aitranslatorpro.main_feature.domain.view_model.PhraseListViewModel
import com.aitranslatorpro.utilis.TextSpeaker
import com.aitranslatorpro.utilis.copyToClipboard
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.openChooseLanguage
import com.aitranslatorpro.utilis.shareText
import com.aitranslatorpro.utilis.toast
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/** Phrase list: common phrases by category, translated on the device. */
class PhraseListFragment : Fragment() {

    private val viewModel: PhraseListViewModel by viewModel()
    private var speaker: TextSpeaker? = null

    private var _binding: FragmentPhraseListBinding? = null
    private val binding get() = _binding!!

    private val tabs get() = mapOf(
        PhraseCategory.GREETING to binding.tabGreeting,
        PhraseCategory.LANGUAGE to binding.tabLanguage,
        PhraseCategory.MONEY to binding.tabMoney,
        PhraseCategory.GENERAL to binding.tabGeneral,
        PhraseCategory.BASICS to binding.tabBasics
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPhraseListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        speaker = TextSpeaker(requireContext())
        setupActions()
        observeViewModel()
        // Keep the background edge-to-edge and pad the content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(bars.left, bars.top, bars.right, 0)
            binding.scroll.updatePadding(bottom = bars.bottom)
            insets
        }
    }

    private fun setupActions() {
        binding.btnBack.setOnClickListener { navigateBack() }
        binding.btnLanguagePair.setOnClickListener { openChooseLanguage(false) }
        tabs.forEach { (category, tab) -> tab.setOnClickListener { viewModel.selectCategory(category) } }
        binding.etSearch.doAfterTextChanged { viewModel.search(it?.toString().orEmpty()) }
    }

    private fun observeViewModel() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.category.collect(::showCategory) }
                launch {
                    viewModel.target.collect {
                        binding.tvPairSource.text = getString(R.string.language_code_english)
                        binding.tvPairTarget.text = it.code.replaceFirstChar { c -> c.uppercase() }
                    }
                }
                launch {
                    combine(viewModel.phrases, viewModel.savedKeys) { items, keys -> items to keys }
                        .collect { (items, keys) -> showPhrases(items, keys) }
                }
            }
        }
    }

    private fun showCategory(category: PhraseCategory) {
        tabs.forEach { (c, tab) ->
            val active = c == category
            tab.setBackgroundResource(
                if (active) R.drawable.bg_phrase_tab_active else R.drawable.bg_phrase_tab
            )
            TextViewCompat.setTextAppearance(
                tab,
                if (active) R.style.TextAppearance_App_PhraseTab_Active
                else R.style.TextAppearance_App_PhraseTab
            )
        }
        binding.tvCategoryTitle.setText(category.titleRes)
    }

    private fun showPhrases(items: List<PhraseItem>, savedKeys: Map<String, Long>) {
        binding.tvPhraseCount.text = getString(R.string.phrase_count_format, items.size)
        val list = binding.phraseList
        list.removeAllViews()
        if (items.isEmpty()) {
            val empty = TextView(requireContext())
            empty.setText(R.string.phrase_none_found)
            list.addView(empty)
            return
        }
        val category = getString(viewModel.category.value.titleRes)
        val language = viewModel.target.value
        items.forEachIndexed { index, item ->
            val card = ItemPhraseBinding.inflate(layoutInflater, list, false)
            card.tvNumber.text = (index + 1).toString().padStart(2, '0')
            card.tvCategory.text = category
            card.tvSource.text = item.source
            card.tvLanguage.text = language.localizedName
            val translation = item.translation
            card.tvTranslation.text = translation ?: getString(
                if (item.failed) R.string.phrase_failed else R.string.phrase_translating
            )
            card.btnListen.setOnClickListener {
                if (translation != null && speaker?.speak(translation, language.displayName) != true) {
                    toast(R.string.toast_speech_not_ready)
                }
            }
            card.btnCopy.setOnClickListener { if (translation != null) copyToClipboard(translation) }
            card.btnShare.setOnClickListener { if (translation != null) shareText(translation) }
            val savedId = if (translation != null) savedKeys["${item.source}|$translation"] else null
            val isSaved = savedId != null
            card.btnSave.setImageResource(if (isSaved) R.drawable.ic_phrase_saved else R.drawable.ic_phrase)
            card.btnSave.imageTintList = if (isSaved) null else android.content.res.ColorStateList.valueOf(requireContext().getColor(R.color.phrase_text_secondary))
            card.btnSave.setOnClickListener {
                if (savedId != null) {
                    viewModel.unsave(savedId)
                    return@setOnClickListener
                }
                viewModel.save(item) { saved ->
                    if (isAdded) toast(if (saved) R.string.phrase_saved else R.string.phrase_already_saved)
                }
            }
            if (item.failed) card.root.setOnClickListener { viewModel.retry() }
            list.addView(card.root)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        speaker?.shutdown()
        speaker = null
        _binding = null
    }
}
