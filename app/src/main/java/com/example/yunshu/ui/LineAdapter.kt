package com.example.yunshu.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.example.yunshu.R
import com.google.android.material.button.MaterialButton

/** 通用列表行数据：申请记录 / 考勤 / 工资条 / 培训 / 会议室都用它渲染 */
data class LineRow(
    val title: String,
    val sub: String,
    val trailing: String = "",
    val action: String? = null,
    val onAction: (() -> Unit)? = null,
    val onClick: (() -> Unit)? = null
)

/** 通用列表适配器：一个布局 item_line.xml 覆盖多张列表 */
class LineAdapter : RecyclerView.Adapter<LineAdapter.Holder>() {

    private val data = mutableListOf<LineRow>()

    fun submit(list: List<LineRow>) {
        data.clear()
        data.addAll(list)
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
        Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_line, parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(data[position])

    override fun getItemCount(): Int = data.size

    class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
        private val tvSub: TextView = itemView.findViewById(R.id.tvSub)
        private val tvTrailing: TextView = itemView.findViewById(R.id.tvTrailing)
        private val btnAction: MaterialButton = itemView.findViewById(R.id.btnAction)

        fun bind(row: LineRow) {
            tvTitle.text = row.title
            tvSub.text = row.sub
            tvSub.visibility = if (row.sub.isBlank()) View.GONE else View.VISIBLE
            tvTrailing.text = row.trailing
            tvTrailing.visibility = if (row.trailing.isBlank()) View.GONE else View.VISIBLE
            if (row.action != null) {
                btnAction.visibility = View.VISIBLE
                btnAction.text = row.action
                btnAction.setOnClickListener { row.onAction?.invoke() }
            } else {
                btnAction.visibility = View.GONE
            }
            itemView.setOnClickListener { row.onClick?.invoke() }
        }
    }
}
