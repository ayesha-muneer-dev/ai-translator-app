package com.aitranslatorpro.main_feature.presentation.main_screens

import android.os.Bundle
import com.aitranslatorpro.utilis.showRateUsDialog
import com.aitranslatorpro.utilis.shareText
import com.aitranslatorpro.utilis.toast
import com.aitranslatorpro.utilis.AppLocale
import com.aitranslatorpro.utilis.navigateTo
import com.aitranslatorpro.R
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.aitranslatorpro.databinding.FragmentSettingsBinding

/**
 * Settings screen. UI only: no click handling yet.
 */
class SettingsFragment : Fragment() {

    private var _binding: FragmentSettingsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupNavigation()
        setupActions()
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

    private fun setupNavigation() {
        binding.rowLanguages.setOnClickListener { navigateTo(R.id.languageSelectFragment) }
        binding.rowShareApp.setOnClickListener {
            shareText(getString(R.string.share_app_message, "https://play.google.com/store/apps/details?id=${requireContext().packageName}"))
        }
        binding.tvLanguageSubtitle.text = AppLocale.current().nativeName
    }

    private fun setupActions() {
        binding.rowRateUs.setOnClickListener { showRateUsDialog() }
        binding.rowPrivacy.setOnClickListener { openPrivacy() }
    }

    private fun openPrivacy() {
        try {
            startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com")))
        } catch (e: android.content.ActivityNotFoundException) {
            toast(R.string.toast_link_unavailable)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
