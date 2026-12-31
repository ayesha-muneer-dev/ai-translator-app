package com.aitranslatorpro.main_feature.presentation.section_screens

import android.os.Bundle
import org.koin.android.ext.android.inject
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import com.aitranslatorpro.utilis.toast
import com.aitranslatorpro.utilis.navigateTo
import com.aitranslatorpro.utilis.DocumentReader
import com.aitranslatorpro.main_feature.domain.repository.TextRecognitionRepository
import com.aitranslatorpro.main_feature.domain.entity.SavedKind
import com.aitranslatorpro.R
import androidx.lifecycle.lifecycleScope
import androidx.core.os.bundleOf
import androidx.activity.result.contract.ActivityResultContracts
import android.net.Uri
import com.aitranslatorpro.utilis.navigateBack
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import com.aitranslatorpro.databinding.FragmentDocumentTranslatorBinding

/**
 * Phrasebook screen (collection list). UI only: no click handling or data loading yet.
 */
class DocumentTranslatorFragment : Fragment() {

    private val recognizer: TextRecognitionRepository by inject()

    private val pickDocument = registerForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) readDocument(uri) }

    private var _binding: FragmentDocumentTranslatorBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentDocumentTranslatorBinding.inflate(inflater, container, false)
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
        val browse = {
            pickDocument.launch(
                arrayOf(
                    "application/pdf",
                    "text/plain",
                    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/msword"
                )
            )
        }
        binding.btnBrowse.setOnClickListener { browse() }
        binding.cardUpload.setOnClickListener { browse() }
    }

    private fun readDocument(uri: Uri) {
        toast(R.string.document_reading)
        viewLifecycleOwner.lifecycleScope.launch {
            val reader = DocumentReader(requireContext().applicationContext, recognizer)
            val message = try {
                val text = withContext(Dispatchers.IO) { reader.read(uri) }
                if (text.isBlank()) {
                    R.string.document_empty
                } else {
                    navigateTo(
                        R.id.textTranslatorFragment,
                        bundleOf(
                            TextTranslatorFragment.ARG_TEXT to text.take(5000),
                            TextTranslatorFragment.ARG_KIND to SavedKind.TEXT.name
                        )
                    )
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: DocumentReader.Unsupported) {
                R.string.document_unsupported
            } catch (e: DocumentReader.TooBig) {
                R.string.document_too_big
            } catch (e: Exception) {
                R.string.document_failed
            }
            if (message != null && isAdded) toast(message)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
