package com.example.yunshu.ui

import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.example.yunshu.R
import com.google.android.material.appbar.MaterialToolbar

/**
 * 业务办理中心：把六类「都是申请单」的入口合并到一个页面，
 * 每项带图标、名称和一句用途，点进去直接是预置好类型的填写页。
 */
class BizCenterActivity : AppCompatActivity() {

    private data class Entry(
        val type: Int,
        val nameRes: Int,
        val descRes: Int,
        val iconRes: Int,
        val colorRes: Int
    )

    private val entries = listOf(
        Entry(8, R.string.biz_expense, R.string.biz_expense_desc, R.drawable.ic_app_list, R.color.accent_blue),
        Entry(9, R.string.biz_borrow, R.string.biz_borrow_desc, R.drawable.ic_app_calendar, R.color.accent_violet),
        Entry(10, R.string.biz_invoice, R.string.biz_invoice_desc, R.drawable.ic_app_mail, R.color.accent_teal),
        Entry(11, R.string.biz_repair, R.string.biz_repair_desc, R.drawable.ic_app_task, R.color.accent_orange),
        Entry(12, R.string.biz_account, R.string.biz_account_desc, R.drawable.ic_app_person, R.color.accent_pink),
        Entry(13, R.string.biz_device, R.string.biz_device_desc, R.drawable.ic_app_grid, R.color.accent_green)
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_biz_center)
        setSupportActionBar(findViewById<MaterialToolbar>(R.id.toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        findViewById<MaterialToolbar>(R.id.toolbar).setNavigationOnClickListener { finish() }

        val grid = findViewById<GridLayout>(R.id.gridBiz)
        entries.forEach { entry ->
            val item = layoutInflater.inflate(R.layout.item_biz, grid, false)
            val color = ContextCompat.getColor(this, entry.colorRes)
            item.findViewById<ImageView>(R.id.ivBizIcon).apply {
                setImageResource(entry.iconRes)
                backgroundTintList = ColorStateList.valueOf(color)
            }
            item.findViewById<TextView>(R.id.tvBizName).setText(entry.nameRes)
            item.findViewById<TextView>(R.id.tvBizDesc).setText(entry.descRes)
            item.setOnClickListener {
                startActivity(
                    Intent(this, HrApplyActivity::class.java).putExtra("type", entry.type)
                )
            }
            grid.addView(item)
        }
    }
}
