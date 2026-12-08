package com.example.yunshu.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.yunshu.R
import com.example.yunshu.data.NoticeDb
import com.example.yunshu.model.NoticeItem
import com.example.yunshu.net.Repo
import com.example.yunshu.util.Media
import com.google.android.material.appbar.MaterialToolbar
import kotlinx.coroutines.launch

/**
 * 公告列表：先读 SQLite 缓存（离线可用），再请求后端刷新并写回缓存。
 * 有新增公告时用 MediaPlayer 播放提示音（多媒体）。
 */
class NoticeListActivity : AppCompatActivity() {

    private lateinit var rv: RecyclerView
    private lateinit var tvEmpty: TextView
    private lateinit var toolbar: MaterialToolbar
    private val adapter = NoticeAdapter { item -> openDetail(item) }
    private var db: NoticeDb? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notice_list)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        rv = findViewById(R.id.rv)
        tvEmpty = findViewById(R.id.tvEmpty)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        db = NoticeDb(this)
        showCache()
        refresh()
    }

    private fun showCache() {
        val cached = db?.queryAll().orEmpty()
        adapter.submit(cached)
        tvEmpty.visibility = if (cached.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun refresh() {
        lifecycleScope.launch {
            try {
                val (list, _) = Repo.notices(this@NoticeListActivity, page = 1, size = 50)
                val before = db?.queryAll()?.size ?: 0
                db?.replaceAll(list)
                adapter.submit(list)
                tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
                if (list.size > before) Media.ding(this@NoticeListActivity)
            } catch (e: Exception) {
                // 网络失败时保留缓存内容
                if (db?.queryAll().isNullOrEmpty()) {
                    Toast.makeText(this@NoticeListActivity, e.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun openDetail(item: NoticeItem) {
        // Intent + putExtra：Activity 之间传值（课程重点）
        val intent = Intent(this, NoticeDetailActivity::class.java).apply {
            putExtra(NoticeDetailActivity.EXTRA_TITLE, item.title)
            putExtra(NoticeDetailActivity.EXTRA_CATEGORY, item.categoryName)
            putExtra(NoticeDetailActivity.EXTRA_PUBLISHER, item.publisherName)
            putExtra(NoticeDetailActivity.EXTRA_TIME, item.createTime)
            putExtra(NoticeDetailActivity.EXTRA_CONTENT, item.content)
        }
        startActivity(intent)
    }

    override fun onDestroy() {
        Media.release()
        db?.close()
        super.onDestroy()
    }
}