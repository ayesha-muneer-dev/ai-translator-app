package com.aitranslatorpro.utilis

import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.aitranslatorpro.core.component.MicPermissionDialog
import com.aitranslatorpro.core.component.RateUsDialog

/** Opens the destination with the given id from the nav graph. */
fun Fragment.navigateTo(@IdRes destinationId: Int, args: android.os.Bundle? = null) {
    findNavController().navigate(destinationId, args)
}

/** Goes back to the previous screen. */
fun Fragment.navigateBack() {
    findNavController().popBackStack()
}

fun Fragment.showMicPermissionDialog() {
    if (childFragmentManager.findFragmentByTag(MicPermissionDialog.TAG) == null) {
        MicPermissionDialog().show(childFragmentManager, MicPermissionDialog.TAG)
    }
}

fun Fragment.showRateUsDialog() {
    if (childFragmentManager.findFragmentByTag(RateUsDialog.TAG) == null) {
        RateUsDialog().show(childFragmentManager, RateUsDialog.TAG)
    }
}

/** Opens Choose Language for the source ([forSource] = true) or target side. */
fun Fragment.openChooseLanguage(forSource: Boolean, multi: Boolean = false) {
    navigateTo(
        com.aitranslatorpro.R.id.chooseLanguageFragment,
        androidx.core.os.bundleOf(
            com.aitranslatorpro.main_feature.presentation.selection_screens.ChooseLanguageFragment.ARG_FOR_SOURCE to forSource,
            com.aitranslatorpro.main_feature.presentation.selection_screens.ChooseLanguageFragment.ARG_MULTI to multi
        )
    )
}
