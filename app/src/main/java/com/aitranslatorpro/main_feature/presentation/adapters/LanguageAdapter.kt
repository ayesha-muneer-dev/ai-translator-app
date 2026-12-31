package com.aitranslatorpro.main_feature.presentation.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.ItemLanguageRowBinding
import com.aitranslatorpro.main_feature.domain.entity.TranslationLanguage
import com.aitranslatorpro.utilis.setFlag

class LanguageAdapter(
    private val allLanguages: List<TranslationLanguage>,
    private val onPick: (TranslationLanguage) -> Unit
) : RecyclerView.Adapter<LanguageAdapter.ViewHolder>() {

    private var languages = allLanguages

    var selected: TranslationLanguage? = null
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    /** Shows only languages whose name (shown or native) contains [query]. */
    fun filter(query: String) {
        val q = query.trim()
        languages = if (q.isEmpty()) allLanguages else allLanguages.filter {
            it.localizedName.contains(q, ignoreCase = true) ||
                it.nativeName.contains(q, ignoreCase = true) ||
                it.displayName.contains(q, ignoreCase = true)
        }
        notifyDataSetChanged()
    }

    inner class ViewHolder(private val binding: ItemLanguageRowBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(language: TranslationLanguage, position: Int) = with(binding) {
            val isSelected = language == selected
            ivFlag.setFlag(language)
            tvName.text = language.localizedName
            tvNative.text = language.nativeName
            tvNative.visibility =
                if (language.nativeName.equals(language.localizedName, true)) View.GONE else View.VISIBLE
            ivTick.visibility = if (isSelected) View.VISIBLE else View.GONE
            rowLanguage.setBackgroundResource(
                if (isSelected) R.drawable.bg_language_row_selected else R.drawable.bg_language_row
            )
            val params = rowLanguage.layoutParams as ViewGroup.MarginLayoutParams
            params.topMargin = rowLanguage.resources.getDimensionPixelSize(
                if (position == 0) R.dimen.choose_language_list_margin_top else R.dimen.choose_language_row_gap
            )
            rowLanguage.layoutParams = params
            rowLanguage.setOnClickListener { onPick(language) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        ItemLanguageRowBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) =
        holder.bind(languages[position], position)

    override fun getItemCount() = languages.size
}
