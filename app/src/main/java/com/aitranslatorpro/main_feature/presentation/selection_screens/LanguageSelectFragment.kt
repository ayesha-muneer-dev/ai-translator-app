package com.aitranslatorpro.main_feature.presentation.selection_screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import androidx.recyclerview.widget.LinearLayoutManager
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentLanguageSelectBinding
import com.aitranslatorpro.main_feature.domain.entity.AppLanguage
import com.aitranslatorpro.main_feature.presentation.adapters.AppLanguageAdapter
import com.aitranslatorpro.utilis.AppLocale
import com.aitranslatorpro.utilis.navigateBack

/**
 * Choose the language the app is shown in. Opened once at first start (then Done goes to Home)
 * and later from Settings (then Done goes back).
 */
class LanguageSelectFragment : Fragment() {

    private var chosen: AppLanguage = AppLocale.current()

    private var _binding: FragmentLanguageSelectBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentLanguageSelectBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.rvLanguages.layoutManager = LinearLayoutManager(requireContext())
        binding.rvLanguages.adapter =
            AppLanguageAdapter(AppLanguage.entries, chosen) { chosen = it }
        binding.btnDone.setOnClickListener { done() }
        // Keep the background edge-to-edge and pad the content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private fun done() {
        val firstRun = arguments?.getBoolean(ARG_FIRST_RUN, false) == true
        AppLocale.markLanguageChosen(requireContext())
        // Go to the next screen first: applying a new language recreates the activity.
        if (firstRun) {
            findNavController().navigate(
                R.id.onboardingFragment,
                null,
                navOptions { popUpTo(R.id.languageSelectFragment) { inclusive = true } }
            )
        } else {
            navigateBack()
        }
        if (chosen != AppLocale.current()) AppLocale.apply(chosen)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvLanguages.adapter = null
        _binding = null
    }

    companion object {
        const val ARG_FIRST_RUN = "firstRun"
    }
}
