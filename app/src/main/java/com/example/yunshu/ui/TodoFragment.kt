package com.example.yunshu.ui

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.yunshu.R
import com.example.yunshu.net.Repo
import kotlinx.coroutines.launch

/**
 * 待办页签：三张统计卡（待我审批 / 待出库 / 我的申请）+ 列表。
 * 点卡片切换列表类型，数据来自 /api/todo/summary 与 /api/todo/list。
 */
class TodoFragment : Fragment() {

    private lateinit var tvApproval: TextView
    private lateinit var tvOutbound: TextView
    private lateinit var tvMine: TextView
    private lateinit var emptyBox: View
    private lateinit var tvEmpty: TextView
    private lateinit var rv: RecyclerView
    private lateinit var cardApproval: View
    private lateinit var cardOutbound: View
    private lateinit var cardMine: View
    private val adapter = TodoAdapter { item ->
        Toast.makeText(requireContext(), "${item.bizName} · ${item.applyNo}", Toast.LENGTH_SHORT).show()
    }
    private var type = "approval"

    companion object {
        private const val BG_APPROVAL = R.drawable.bg_stat_blue
        private const val BG_OUTBOUND = R.drawable.bg_stat_violet
        private const val BG_MINE = R.drawable.bg_stat_orange
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_todo, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        tvApproval = view.findViewById(R.id.tvApproval)
        tvOutbound = view.findViewById(R.id.tvOutbound)
        tvMine = view.findViewById(R.id.tvMine)
        emptyBox = view.findViewById(R.id.emptyBox)
        tvEmpty = view.findViewById(R.id.tvEmpty)
        rv = view.findViewById(R.id.rv)
        cardApproval = view.findViewById(R.id.cardApproval)
        cardOutbound = view.findViewById(R.id.cardOutbound)
        cardMine = view.findViewById(R.id.cardMine)
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        cardApproval.setOnClickListener { switchType("approval") }
        cardOutbound.setOnClickListener { switchType("outbound") }
        cardMine.setOnClickListener { switchType("mine") }

        markCards()
        refresh()
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    /** 选中的卡片换成白底蓝框，其余保留各自的浅色底。 */
    private fun markCards() {
        cardApproval.setBackgroundResource(if (type == "approval") R.drawable.bg_stat_on else BG_APPROVAL)
        cardOutbound.setBackgroundResource(if (type == "outbound") R.drawable.bg_stat_on else BG_OUTBOUND)
        cardMine.setBackgroundResource(if (type == "mine") R.drawable.bg_stat_on else BG_MINE)
    }

    private fun switchType(value: String) {
        type = value
        markCards()
        loadList()
    }

    fun refresh() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val summary = Repo.todoSummary(requireContext())
                tvApproval.text = summary.approval.toString()
                tvOutbound.text = summary.outbound.toString()
                tvMine.text = summary.mine.toString()
                // 当前类型没数据、而别的类型有：自动切到有数据的那个，别让用户对着空列表
                val currentCount = when (type) {
                    "outbound" -> summary.outbound
                    "mine" -> summary.mine
                    else -> summary.approval
                }
                if (currentCount == 0) {
                    type = when {
                        summary.approval > 0 -> "approval"
                        summary.outbound > 0 -> "outbound"
                        summary.mine > 0 -> "mine"
                        else -> type
                    }
                    markCards()
                }
            } catch (e: Exception) {
                Toast.makeText(requireContext(), e.message, Toast.LENGTH_SHORT).show()
            }
            loadList()
        }
    }

    private fun loadList() {
        if (!isAdded) return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val list = Repo.todoList(requireContext(), type)
                adapter.submit(list)
                val empty = list.isEmpty()
                emptyBox.visibility = if (empty) View.VISIBLE else View.GONE
                rv.visibility = if (empty) View.GONE else View.VISIBLE
                tvEmpty.text = getString(R.string.todo_empty)
            } catch (e: Exception) {
                adapter.submit(emptyList())
                emptyBox.visibility = View.VISIBLE
                rv.visibility = View.GONE
                tvEmpty.text = e.message ?: getString(R.string.todo_empty)
            }
        }
    }
}