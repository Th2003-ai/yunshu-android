package com.example.yunshu.ui

import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.yunshu.R
import com.example.yunshu.model.AttendanceItem
import com.example.yunshu.net.Repo
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 考勤打卡：今日上班/下班打卡 + 本月记录。
 * 规则由后端给（09:00 - 18:00），本页只展示与触发。
 */
class AttendanceActivity : AppCompatActivity() {

    private lateinit var tvToday: TextView
    private lateinit var tvClock: TextView
    private lateinit var tvRule: TextView
    private lateinit var tvStatus: TextView
    private lateinit var recordBox: LinearLayout
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_attendance)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        tvToday = findViewById(R.id.tvToday)
        tvClock = findViewById(R.id.tvClock)
        tvRule = findViewById(R.id.tvRule)
        tvStatus = findViewById(R.id.tvTodayStatus)
        recordBox = findViewById(R.id.recordBox)
        tvEmpty = findViewById(R.id.tvEmpty)

        tvClock.text = LocalDateTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

        findViewById<MaterialButton>(R.id.btnIn).setOnClickListener { punch(true) }
        findViewById<MaterialButton>(R.id.btnOut).setOnClickListener { punch(false) }
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            try {
                val today = Repo.attendanceToday(this@AttendanceActivity)
                tvToday.text = today.today
                tvRule.text = getString(R.string.att_rule, today.workStart, today.workEnd)
                val rec = today.record
                tvStatus.text = if (rec == null) {
                    getString(R.string.att_none)
                } else {
                    buildString {
                        append(getString(R.string.att_in_at, rec.checkIn.ifEmpty { "--:--" }))
                        append("  ")
                        append(getString(R.string.att_out_at, rec.checkOut.ifEmpty { "--:--" }))
                        append("  ")
                        append(rec.statusName)
                    }
                }
                renderRecords(Repo.attendanceList(this@AttendanceActivity, month()))
            } catch (e: Exception) {
                Toast.makeText(this@AttendanceActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun punch(checkIn: Boolean) {
        lifecycleScope.launch {
            try {
                if (checkIn) Repo.checkIn(this@AttendanceActivity)
                else Repo.checkOut(this@AttendanceActivity)
                Toast.makeText(
                    this@AttendanceActivity,
                    if (checkIn) R.string.att_checked_in else R.string.att_checked_out,
                    Toast.LENGTH_SHORT
                ).show()
                load()
            } catch (e: Exception) {
                // 重复打卡等业务异常直接展示后端文案
                Toast.makeText(this@AttendanceActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun renderRecords(list: List<AttendanceItem>) {
        recordBox.removeAllViews()
        tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
        val adapter = LineAdapter()
        list.forEachIndexed { index, item ->
            val row = layoutInflater.inflate(R.layout.item_line, recordBox, false)
            val holder = LineAdapter.Holder(row)
            holder.bind(
                LineRow(
                    title = item.date,
                    sub = "${getString(R.string.att_in_at, item.checkIn.ifEmpty { "--:--" })}   " +
                        getString(R.string.att_out_at, item.checkOut.ifEmpty { "--:--" }),
                    trailing = item.statusName
                )
            )
            recordBox.addView(row, index)
        }
    }

    private fun month(): String = LocalDateTime.now().let {
        String.format("%04d-%02d", it.year, it.monthValue)
    }
}
