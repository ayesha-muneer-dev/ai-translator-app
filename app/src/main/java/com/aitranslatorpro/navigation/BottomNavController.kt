package com.aitranslatorpro.navigation

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.FragmentManager
import androidx.navigation.NavController
import androidx.navigation.navOptions
import com.aitranslatorpro.R
import com.aitranslatorpro.core.analytics.Analytics
import com.aitranslatorpro.core.component.TranslationToolsSheet
import com.aitranslatorpro.databinding.ActivityMainBinding


class BottomNavController(
    private val binding: ActivityMainBinding,
    private val navController: NavController,
    private val fragmentManager: FragmentManager
) {

    private val tabs: Map<View, Int> = mapOf(
        binding.navHome to R.id.homeFragment,
        binding.navDictionary to R.id.dictionaryFragment,
        binding.navSaved to R.id.savedTranslationFragment,
        binding.navSettings to R.id.settingsFragment
    )

    fun setup() {
        // The bar sits above the system navigation bar.
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNavContainer) { v, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            v.updatePadding(bottom = (bars.bottom - (8 * v.resources.displayMetrics.density).toInt()).coerceAtLeast(0))
            insets
        }

        tabs.forEach { (view, destinationId) ->
            view.setOnClickListener { openTab(destinationId) }
        }
        binding.navTools.setOnClickListener { openToolsSheet() }

        navController.addOnDestinationChangedListener { _, destination, _ ->
            // One screen_view per screen, named after the destination id (e.g. "cameraFragment").
            val screenName = runCatching {
                binding.root.resources.getResourceEntryName(destination.id)
            }.getOrDefault("unknown")
            Analytics.screen(screenName)

            val isTab = destination.id in tabs.values
            binding.bottomNavContainer.visibility = if (isTab) View.VISIBLE else View.GONE
            tabs.forEach { (view, id) -> view.isSelected = id == destination.id }
        }
    }

    private fun openTab(destinationId: Int) {
        if (navController.currentDestination?.id == destinationId) return
        if (destinationId == R.id.homeFragment) {
            navController.popBackStack(R.id.homeFragment, false)
            return
        }
        navController.navigate(
            destinationId,
            null,
            navOptions {
                popUpTo(R.id.homeFragment)
                launchSingleTop = true
            }
        )
    }

    private fun openToolsSheet() {
        if (fragmentManager.findFragmentByTag(TranslationToolsSheet.TAG) == null) {
            TranslationToolsSheet().show(fragmentManager, TranslationToolsSheet.TAG)
        }
    }
}
