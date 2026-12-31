package com.aitranslatorpro.main_feature.presentation.main_screens

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.AnimatorSet
import android.animation.ValueAnimator
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import androidx.core.os.bundleOf
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnLayout
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentSplashBinding
import com.aitranslatorpro.main_feature.presentation.selection_screens.LanguageSelectFragment

/**
 * First screen. Matches the reference video:
 * 1. the logo alone, big and centred on white,
 * 2. it shrinks and moves up, the app name and a loading bar appear,
 * 3. the bar fills up, then the Get Started button replaces it.
 */
class SplashFragment : Fragment() {

    private var _binding: FragmentSplashBinding? = null
    private val binding get() = _binding!!

    private var progressAnimator: ValueAnimator? = null
    private var introAnimator: AnimatorSet? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentSplashBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnGetStarted.setOnClickListener { getStarted() }
        // Keep the background edge-to-edge and pad the content clear of the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            binding.content.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
        binding.root.doOnLayout { startIntro() }
    }

    private fun startIntro() {
        val b = _binding ?: return
        val root = b.root
        val logo = b.ivLogo
        val group = b.logoGroup

        // The logo/name group sits about 35% down the screen once settled.
        group.updateLayoutParams<FrameLayout.LayoutParams> {
            topMargin = (root.height * LOGO_TOP_FRACTION).toInt() - b.content.paddingTop
        }
        group.doOnLayout {
            if (_binding == null) return@doOnLayout
            // Step 1: logo alone, bigger and in the middle of the screen.
            val introScale = resources.getDimension(R.dimen.splash_logo_intro_size) / logo.width
            val rootLoc = IntArray(2).also { root.getLocationInWindow(it) }
            val logoLoc = IntArray(2).also { logo.getLocationInWindow(it) }
            val logoCenterY = logoLoc[1] - rootLoc[1] + logo.height / 2f
            val dy = root.height / 2f - logoCenterY
            logo.pivotX = logo.width / 2f
            logo.pivotY = logo.height / 2f
            logo.scaleX = introScale
            logo.scaleY = introScale
            logo.translationY = dy
            b.tvAppName.translationY = dy
            // Logo fades in on its own first (the system splash shows no icon, so no jump).
            logo.alpha = 0f
            logo.animate().alpha(1f).setDuration(FADE_IN_MS).start()

            val toPlace = AnimatorSet().apply {
                playTogether(
                    ValueAnimator.ofFloat(introScale, 1f).apply {
                        addUpdateListener {
                            val s = it.animatedValue as Float
                            logo.scaleX = s
                            logo.scaleY = s
                        }
                    },
                    ValueAnimator.ofFloat(dy, 0f).apply {
                        addUpdateListener {
                            val t = it.animatedValue as Float
                            logo.translationY = t
                            b.tvAppName.translationY = t
                        }
                    },
                    ValueAnimator.ofFloat(1f, 0f).apply {
                        addUpdateListener { b.introCover.alpha = it.animatedValue as Float }
                    },
                    ValueAnimator.ofFloat(0f, 1f).apply {
                        addUpdateListener {
                            // Name and bar fade in over the second half of the move.
                            val a = ((it.animatedFraction - 0.4f) / 0.6f).coerceIn(0f, 1f)
                            b.tvAppName.alpha = a
                            b.splashProgress.alpha = a
                        }
                    }
                )
                duration = MOVE_MS
                interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
            }
            toPlace.startDelay = FADE_IN_MS + HOLD_MS
            toPlace.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    b.introCover.visibility = View.GONE
                    if (_binding != null && !cancelled) startLoading()
                }

                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }
            })
            introAnimator = toPlace
            toPlace.start()
        }
    }

    /** Step 2: the bar fills up like a loading bar, then Get Started fades in. */
    private fun startLoading() {
        val b = _binding ?: return
        val track = b.splashProgress
        val fill = b.splashProgressFill
        progressAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = LOADING_MS
            interpolator = LinearInterpolator()
            addUpdateListener {
                fill.updateLayoutParams { width = (track.width * it.animatedFraction).toInt() }
            }
            addListener(object : AnimatorListenerAdapter() {
                private var cancelled = false
                override fun onAnimationCancel(animation: Animator) {
                    cancelled = true
                }

                override fun onAnimationEnd(animation: Animator) {
                    if (_binding == null || cancelled) return
                    showButton()
                }
            })
            start()
        }
    }

    private fun showButton() {
        val b = _binding ?: return
        b.splashProgress.animate().alpha(0f).setDuration(FADE_MS).start()
        b.btnGetStarted.visibility = View.VISIBLE
        b.tvAdNote.visibility = View.VISIBLE
        b.btnGetStarted.animate().alpha(1f).setDuration(FADE_MS).start()
        b.tvAdNote.animate().alpha(1f).setDuration(FADE_MS).start()
    }

    /** Get Started always opens the language screen; its Done button continues to Home. */
    private fun getStarted() {
        val leaveSplash = navOptions { popUpTo(R.id.splashFragment) { inclusive = true } }
        findNavController().navigate(
            R.id.languageSelectFragment,
            bundleOf(LanguageSelectFragment.ARG_FIRST_RUN to true),
            leaveSplash
        )
    }

    override fun onDestroyView() {
        introAnimator?.cancel()
        progressAnimator?.cancel()
        introAnimator = null
        progressAnimator = null
        super.onDestroyView()
        _binding = null
    }

    private companion object {
        /** Logo alone before it moves up. */
        const val FADE_IN_MS = 500L
        const val HOLD_MS = 500L
        const val MOVE_MS = 800L
        const val LOADING_MS = 4000L
        const val FADE_MS = 300L

        /** Settled logo top, as a fraction of the screen height (from the reference video). */
        const val LOGO_TOP_FRACTION = 0.346f
    }
}
