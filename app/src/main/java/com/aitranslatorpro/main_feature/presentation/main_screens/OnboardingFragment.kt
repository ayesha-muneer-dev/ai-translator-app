package com.aitranslatorpro.main_feature.presentation.main_screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.view.ViewCompat
import androidx.core.view.doOnLayout
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.navigation.navOptions
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentOnboardingBinding
import com.aitranslatorpro.databinding.ItemOnboardingPageBinding

/**
 * Shown after the language is chosen: four swipeable intro pages, then Home.
 * Skip and the last page's Get Started both go to Home.
 */
class OnboardingFragment : Fragment() {

    private var _binding: FragmentOnboardingBinding? = null
    private val binding get() = _binding!!

    private val dots = mutableListOf<View>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentOnboardingBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { _, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            binding.content.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            (binding.tvSkip.layoutParams as FrameLayout.LayoutParams).topMargin =
                bars.top + resources.getDimensionPixelSize(R.dimen.onboarding_skip_margin_top)
            binding.tvSkip.requestLayout()
            insets
        }

        binding.pager.adapter = PageAdapter()
        buildDots()
        binding.pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = showPage(position)
        })
        showPage(binding.pager.currentItem)

        binding.btnNext.setOnClickListener {
            val next = binding.pager.currentItem + 1
            if (next < PAGE_COUNT) binding.pager.setCurrentItem(next, true) else finish()
        }
        binding.tvSkip.setOnClickListener { finish() }
    }

    private fun buildDots() {
        val density = resources.displayMetrics.density
        repeat(PAGE_COUNT) {
            val dot = View(requireContext())
            dot.layoutParams = ViewGroup.MarginLayoutParams((5 * density).toInt(), (5 * density).toInt())
                .also { it.marginStart = (3 * density).toInt(); it.marginEnd = (3 * density).toInt() }
            binding.dots.addView(dot)
            dots += dot
        }
    }

    private fun showPage(position: Int) {
        val b = _binding ?: return
        val density = resources.displayMetrics.density
        dots.forEachIndexed { i, dot ->
            val active = i == position
            dot.setBackgroundResource(
                if (active) R.drawable.bg_onboarding_dot_active else R.drawable.bg_onboarding_dot
            )
            dot.layoutParams = dot.layoutParams.also {
                it.width = ((if (active) 16 else 5) * density).toInt()
            }
        }
        val last = position == PAGE_COUNT - 1
        b.tvNext.setText(if (last) R.string.splash_get_started else R.string.onboarding_next)
        b.tvSkip.visibility = if (last) View.INVISIBLE else View.VISIBLE
    }

    private fun finish() {
        findNavController().navigate(
            R.id.homeFragment,
            null,
            navOptions { popUpTo(R.id.onboardingFragment) { inclusive = true } }
        )
    }

    override fun onDestroyView() {
        binding.pager.adapter = null
        dots.clear()
        super.onDestroyView()
        _binding = null
    }

    private class PageAdapter : RecyclerView.Adapter<PageAdapter.Holder>() {

        class Holder(val binding: ItemOnboardingPageBinding) : RecyclerView.ViewHolder(binding.root)

        override fun getItemCount() = PAGE_COUNT

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
            val inflater = LayoutInflater.from(parent.context)
            val holder = Holder(ItemOnboardingPageBinding.inflate(inflater, parent, false))
            val illustration = inflater.inflate(ILLUSTRATIONS[viewType], holder.binding.illustration, false)
            if (viewType == 0) fitFeatures(holder, illustration)
            holder.binding.illustration.addView(illustration)
            if (viewType == 1) bindPhraseCounts(illustration)
            holder.binding.tvTitle.setText(TITLES[viewType])
            holder.binding.tvDescription.setText(DESCRIPTIONS[viewType])
            return holder
        }

        /** The Home card grid is shrunk to fit above the title, whatever the language needs. */
        private fun fitFeatures(holder: Holder, grid: View) {
            val page = holder.binding.root
            grid.pivotX = grid.resources.getDimension(R.dimen.onboarding_features_width) / 2
            grid.pivotY = 0f
            (grid.layoutParams as FrameLayout.LayoutParams).gravity = android.view.Gravity.CENTER_HORIZONTAL
            page.doOnLayout {
                val illustration = holder.binding.illustration
                val titleTop = (holder.binding.tvTitle.parent as View).top
                val room = titleTop - illustration.top - 12 * page.resources.displayMetrics.density
                val fit = if (grid.height > 0) room / grid.height else FEATURES_SCALE
                val scale = minOf(FEATURES_SCALE, fit)
                grid.scaleX = scale
                grid.scaleY = scale
            }
        }

        override fun onBindViewHolder(holder: Holder, position: Int) = Unit

        override fun getItemViewType(position: Int) = position

        private fun resources(parent: ViewGroup) = parent.resources

        private fun bindPhraseCounts(root: View) {
            val ids = intArrayOf(R.id.tvCount1, R.id.tvCount2, R.id.tvCount3, R.id.tvCount4, R.id.tvCount5)
            ids.forEachIndexed { i, id ->
                val count = PHRASE_COUNTS[i]
                root.findViewById<TextView>(id).text = root.resources
                    .getQuantityString(R.plurals.onboarding_phrases_count, count, count)
            }
        }
    }

    private companion object {
        const val PAGE_COUNT = 4
        const val FEATURES_SCALE = 0.82f
        val PHRASE_COUNTS = intArrayOf(19, 36, 25, 31, 19)

        val ILLUSTRATIONS = intArrayOf(
            R.layout.layout_onboarding_features,
            R.layout.layout_onboarding_phrasebook,
            R.layout.layout_onboarding_bots,
            R.layout.layout_onboarding_notes
        )
        val TITLES = intArrayOf(
            R.string.onboarding_title_1, R.string.onboarding_title_2,
            R.string.onboarding_title_3, R.string.onboarding_title_4
        )
        val DESCRIPTIONS = intArrayOf(
            R.string.onboarding_desc_1, R.string.onboarding_desc_2,
            R.string.onboarding_desc_3, R.string.onboarding_desc_4
        )
    }
}
