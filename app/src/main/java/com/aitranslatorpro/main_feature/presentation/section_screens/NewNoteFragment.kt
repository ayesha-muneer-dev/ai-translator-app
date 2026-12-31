package com.aitranslatorpro.main_feature.presentation.section_screens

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
import com.aitranslatorpro.databinding.FragmentNewNoteBinding
import com.aitranslatorpro.main_feature.domain.view_model.NoteEditorViewModel
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.toast
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel
import org.koin.core.parameter.parametersOf

/** Write a new note, or edit an existing one when [ARG_NOTE_ID] is passed. */
class NewNoteFragment : Fragment() {

    private val viewModel: NoteEditorViewModel by viewModel {
        parametersOf(arguments?.getLong(ARG_NOTE_ID) ?: 0L)
    }

    private var filled = false

    private var _binding: FragmentNewNoteBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentNewNoteBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        filled = savedInstanceState?.getBoolean(STATE_FILLED) ?: false
        binding.btnBack.setOnClickListener { navigateBack() }
        binding.btnSave.setOnClickListener { saveNote() }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.note.collect { note ->
                    if (note != null && !filled) {
                        filled = true
                        binding.etHeading.setText(note.heading)
                        binding.etNote.setText(note.body)
                    }
                }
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

    private fun saveNote() {
        viewModel.save(
            binding.etHeading.text.toString(),
            binding.etNote.text.toString()
        ) { saved ->
            if (saved) {
                toast(R.string.note_saved)
                navigateBack()
            } else {
                toast(R.string.note_write_something)
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_FILLED, filled)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val ARG_NOTE_ID = "noteId"
        private const val STATE_FILLED = "filled"
    }
}
