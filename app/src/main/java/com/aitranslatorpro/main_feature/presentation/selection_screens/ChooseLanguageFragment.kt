package com.aitranslatorpro.main_feature.presentation.selection_screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.aitranslatorpro.databinding.FragmentChooseLanguageBinding
import com.aitranslatorpro.main_feature.domain.view_model.ChooseLanguageViewModel
import com.aitranslatorpro.main_feature.presentation.adapters.LanguageAdapter
import com.aitranslatorpro.utilis.navigateBack
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/**
 * Choose Language: pick the source or target language. Pass [ARG_FOR_SOURCE] to say which
 * side is being chosen; the choice is saved and the screen closes.
 */
class ChooseLanguageFragment : Fragment() {

    private val viewModel: ChooseLanguageViewModel by viewModel {
        parametersOf(arguments?.getBoolean(ARG_FOR_SOURCE, false) ?: false)
    }

    private var _binding: FragmentChooseLanguageBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChooseLanguageBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnBack.setOnClickListener { navigateBack() }
        val resultKey = arguments?.getString(ARG_RESULT_KEY)
        val multi = (arguments?.getBoolean(ARG_MULTI, false) ?: false) || resultKey != null
        if (multi) binding.tvTitle.setText(com.aitranslatorpro.R.string.multi_translate_to)
        val adapter = LanguageAdapter(viewModel.languages) { language ->
            if (multi) {
                parentFragmentManager.setFragmentResult(
                    resultKey ?: RESULT_MULTI, androidx.core.os.bundleOf(KEY_CODE to language.code)
                )
                navigateBack()
            } else {
                viewModel.pick(language) { navigateBack() }
            }
        }
        binding.etSearch.doAfterTextChanged { adapter.filter(it?.toString().orEmpty()) }
        binding.rvLanguages.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLanguages.adapter = adapter
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.selected.collect { if (!multi) adapter.selected = it }
            }
        }
        // Keep the background edge-to-edge and pad the content below/above the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvLanguages.adapter = null
        _binding = null
    }

    companion object {
        const val ARG_FOR_SOURCE = "forSource"
        const val ARG_MULTI = "multi"
        const val ARG_RESULT_KEY = "result_key"
        const val RESULT_MULTI = "multi_language_picked"
        const val KEY_CODE = "code"
    }
}
