package com.aitranslatorpro.main_feature.presentation.section_screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.GridLayoutManager
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentTextNotesBinding
import com.aitranslatorpro.main_feature.domain.view_model.NotesUiState
import com.aitranslatorpro.main_feature.domain.view_model.NotesViewModel
import com.aitranslatorpro.main_feature.presentation.adapters.NotesAdapter
import com.aitranslatorpro.utilis.confirmDelete
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.navigateTo
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/** Take Notes: notes live in Room, tap one to edit it, long-press to delete. */
class TextNotesFragment : Fragment() {

    private val viewModel: NotesViewModel by viewModel()

    private var _binding: FragmentTextNotesBinding? = null
    private val binding get() = _binding!!

    private val adapter = NotesAdapter(
        onClick = { note -> navigateTo(R.id.newNoteFragment, bundleOf(NewNoteFragment.ARG_NOTE_ID to note.id)) },
        onLongClick = { note -> confirmDelete(R.string.delete_note_title) { viewModel.delete(note) } }
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTextNotesBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnBack.setOnClickListener { navigateBack() }
        binding.btnAddNote.setOnClickListener { navigateTo(R.id.newNoteFragment) }
        binding.rvNotes.layoutManager = GridLayoutManager(requireContext(), 2)
        binding.rvNotes.adapter = adapter
        binding.etSearch.doAfterTextChanged { viewModel.search(it?.toString().orEmpty()) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.notes.collect(::render)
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

    private fun render(state: NotesUiState) {
        adapter.submitList(state.notes)
        binding.tvNotesCount.text =
            resources.getQuantityString(R.plurals.notes_count_format, state.notes.size, state.notes.size)
        binding.tvEmpty.setText(if (state.searching) R.string.notes_empty_search else R.string.notes_empty)
        binding.tvEmpty.visibility = if (state.notes.isEmpty()) View.VISIBLE else View.GONE
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvNotes.adapter = null
        _binding = null
    }
}
