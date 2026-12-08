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
import com.example.yunshu.model.MessageItem
import com.example.yunshu.net.Repo
import kotlinx.coroutines.launch

/**
 * 消息页签：筛选（全部/未读）+ 单条已读 + 全部已读 + 未读计数。
 * 站内消息由后端在「审批结果 / 公告发布」时自动推送。
 */
class MessageFragment : Fragment() {

    private lateinit var rv: RecyclerView
    private lateinit var emptyBox: View
    private lateinit var tvEmpty: TextView
    private lateinit var tvUnreadChip: TextView
    private lateinit var tabAll: TextView
    private lateinit var tabUnread: TextView

    private var all: List<MessageItem> = emptyList()
    private var unreadOnly = false

    private val adapter = MessageAdapter(
        onItemClick = { if (it.readFlag == 0) markRead(it) },
        onMarkRead = { markRead(it) }
    )

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_message, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        rv = view.findViewById(R.id.rv)
        emptyBox = view.findViewById(R.id.emptyBox)
        tvEmpty = view.findViewById(R.id.tvEmpty)
        tvUnreadChip = view.findViewById(R.id.tvUnreadChip)
        tabAll = view.findViewById(R.id.tabAll)
        tabUnread = view.findViewById(R.id.tabUnread)
        rv.layoutManager = LinearLayoutManager(requireContext())
        rv.adapter = adapter

        tabAll.setOnClickListener { switchFilter(false) }
        tabUnread.setOnClickListener { switchFilter(true) }

        view.findViewById<View>(R.id.btnReadAll).setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    Repo.markAllRead(requireContext())
                    Toast.makeText(requireContext(), R.string.message_read_all_done, Toast.LENGTH_SHORT).show()
                    load()
                } catch (e: Exception) {
                    Toast.makeText(requireContext(), e.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
        load()
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun switchFilter(onlyUnread: Boolean) {
        unreadOnly = onlyUnread
        val on = requireContext().getColor(R.color.white)
        val off = requireContext().getColor(R.color.text_sub)
        // 选中的用实心蓝底白字，未选中白底描边灰字
        tabAll.setBackgroundResource(if (unreadOnly) R.drawable.bg_tab_off else R.drawable.bg_tab_on)
        tabUnread.setBackgroundResource(if (unreadOnly) R.drawable.bg_tab_on else R.drawable.bg_tab_off)
        tabAll.setTextColor(if (unreadOnly) off else on)
        tabUnread.setTextColor(if (unreadOnly) on else off)
        render()
    }

    private fun load() {
        if (!isAdded) return
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val (list, _) = Repo.messages(requireContext())
                all = list
                val unread = list.count { it.readFlag == 0 }
                tvUnreadChip.visibility = if (unread > 0) View.VISIBLE else View.GONE
                tvUnreadChip.text = getString(R.string.message_unread_count, unread)
                render()
            } catch (e: Exception) {
                all = emptyList()
                render()
                tvEmpty.text = e.message ?: getString(R.string.message_empty)
            }
        }
    }

    private fun render() {
        val shown = if (unreadOnly) all.filter { it.readFlag == 0 } else all
        adapter.submit(shown)
        val empty = shown.isEmpty()
        emptyBox.visibility = if (empty) View.VISIBLE else View.GONE
        rv.visibility = if (empty) View.GONE else View.VISIBLE
        if (empty) tvEmpty.text = getString(R.string.message_empty)
    }

    private fun markRead(item: MessageItem) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                Repo.markRead(requireContext(), item.id)
                Toast.makeText(requireContext(), R.string.message_marked, Toast.LENGTH_SHORT).show()
                load()
            } catch (e: Exception) {
                Toast.makeText(requireContext(), e.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}