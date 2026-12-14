package com.example.yunshu.ui

import android.app.AlertDialog
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.yunshu.R
import com.example.yunshu.net.Repo
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch

/** 我的申请：通用申请单（15 类）列表，点击看详情与审批意见 */
class HrApplyListActivity : AppCompatActivity() {

    private val adapter = LineAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        setTitle(R.string.my_hr_apply_title)
        toolbar.setNavigationOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rv)
        rv.layoutManager = LinearLayoutManager(this@HrApplyListActivity)
        rv.adapter = adapter
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            val empty = findViewById<TextView>(R.id.tvEmpty)
            try {
                val (list, _) = Repo.myHrApplies(this@HrApplyListActivity)
                adapter.submit(list.map { item ->
                    LineRow(
                        title = "${item.typeName}｜${item.title}",
                        sub = "${item.applyNo} · ${item.createTime}",
                        trailing = item.statusName,
                        onClick = {
                            val msg = buildString {
                                append(getString(R.string.my_hr_apply_reason)).append("：")
                                append(item.reason.ifEmpty { "-" })
                                if (item.approverName.isNotEmpty()) {
                                    append("\n").append(getString(R.string.my_hr_apply_approver))
                                    append("：").append(item.approverName)
                                }
                                if (item.approveRemark.isNotEmpty() &&
                                    !item.approveRemark.equals("null", true)
                                ) {
                                    append("\n").append(getString(R.string.my_hr_apply_remark))
                                    append("：").append(item.approveRemark)
                                }
                            }
                            AlertDialog.Builder(this@HrApplyListActivity)
                                .setTitle(item.title)
                                .setMessage(msg)
                                .setPositiveButton(R.string.common_ok, null)
                                .show()
                        }
                    )
                })
                empty.text = getString(R.string.my_hr_apply_empty)
                empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                empty.text = e.message
                empty.visibility = View.VISIBLE
            }
        }
    }
}
