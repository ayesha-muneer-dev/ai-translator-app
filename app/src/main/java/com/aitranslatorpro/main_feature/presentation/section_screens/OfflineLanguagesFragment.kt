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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentOfflineLanguagesBinding
import com.aitranslatorpro.databinding.ItemOfflineLanguageBinding
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.main_feature.domain.view_model.OfflineLanguagesViewModel
import com.aitranslatorpro.main_feature.domain.view_model.OfflineState
import com.aitranslatorpro.utilis.confirmDelete
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.toast
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/** Offline Languages: download or delete the translation models stored on the device. */
class OfflineLanguagesFragment : Fragment() {

    private val viewModel: OfflineLanguagesViewModel by viewModel()

    private var _binding: FragmentOfflineLanguagesBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOfflineLanguagesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnBack.setOnClickListener { navigateBack() }
        binding.switchWifiOnly.isChecked = wifiOnly()
        binding.switchWifiOnly.setOnCheckedChangeListener { _, on ->
            prefs().edit().putBoolean(KEY_WIFI_ONLY, on).apply()
        }
        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch { viewModel.state.collect(::render) }
                launch {
                    var seen = viewModel.failures.value
                    viewModel.failures.collect {
                        if (it != seen) toast(R.string.offline_download_failed)
                        seen = it
                    }
                }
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

    private fun prefs() = requireContext().getSharedPreferences("app_prefs", android.content.Context.MODE_PRIVATE)

    private fun wifiOnly() = prefs().getBoolean(KEY_WIFI_ONLY, false)

    private fun render(state: OfflineState) {
        binding.tvDownloadedCount.text = resources.getQuantityString(
            R.plurals.offline_languages_count, state.downloaded.size, state.downloaded.size
        )
        binding.downloadedList.removeAllViews()
        binding.availableList.removeAllViews()
        TranslationLanguage.sorted().forEach { language ->
            val isDownloaded = language in state.downloaded
            val row = ItemOfflineLanguageBinding.inflate(
                layoutInflater,
                if (isDownloaded) binding.downloadedList else binding.availableList,
                false
            )
            row.ivFlag.setFlag(language)
            row.tvName.text = language.localizedName
            val busy = language in state.downloading
            row.progress.visibility = if (busy) View.VISIBLE else View.GONE
            row.btnAction.visibility = if (busy) View.INVISIBLE else View.VISIBLE
            when {
                isDownloaded -> {
                    row.tvStatus.setText(R.string.offline_ready)
                    row.btnAction.setImageResource(R.drawable.ic_trash)
                    row.btnAction.contentDescription = getString(R.string.cd_delete_language)
                    row.btnAction.setOnClickListener {
                        confirmDelete(R.string.offline_delete_title) { viewModel.delete(language) }
                    }
                }
                else -> {
                    row.tvStatus.setText(
                        if (busy) R.string.offline_downloading else R.string.offline_download_size
                    )
                    row.btnAction.setImageResource(R.drawable.ic_download)
                    row.btnAction.contentDescription = getString(R.string.cd_download_language)
                    row.btnAction.setOnClickListener { viewModel.download(language, wifiOnly()) }
                }
            }
            (if (isDownloaded) binding.downloadedList else binding.availableList).addView(row.root)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        const val KEY_WIFI_ONLY = "offline_wifi_only"
    }
}
