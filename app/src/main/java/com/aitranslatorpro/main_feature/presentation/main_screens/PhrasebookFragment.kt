package com.aitranslatorpro.main_feature.presentation.main_screens

import android.os.Bundle
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.navigateTo
import com.aitranslatorpro.R
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.aitranslatorpro.databinding.FragmentPhrasebookBinding

/**
 * Phrasebook screen (collection list). UI only: no click handling or data loading yet.
 */
class PhrasebookFragment : Fragment() {

    private var _binding: FragmentPhrasebookBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentPhrasebookBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupNavigation()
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

    private fun setupNavigation() {
        binding.btnBack.setOnClickListener { navigateBack() }
        binding.btnLanguagePair.setOnClickListener { navigateTo(R.id.chooseLanguageFragment) }
        listOf(binding.cardCollections, binding.rowEssentials, binding.rowTravelling, binding.rowMedical, binding.rowHotel, binding.rowRestaurant, binding.rowBar, binding.rowStore).forEach { it.setOnClickListener { navigateTo(R.id.phraseListFragment) } }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
