package com.example.yunshu.ui

import android.os.Bundle
import android.text.Editable
import android.text.TextWatcher
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.yunshu.R
import com.example.yunshu.model.GoodsItem
import com.example.yunshu.net.Repo
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch

/**
 * 提交申领：用品列表 + 每行数量输入 + 事由。
 * 数量写回 GoodsItem.quantity，提交时过滤 quantity>0 的用品。
 */
class ApplySubmitActivity : AppCompatActivity() {

    private lateinit var rv: RecyclerView
    private lateinit var etReason: EditText
    private lateinit var tvEmpty: TextView
    private val adapter = GoodsAdapter()
    private val goods = mutableListOf<GoodsItem>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_apply_submit)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        rv = findViewById(R.id.rv)
        etReason = findViewById(R.id.etReason)
        tvEmpty = findViewById(R.id.tvEmpty)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        findViewById<View>(R.id.btnSubmit).setOnClickListener { submit() }
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            try {
                val list = Repo.goodsOptions(this@ApplySubmitActivity)
                goods.clear()
                goods.addAll(list)
                adapter.submit(goods)
                tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                tvEmpty.visibility = View.VISIBLE
                tvEmpty.text = e.message ?: getString(R.string.apply_goods_empty)
            }
        }
    }

    private fun submit() {
        val picked = goods.filter { it.quantity > 0 }
        if (picked.isEmpty()) {
            Toast.makeText(this, R.string.apply_no_selection, Toast.LENGTH_SHORT).show()
            return
        }
        lifecycleScope.launch {
            try {
                Repo.submitApply(this@ApplySubmitActivity, picked, etReason.text.toString().trim())
                Toast.makeText(this@ApplySubmitActivity, R.string.apply_success, Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                // 例如后端 Redis 防重复提交抛出的 600 业务异常
                Toast.makeText(this@ApplySubmitActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    /** 用品行适配器：每行一个数量输入框 */
    private inner class GoodsAdapter : RecyclerView.Adapter<GoodsAdapter.Holder>() {

        private val data = mutableListOf<GoodsItem>()

        fun submit(list: List<GoodsItem>) {
            data.clear()
            data.addAll(list)
            notifyDataSetChanged()
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder =
            Holder(LayoutInflater.from(parent.context).inflate(R.layout.item_goods, parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) = holder.bind(data[position])

        override fun getItemCount(): Int = data.size

        inner class Holder(itemView: View) : RecyclerView.ViewHolder(itemView) {
            private val tvName: TextView = itemView.findViewById(R.id.tvName)
            private val tvSpec: TextView = itemView.findViewById(R.id.tvSpec)
            private val etQty: EditText = itemView.findViewById(R.id.etQty)
            private var watcher: TextWatcher? = null

            fun bind(item: GoodsItem) {
                tvName.text = item.name
                tvSpec.text = "${item.spec} · 库存 ${item.stock}${item.unit}"
                watcher?.let { etQty.removeTextChangedListener(it) }
                etQty.setText(if (item.quantity > 0) item.quantity.toString() else "")
                watcher = object : TextWatcher {
                    override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                    override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {
                        item.quantity = s?.toString()?.toIntOrNull() ?: 0
                    }
                    override fun afterTextChanged(s: Editable?) {}
                }
                etQty.addTextChangedListener(watcher)
            }
        }
    }
}