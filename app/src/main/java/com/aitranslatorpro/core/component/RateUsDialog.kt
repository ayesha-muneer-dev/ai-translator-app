package com.aitranslatorpro.core.component

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.fragment.app.DialogFragment
import android.content.res.ColorStateList
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.DialogRateUsBinding
import com.aitranslatorpro.utilis.openAppRating
import com.aitranslatorpro.utilis.toast

/**
 * "Rate us" popup: pick 1-5 stars, then Done. 4 or 5 stars open the store page so the rating
 * can be left there; lower ratings just say thanks.
 */
class RateUsDialog : DialogFragment() {

    private var _binding: DialogRateUsBinding? = null
    private val binding get() = _binding!!

    private var rating = 0
    private val starViews = mutableListOf<ImageView>()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = DialogRateUsBinding.inflate(inflater, container, false)
        rating = savedInstanceState?.getInt(KEY_RATING) ?: 0
        buildStars()
        showRating()
        binding.btnDone.setOnClickListener { submit() }
        binding.btnCancel.setOnClickListener { dismiss() }
        return binding.root
    }

    private fun buildStars() {
        val density = resources.displayMetrics.density
        repeat(STAR_COUNT) { index ->
            val star = ImageView(requireContext())
            star.setImageResource(R.drawable.ic_rate_star)
            val pad = (2f * density).toInt()
            star.setPadding(pad, pad, pad, pad)
            star.layoutParams = ViewGroup.LayoutParams((36 * density).toInt(), (36 * density).toInt())
            star.contentDescription = (index + 1).toString()
            star.setOnClickListener {
                rating = index + 1
                showRating()
            }
            binding.stars.addView(star)
            starViews += star
        }
    }

    private fun showRating() {
        starViews.forEachIndexed { i, star ->
            val color = if (i < rating) R.color.rate_star_on else R.color.rate_star_off
            ImageViewCompat.setImageTintList(
                star, ColorStateList.valueOf(ContextCompat.getColor(requireContext(), color))
            )
        }
        binding.btnDone.isEnabled = rating > 0
        binding.tvEmoji.text = if (rating == 0) EMOJIS.last() else EMOJIS[rating - 1]
    }

    private fun submit() {
        if (rating >= STORE_THRESHOLD) openAppRating() else toast(R.string.toast_rate_thanks)
        dismiss()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_RATING, rating)
    }

    override fun onStart() {
        super.onStart()
        dialog?.window?.apply {
            // The card draws its own rounded background, so the window must be transparent.
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setDimAmount(0.45f)
            val margin = (20 * resources.displayMetrics.density).toInt()
            setLayout(
                resources.displayMetrics.widthPixels - 2 * margin,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    override fun onDestroyView() {
        starViews.clear()
        super.onDestroyView()
        _binding = null
    }

    companion object {
        const val TAG = "RateUsDialog"
        private const val KEY_RATING = "rating"
        private const val STAR_COUNT = 5
        private const val STORE_THRESHOLD = 4
        private val EMOJIS = listOf("😞", "🙁", "😐", "🙂", "😄")
    }
}
