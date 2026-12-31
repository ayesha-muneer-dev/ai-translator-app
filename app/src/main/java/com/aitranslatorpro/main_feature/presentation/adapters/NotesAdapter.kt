package com.aitranslatorpro.main_feature.presentation.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.ItemNoteBinding
import com.aitranslatorpro.main_feature.domain.entity.Note
import com.aitranslatorpro.utilis.formatNoteTime

class NotesAdapter(
    private val onClick: (Note) -> Unit,
    private val onLongClick: (Note) -> Unit
) : ListAdapter<Note, NotesAdapter.ViewHolder>(Diff) {

    inner class ViewHolder(private val binding: ItemNoteBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(note: Note, position: Int) = with(binding) {
            tvNoteTitle.text = note.heading.ifBlank { root.context.getString(R.string.note_untitled) }
            tvNoteBody.text = note.body
            tvNoteTime.text = formatNoteTime(root.context, note.updatedAt)
            noteCard.setBackgroundResource(COLORS[position % COLORS.size])
            noteCard.setOnClickListener { onClick(note) }
            noteCard.setOnLongClickListener { onLongClick(note); true }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemNoteBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) =
        holder.bind(getItem(position), position)

    private object Diff : DiffUtil.ItemCallback<Note>() {
        override fun areItemsTheSame(old: Note, new: Note) = old.id == new.id
        override fun areContentsTheSame(old: Note, new: Note) = old == new
    }

    private companion object {
        val COLORS = intArrayOf(R.drawable.bg_note_mint, R.drawable.bg_note_pink, R.drawable.bg_note_purple)
    }
}
