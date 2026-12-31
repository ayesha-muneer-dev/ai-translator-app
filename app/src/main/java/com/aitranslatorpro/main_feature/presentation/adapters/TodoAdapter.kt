package com.aitranslatorpro.main_feature.presentation.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import android.graphics.Paint
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import androidx.core.widget.TextViewCompat
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.ItemTodoBinding
import com.aitranslatorpro.main_feature.domain.entity.Todo

class TodoAdapter(
    private val onToggle: (Todo) -> Unit,
    private val onDelete: (Todo) -> Unit
) : ListAdapter<Todo, TodoAdapter.ViewHolder>(Diff) {

    inner class ViewHolder(private val binding: ItemTodoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(todo: Todo) = with(binding) {
            tvTask.text = todo.title
            val style = if (todo.isDone) R.style.TextAppearance_App_TodoTask_Done
            else R.style.TextAppearance_App_TodoTask
            TextViewCompat.setTextAppearance(tvTask, style)
            tvTask.paintFlags = if (todo.isDone) {
                tvTask.paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
            } else {
                tvTask.paintFlags and Paint.STRIKE_THRU_TEXT_FLAG.inv()
            }
            checkBox.setBackgroundResource(
                if (todo.isDone) R.drawable.bg_todo_check_on else R.drawable.bg_todo_check_off
            )
            ivCheck.visibility = if (todo.isDone) android.view.View.VISIBLE else android.view.View.GONE
            tvTag.visibility = if (todo.tag.isNullOrBlank()) android.view.View.GONE else android.view.View.VISIBLE
            tvTag.text = todo.tag

            checkBox.setOnClickListener { onToggle(todo) }
            root.setOnClickListener { onToggle(todo) }
            btnDelete.setOnClickListener { onDelete(todo) }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemTodoBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.bind(getItem(position))

    private object Diff : DiffUtil.ItemCallback<Todo>() {
        override fun areItemsTheSame(old: Todo, new: Todo) = old.id == new.id
        override fun areContentsTheSame(old: Todo, new: Todo) = old == new
    }
}
