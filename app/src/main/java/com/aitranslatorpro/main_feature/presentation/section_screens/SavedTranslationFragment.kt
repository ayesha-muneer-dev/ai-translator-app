package com.aitranslatorpro.main_feature.presentation.section_screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import android.widget.TextView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentSavedTranslationBinding
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.main_feature.presentation.adapters.SavedTranslationAdapter
import com.aitranslatorpro.main_feature.domain.view_model.SavedTranslationViewModel
import com.aitranslatorpro.utilis.TextSpeaker
import com.aitranslatorpro.utilis.confirmDelete
import com.aitranslatorpro.utilis.copyToClipboard
import com.aitranslatorpro.utilis.toast
import androidx.core.widget.TextViewCompat
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/** Saved translations stored in Room, filtered by All / Text / Voice / Camera. */
class SavedTranslationFragment : Fragment() {

    private val viewModel: SavedTranslationViewModel by viewModel()

    private var speaker: TextSpeaker? = null

    private var _binding: FragmentSavedTranslationBinding? = null
    private val binding get() = _binding!!

    private val adapter = SavedTranslationAdapter(
        onListen = { item ->
            if (speaker?.speak(item.translatedText, item.targetLanguage) != true) {
                toast(R.string.toast_speech_not_ready)
            }
        },
        onCopy = { copyToClipboard(it.translatedText) },
        onLongClick = { item -> confirmDelete(R.string.delete_translation_title) { viewModel.delete(item) } }
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSavedTranslationBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        speaker = TextSpeaker(requireContext())
        binding.rvSaved.layoutManager = LinearLayoutManager(requireContext())
        binding.rvSaved.adapter = adapter

        binding.tabAll.setOnClickListener { viewModel.setKind(null) }
        binding.tabText.setOnClickListener { viewModel.setKind(SavedKind.TEXT) }
        binding.tabVoice.setOnClickListener { viewModel.setKind(SavedKind.VOICE) }
        binding.tabCamera.setOnClickListener { viewModel.setKind(SavedKind.CAMERA) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.items.collect {
                        adapter.submitList(it)
                        binding.tvEmpty.visibility = if (it.isEmpty()) View.VISIBLE else View.GONE
                    }
                }
                launch { viewModel.kind.collect(::showKind) }
            }
        }
        // Keep the background edge-to-edge and pad the content below/above the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(bars.left, bars.top, bars.right, 0)
            binding.scroll.updatePadding(bottom = bars.bottom)
            insets
        }
    }

    private fun showKind(kind: SavedKind?) {
        styleTab(binding.tabAll, kind == null)
        styleTab(binding.tabText, kind == SavedKind.TEXT)
        styleTab(binding.tabVoice, kind == SavedKind.VOICE)
        styleTab(binding.tabCamera, kind == SavedKind.CAMERA)
    }

    private fun styleTab(tab: TextView, active: Boolean) {
        tab.setBackgroundResource(if (active) R.drawable.bg_saved_tab_active else R.drawable.bg_saved_tab)
        TextViewCompat.setTextAppearance(
            tab,
            if (active) R.style.TextAppearance_App_SavedTab_Active else R.style.TextAppearance_App_SavedTab
        )
        // Re-apply the padding that the background change resets.
        tab.setPadding(
            resources.getDimensionPixelSize(R.dimen.saved_tab_padding_horizontal),
            resources.getDimensionPixelSize(R.dimen.saved_tab_padding_vertical),
            resources.getDimensionPixelSize(R.dimen.saved_tab_padding_horizontal),
            resources.getDimensionPixelSize(R.dimen.saved_tab_padding_vertical)
        )
    }

    override fun onDestroyView() {
        super.onDestroyView()
        speaker?.shutdown()
        speaker = null
        binding.rvSaved.adapter = null
        _binding = null
    }
}
