package com.aitranslatorpro.core.component

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.os.bundleOf
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.setFragmentResult
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.DialogConfirmDeleteBinding

/**
 * "Delete this item?" confirmation popup. Tapping Delete sends a fragment result with
 * [RESULT_KEY] to the fragment that showed it; Cancel just closes it.
 */
class ConfirmDeleteDialog : DialogFragment() {

    private var _binding: DialogConfirmDeleteBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogConfirmDeleteBinding.inflate(inflater, container, false)
        arguments?.getInt(ARG_TITLE)?.takeIf { it != 0 }?.let { binding.tvTitle.setText(it) }
        binding.btnConfirm.setOnClickListener {
            parentFragmentManager.setFragmentResult(RESULT_KEY, bundleOf())
            dismiss()
        }
        binding.btnCancel.setOnClickListener { dismiss() }
        return binding.root
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            val margin = resources.getDimensionPixelSize(R.dimen.mic_dialog_margin_horizontal)
            setLayout(
                resources.displayMetrics.widthPixels - 2 * margin,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "ConfirmDeleteDialog"
        const val RESULT_KEY = "confirm_delete_result"
        private const val ARG_TITLE = "title"

        fun newInstance(titleRes: Int) = ConfirmDeleteDialog().apply {
            arguments = bundleOf(ARG_TITLE to titleRes)
        }
    }
}
