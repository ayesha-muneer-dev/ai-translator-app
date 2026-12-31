package com.aitranslatorpro.main_feature.presentation.section_screens

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.fragment.app.Fragment
import androidx.core.widget.TextViewCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import com.aitranslatorpro.R
import com.aitranslatorpro.databinding.FragmentTodoListBinding
import com.aitranslatorpro.main_feature.domain.entity.TodoFilter
import com.aitranslatorpro.main_feature.domain.view_model.TodoViewModel
import com.aitranslatorpro.main_feature.presentation.adapters.TodoAdapter
import com.aitranslatorpro.utilis.confirmDelete
import com.aitranslatorpro.utilis.navigateBack
import com.aitranslatorpro.utilis.toast
import kotlinx.coroutines.launch
import org.koin.androidx.viewmodel.ext.android.viewModel

/** To-do list: tasks are stored in Room and filtered by the All / Open / Completed tabs. */
class TodoListFragment : Fragment() {

    private val viewModel: TodoViewModel by viewModel()

    private var _binding: FragmentTodoListBinding? = null
    private val binding get() = _binding!!

    private val adapter = TodoAdapter(
        onToggle = { viewModel.toggle(it) },
        onDelete = { todo -> confirmDelete(R.string.delete_task_title) { viewModel.delete(todo) } }
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentTodoListBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        binding.btnBack.setOnClickListener { navigateBack() }
        binding.rvTasks.layoutManager = LinearLayoutManager(requireContext())
        binding.rvTasks.adapter = adapter
        binding.rvTasks.itemAnimator = null

        binding.btnAddHeader.setOnClickListener { showAddDialog() }
        binding.etSearch.doAfterTextChanged { render() }
        binding.tabAll.setOnClickListener { viewModel.setFilter(TodoFilter.ALL) }
        binding.tabOpen.setOnClickListener { viewModel.setFilter(TodoFilter.OPEN) }
        binding.tabCompleted.setOnClickListener { viewModel.setFilter(TodoFilter.COMPLETED) }

        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    viewModel.todos.collect {
                        allTodos = it
                        render()
                    }
                }
                launch { viewModel.filter.collect(::showFilter) }
            }
        }
        // Keep the background edge-to-edge and pad the content below/above the system bars.
        ViewCompat.setOnApplyWindowInsetsListener(binding.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.updatePadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }
    }

    private var allTodos: List<com.aitranslatorpro.main_feature.domain.entity.Todo> = emptyList()

    private fun render() {
        val query = binding.etSearch.text.toString().trim()
        val shown = if (query.isEmpty()) allTodos else allTodos.filter { it.title.contains(query, ignoreCase = true) }
        adapter.submitList(shown)
        binding.tvEmpty.visibility = if (shown.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun showAddDialog() {
        val input = android.widget.EditText(requireContext()).apply {
            setHint(R.string.todo_add_hint)
            setSingleLine()
        }
        val pad = (20 * resources.displayMetrics.density).toInt()
        val holder = android.widget.FrameLayout(requireContext()).apply {
            setPadding(pad, pad / 2, pad, 0)
            addView(input)
        }
        androidx.appcompat.app.AlertDialog.Builder(requireContext())
            .setTitle(R.string.todo_new_task)
            .setView(holder)
            .setPositiveButton(R.string.todo_add_action) { _, _ ->
                val text = input.text.toString()
                if (text.isBlank()) toast(R.string.todo_enter_task) else viewModel.add(text)
            }
            .setNegativeButton(android.R.string.cancel, null)
            .show()
    }

    private fun showFilter(filter: TodoFilter) {
        styleTab(binding.tabAll, filter == TodoFilter.ALL)
        styleTab(binding.tabOpen, filter == TodoFilter.OPEN)
        styleTab(binding.tabCompleted, filter == TodoFilter.COMPLETED)
    }

    private fun styleTab(tab: android.widget.TextView, active: Boolean) {
        tab.setBackgroundResource(if (active) R.drawable.bg_todo_tab_active else R.drawable.bg_todo_tab)
        TextViewCompat.setTextAppearance(
            tab,
            if (active) R.style.TextAppearance_App_TodoTab_Active else R.style.TextAppearance_App_TodoTab
        )
        tab.elevation = if (active) resources.getDimension(R.dimen.todo_tab_elevation) else 0f
    }

    override fun onDestroyView() {
        super.onDestroyView()
        binding.rvTasks.adapter = null
        _binding = null
    }
}
