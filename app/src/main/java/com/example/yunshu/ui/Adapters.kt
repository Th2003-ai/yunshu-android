package com.example.yunshu.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.yunshu.R
import com.example.yunshu.model.ApplyItem
import com.example.yunshu.model.MessageItem
import com.example.yunshu.model.NoticeItem
import com.example.yunshu.model.TodoItem

/**
 * 全部列表适配器放在一个文件里（RecyclerView.Adapter + ViewHolder），
 * 课程重点：onCreateViewHolder / onBindViewHolder / ViewHolder 复用。
 */

class TodoAdapter(private val onItemClick: (TodoItem) -> Unit) :
    RecyclerView.Adapter<TodoAdapter.Holder>() {

    private val data = mutableListOf<TodoItem>()

    fun submit(items: List<TodoItem>) {
        data.clear()
        data.addAll(items)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_todo, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(data[position])

    override fun getItemCount(): Int = data.size

    inner class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvBiz: TextView = itemView.findViewById(R.id.tvBiz)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvSummary: TextView = itemView.findViewById(R.id.tvSummary)
        private val tvMeta: TextView = itemView.findViewById(R.id.tvMeta)
        private val vAccent: View = itemView.findViewById(R.id.vAccent)

        fun bind(item: TodoItem) {
            tvBiz.text = item.bizName
            tvTitle.text = item.title.ifEmpty { item.applyNo }
            tvStatus.text = item.statusName
            tvSummary.text = item.summary.ifEmpty { item.applyNo }
            tvMeta.text = listOf(item.applicantName, item.deptName, item.createTime)
                .filter { it.isNotEmpty() && it != "null" }.joinToString(" · ")
            // 左侧竖条按业务类型分色，一眼区分申领单 / 通用申请
            val isForm = item.bizType == "APPLY_FORM"
            vAccent.setBackgroundColor(
                itemView.context.getColor(if (isForm) R.color.accent_blue else R.color.accent_violet)
            )
            itemView.setOnClickListener { onItemClick(item) }
        }
    }
}

/**
 * 消息列表。点整条 = 标为已读，点右下角「标为已读」= 只标这条。
 */
class MessageAdapter(
    private val onItemClick: (MessageItem) -> Unit = {},
    private val onMarkRead: (MessageItem) -> Unit = {}
) : RecyclerView.Adapter<MessageAdapter.Holder>() {

    private val data = mutableListOf<MessageItem>()

    fun submit(items: List<MessageItem>) {
        data.clear()
        data.addAll(items)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_message, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(data[position])

    override fun getItemCount(): Int = data.size

    inner class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvContent: TextView = itemView.findViewById(R.id.tvContent)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val tvUnread: View = itemView.findViewById(R.id.tvUnread)
        private val ivType: android.widget.ImageView = itemView.findViewById(R.id.ivType)
        private val btnMark: TextView = itemView.findViewById(R.id.btnMark)

        fun bind(item: MessageItem) {
            tvTitle.text = item.title
            tvContent.text = item.content
            tvTime.text = item.createTime
            val unread = item.readFlag == 0
            tvUnread.visibility = if (unread) View.VISIBLE else View.GONE
            btnMark.visibility = if (unread) View.VISIBLE else View.GONE
            // 公告类消息用铃铛图标，其余（审批结果等）用对勾图标
            val isNotice = item.title.contains("公告") || item.content.contains("公告")
            ivType.setImageResource(if (isNotice) R.drawable.ic_app_bell else R.drawable.ic_app_task)
            ivType.imageTintList = android.content.res.ColorStateList.valueOf(
                itemView.context.getColor(if (isNotice) R.color.accent_blue else R.color.accent_green)
            )
            itemView.setOnClickListener { onItemClick(item) }
            btnMark.setOnClickListener { onMarkRead(item) }
        }
    }
}

class NoticeAdapter(private val onItemClick: (NoticeItem) -> Unit) :
    RecyclerView.Adapter<NoticeAdapter.Holder>() {

    private val data = mutableListOf<NoticeItem>()

    fun submit(items: List<NoticeItem>) {
        data.clear()
        data.addAll(items)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_notice, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(data[position])

    override fun getItemCount(): Int = data.size

    inner class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvCategory: TextView = itemView.findViewById(R.id.tvCategory)
        private val tvTop: View = itemView.findViewById(R.id.tvTop)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvContent: TextView = itemView.findViewById(R.id.tvContent)

        fun bind(item: NoticeItem) {
            tvCategory.text = item.categoryName
            tvTop.visibility = if (item.topFlag == 1) View.VISIBLE else View.GONE
            tvTime.text = item.createTime.take(16)
            tvTitle.text = item.title
            tvContent.text = item.content
            itemView.setOnClickListener { onItemClick(item) }
        }
    }
}

class ApplyAdapter(private val onItemClick: (ApplyItem) -> Unit) :
    RecyclerView.Adapter<ApplyAdapter.Holder>() {

    private val data = mutableListOf<ApplyItem>()

    fun submit(items: List<ApplyItem>) {
        data.clear()
        data.addAll(items)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_apply, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(data[position])

    override fun getItemCount(): Int = data.size

    inner class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvNo: TextView = itemView.findViewById(R.id.tvNo)
        private val tvStatus: TextView = itemView.findViewById(R.id.tvStatus)
        private val tvGoods: TextView = itemView.findViewById(R.id.tvGoods)
        private val tvReason: TextView = itemView.findViewById(R.id.tvReason)
        private val tvTime: TextView = itemView.findViewById(R.id.tvTime)

        fun bind(item: ApplyItem) {
            tvNo.text = item.applyNo
            tvStatus.text = item.statusName
            tvGoods.text = item.goodsSummary.ifEmpty { "共 ${item.totalQuantity} 件" }
            tvReason.text = if (item.rejectReason.isNotEmpty()) "驳回原因：${item.rejectReason}"
            else "事由：${item.applyReason}"
            tvTime.text = item.createTime
            itemView.setOnClickListener { onItemClick(item) }
        }
    }
}