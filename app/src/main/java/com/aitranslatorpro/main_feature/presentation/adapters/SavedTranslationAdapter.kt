package com.aitranslatorpro.main_feature.presentation.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.aitranslatorpro.databinding.ItemSavedTranslationBinding
import com.aitranslatorpro.main_feature.domain.entity.SavedTranslation
import com.aitranslatorpro.utilis.formatSavedTime

class SavedTranslationAdapter(
    private val onListen: (SavedTranslation) -> Unit,
    private val onCopy: (SavedTranslation) -> Unit,
    private val onLongClick: (SavedTranslation) -> Unit
) : ListAdapter<SavedTranslation, SavedTranslationAdapter.ViewHolder>(Diff) {

    inner class ViewHolder(private val binding: ItemSavedTranslationBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: SavedTranslation) = with(binding) {
            tvSourceLanguage.text = item.sourceLanguage
            tvTime.text = formatSavedTime(root.context, item.createdAt)
            tvSourceText.text = item.sourceText
            tvTargetLanguage.text = item.targetLanguage
            tvTranslatedText.text = item.translatedText
            btnListen.setOnClickListener { onListen(item) }
            btnCopy.setOnClickListener { onCopy(item) }
            root.setOnLongClickListener { onLongClick(item); true }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        ItemSavedTranslationBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    private object Diff : DiffUtil.ItemCallback<SavedTranslation>() {
        override fun areItemsTheSame(old: SavedTranslation, new: SavedTranslation) = old.id == new.id
        override fun areContentsTheSame(old: SavedTranslation, new: SavedTranslation) = old == new
    }
}
