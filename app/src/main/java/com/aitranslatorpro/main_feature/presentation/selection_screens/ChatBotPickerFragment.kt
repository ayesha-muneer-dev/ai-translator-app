package com.aitranslatorpro.main_feature.presentation.selection_screens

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
import com.aitranslatorpro.databinding.FragmentChatbotPickerBinding

/**
 * Bot picker: a grid of AI chat bots (Chat Assistant, Language Tutor, ...).
 * UI only: no click handling or navigation yet.
 */
class ChatBotPickerFragment : Fragment() {

    private var _binding: FragmentChatbotPickerBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentChatbotPickerBinding.inflate(inflater, container, false)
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
            v.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun setupNavigation() {
        binding.btnBack.setOnClickListener { navigateBack() }
        listOf(binding.cardChatAssistant, binding.cardLanguageTutor, binding.cardGrammarCoach, binding.cardSportsGuide, binding.cardTravelGuide, binding.cardBusinessExpert, binding.cardStudyHelper, binding.cardCookingExpert).forEach { it.setOnClickListener { navigateTo(R.id.chatBotFragment) } }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
