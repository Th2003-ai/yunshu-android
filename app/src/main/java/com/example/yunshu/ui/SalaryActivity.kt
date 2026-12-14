package com.example.yunshu.ui

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.yunshu.R
import com.example.yunshu.net.Repo
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch

/** 我的工资条：按月列出基本工资/绩效/扣款/五险一金/实发 */
class SalaryActivity : AppCompatActivity() {

    private val adapter = LineAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        setTitle(R.string.salary_title)
        toolbar.setNavigationOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rv)
        rv.layoutManager = LinearLayoutManager(this@SalaryActivity)
        rv.adapter = adapter
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            val empty = findViewById<TextView>(R.id.tvEmpty)
            try {
                val list = Repo.mySalaries(this@SalaryActivity)
                adapter.submit(list.map { item ->
                    LineRow(
                        title = "${item.month} ${getString(R.string.salary_net)} ￥%.2f".format(item.netSalary),
                        sub = String.format(
                            "%s %.2f · %s %.2f · %s %.2f · %s %.2f",
                            getString(R.string.salary_base), item.baseSalary,
                            getString(R.string.salary_bonus), item.bonus,
                            getString(R.string.salary_deduction), item.deduction,
                            getString(R.string.salary_social), item.socialSecurity
                        ),
                        trailing = if (item.remark.isBlank()) "" else item.remark
                    )
                })
                empty.text = getString(R.string.salary_empty)
                empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                empty.text = e.message
                empty.visibility = View.VISIBLE
            }
        }
    }
}
