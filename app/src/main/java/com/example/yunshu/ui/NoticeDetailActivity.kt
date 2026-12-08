package com.example.yunshu.ui

import android.os.Bundle
import android.util.Log
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.yunshu.R
import com.google.android.material.appbar.MaterialToolbar

/**
 * 公告详情：接收 Intent 传值并展示，同时打 Logcat 记录生命周期（答辩演示 Logcat 调试）。
 */
class NoticeDetailActivity : AppCompatActivity() {

    companion object {
        private const val TAG = "NoticeDetail"
        const val EXTRA_TITLE = "title"
        const val EXTRA_CATEGORY = "category"
        const val EXTRA_PUBLISHER = "publisher"
        const val EXTRA_TIME = "time"
        const val EXTRA_CONTENT = "content"
    }

    private val mark = "yunshu"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_notice_detail)
        Log.d(TAG, "onCreate: $mark")

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        val title = intent.getStringExtra(EXTRA_TITLE).orEmpty()
        val category = intent.getStringExtra(EXTRA_CATEGORY).orEmpty()
        val publisher = intent.getStringExtra(EXTRA_PUBLISHER).orEmpty()
        val time = intent.getStringExtra(EXTRA_TIME).orEmpty()
        val content = intent.getStringExtra(EXTRA_CONTENT).orEmpty()

        titleHead = title
        toolbar.title = category.ifEmpty { getString(R.string.title_notice_detail) }

        findViewById<TextView>(R.id.tvTitle).text = title
        findViewById<TextView>(R.id.tvMeta).text =
            listOf(publisher, time.replace("T", " ")).filter { it.isNotEmpty() }.joinToString(" · ")
        findViewById<TextView>(R.id.tvContent).text = content
    }

    private var titleHead: String = ""

    override fun onStart() {
        super.onStart()
        Log.d(TAG, "onStart: $mark")
    }

    override fun onResume() {
        super.onResume()
        Log.d(TAG, "onResume: $mark")
    }

    override fun onPause() {
        super.onPause()
        Log.d(TAG, "onPause: $mark")
    }

    override fun onStop() {
        super.onStop()
        Log.d(TAG, "onStop: $mark")
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "onDestroy: $mark $titleHead")
    }
}