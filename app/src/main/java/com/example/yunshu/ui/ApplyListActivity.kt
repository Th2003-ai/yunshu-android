package com.example.yunshu.ui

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

/**
 * 我的申领：RecyclerView 展示 /api/apply/form/my。
 * 右下角 FAB 跳到「提交申领」。
 */
class ApplyListActivity : AppCompatActivity() {

    private lateinit var rv: RecyclerView
    private lateinit var tvEmpty: TextView
    private val adapter = ApplyAdapter { item ->
        Toast.makeText(this, "${item.applyNo} · ${item.statusName}", Toast.LENGTH_SHORT).show()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_apply_list)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        rv = findViewById(R.id.rv)
        tvEmpty = findViewById(R.id.tvEmpty)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        findViewById<View>(R.id.fab).setOnClickListener {
            startActivity(android.content.Intent(this, ApplySubmitActivity::class.java))
        }
        load()
    }

    override fun onResume() {
        super.onResume()
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            try {
                val (list, _) = Repo.myApplies(this@ApplyListActivity, page = 1, size = 50)
                adapter.submit(list)
                tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                tvEmpty.visibility = View.VISIBLE
                tvEmpty.text = e.message ?: getString(R.string.apply_empty)
            }
        }
    }
}