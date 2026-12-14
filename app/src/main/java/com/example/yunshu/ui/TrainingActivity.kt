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

/** 培训学习：课程列表 + 报名/取消报名（后端 hr_training / hr_training_signup） */
class TrainingActivity : AppCompatActivity() {

    private val adapter = LineAdapter()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_list)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        setTitle(R.string.training_title)
        toolbar.setNavigationOnClickListener { finish() }

        val rv = findViewById<RecyclerView>(R.id.rv)
        rv.layoutManager = LinearLayoutManager(this@TrainingActivity)
        rv.adapter = adapter
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            val empty = findViewById<TextView>(R.id.tvEmpty)
            try {
                val list = Repo.trainings(this@TrainingActivity)
                adapter.submit(list.map { item ->
                    LineRow(
                        title = item.title,
                        sub = buildString {
                            if (item.lecturer.isNotBlank()) append("${item.lecturer} · ")
                            append(item.startTime)
                            if (item.place.isNotBlank()) append(" · ${item.place}")
                            append("\n")
                            append(getString(R.string.training_signup_count, item.signupCount, item.capacity))
                        },
                        trailing = if (item.status == 2) getString(R.string.training_done)
                        else getString(R.string.training_open),
                        action = when {
                            item.status == 2 -> null
                            item.joined -> getString(R.string.training_cancel)
                            else -> getString(R.string.training_signup)
                        },
                        onAction = { toggle(item.id, item.joined) }
                    )
                })
                empty.text = getString(R.string.training_empty)
                empty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                empty.text = e.message
                empty.visibility = View.VISIBLE
            }
        }
    }

    private fun toggle(id: Long, joined: Boolean) {
        lifecycleScope.launch {
            try {
                if (joined) Repo.cancelTraining(this@TrainingActivity, id)
                else Repo.signupTraining(this@TrainingActivity, id)
                Toast.makeText(
                    this@TrainingActivity,
                    if (joined) R.string.training_cancelled else R.string.training_signed,
                    Toast.LENGTH_SHORT
                ).show()
                load()
            } catch (e: Exception) {
                Toast.makeText(this@TrainingActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }
}
