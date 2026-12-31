package com.aitranslatorpro.main_feature.presentation.adapters

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.ItemAppLanguageBinding
import com.aitranslatorpro.main_feature.domain.entity.AppLanguage

class AppLanguageAdapter(
    private val languages: List<AppLanguage>,
    selected: AppLanguage,
    private val onPick: (AppLanguage) -> Unit
) : RecyclerView.Adapter<AppLanguageAdapter.ViewHolder>() {

    var selected: AppLanguage = selected
        set(value) {
            field = value
            notifyDataSetChanged()
        }

    inner class ViewHolder(private val binding: ItemAppLanguageBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(language: AppLanguage) = with(binding) {
            val isSelected = language == selected
            ivFlag.setImageResource(language.flagRes)
            tvNative.text = language.nativeName
            tvEnglish.text = language.englishName
            ivTick.visibility = if (isSelected) View.VISIBLE else View.GONE
            rowLanguage.setBackgroundResource(
                if (isSelected) R.drawable.bg_language_row_selected else R.drawable.bg_language_row
            )
            rowLanguage.setOnClickListener {
                selected = language
                onPick(language)
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        ItemAppLanguageBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(languages[position])

    override fun getItemCount() = languages.size
}
