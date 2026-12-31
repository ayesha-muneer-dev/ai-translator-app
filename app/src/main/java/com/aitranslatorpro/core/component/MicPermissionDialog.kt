package com.aitranslatorpro.core.component

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.fragment.app.setFragmentResult
import androidx.fragment.app.DialogFragment
import com.aitranslatorpro.utilis.toast
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.DialogMicPermissionBinding

/**
 * Microphone permission popup. Allow requests the microphone permission and Cancel closes the popup.
 */
class MicPermissionDialog : DialogFragment() {

    private var _binding: DialogMicPermissionBinding? = null
    private val binding get() = _binding!!

    private val requestMic = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        parentFragmentManager.setFragmentResult(RESULT_KEY, bundleOf(KEY_GRANTED to granted))
        toast(if (granted) R.string.toast_mic_allowed else R.string.toast_mic_denied)
        dismissAllowingStateLoss()
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogMicPermissionBinding.inflate(inflater, container, false)
        binding.btnAllow.setOnClickListener { allowAccess() }
        binding.btnDeny.setOnClickListener { dismiss() }
        return binding.root
    }


    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            // The card draws its own rounded background, so the window must be transparent.
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            // No dimmed backdrop behind the card.
            clearFlags(android.view.WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            val margin = resources.getDimensionPixelSize(R.dimen.mic_dialog_margin_horizontal)
            setLayout(
                resources.displayMetrics.widthPixels - 2 * margin,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun allowAccess() {
        val alreadyGranted = ContextCompat.checkSelfPermission(
            requireContext(), Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (alreadyGranted) {
            parentFragmentManager.setFragmentResult(RESULT_KEY, bundleOf(KEY_GRANTED to true))
            toast(R.string.toast_mic_allowed)
            dismiss()
        } else {
            requestMic.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "MicPermissionDialog"
        const val RESULT_KEY = "mic_permission_result"
        const val KEY_GRANTED = "granted"
    }
}
