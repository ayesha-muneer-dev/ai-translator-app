package com.aitranslatorpro.core.component

import android.graphics.Color
import androidx.annotation.IdRes
import androidx.navigation.fragment.NavHostFragment
import com.aitranslatorpro.R
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.fragment.app.DialogFragment
import com.aitranslatorpro.databinding.SheetTranslationToolsBinding

/**
 * "Translation tools" bottom sheet: each card opens its tool.
 */
class TranslationToolsSheet : DialogFragment() {

    private var _binding: SheetTranslationToolsBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = SheetTranslationToolsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.cardOfflineLanguages.setOnClickListener { open(R.id.offlineLanguagesFragment) }
        binding.cardMultiTranslator.setOnClickListener { open(R.id.multiTranslatorFragment) }
        binding.cardTextNotes.setOnClickListener { open(R.id.textNotesFragment) }
        binding.cardTodoList.setOnClickListener { open(R.id.todoListFragment) }
    }

    private fun open(@IdRes destination: Int) {
        val activity = requireActivity()
        dismiss()
        val host = activity.supportFragmentManager.findFragmentById(R.id.nav_host_fragment) as? NavHostFragment
        host?.navController?.navigate(destination)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            // The sheet draws its own rounded top corners, so the window must be transparent.
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            setGravity(Gravity.BOTTOM)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "TranslationToolsSheet"
    }
}
