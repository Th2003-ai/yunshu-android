package com.example.yunshu.ui

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.fragment.app.Fragment
import com.example.yunshu.R
import com.example.yunshu.service.TodoPollService
import com.google.android.material.bottomnavigation.BottomNavigationView

/**
 * 主容器：FrameLayout + Fragment 切页（课程里的「仿微信四页签」做法）。
 * 同时负责启动轮询服务、动态注册广播接收器（onStart 注册 / onStop 注销）。
 */
class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    private val workbench = WorkbenchFragment()
    private val todo = TodoFragment()
    private val message = MessageFragment()
    private val profile = ProfileFragment()
    private var current: Fragment = workbench

    /** 动态注册的广播接收器：待办轮询服务算出新数量后通知界面刷新 */
    private val todoReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val count = intent?.getIntExtra(TodoPollService.EXTRA_COUNT, 0) ?: 0
            if (current is TodoFragment) (current as TodoFragment).refresh()
            if (count > 0) {
                // 页面在前台时不弹通知，只刷新界面；通知由服务在后台发
                bottomNav.getOrCreateBadge(R.id.nav_todo).apply {
                    isVisible = true
                    number = count
                }
            } else {
                bottomNav.removeBadge(R.id.nav_todo)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        bottomNav = findViewById(R.id.bottomNav)

        show(workbench)
        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_workbench -> show(workbench)
                R.id.nav_todo -> show(todo)
                R.id.nav_message -> show(message)
                R.id.nav_profile -> show(profile)
            }
            true
        }

        // 先同步一次待办数量展示角标
        NotificationHelper.ensureChannel(this)
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(TodoPollService.ACTION_TODO_CHANGED)
        // Android 13+ 显式声明接收器是否对外暴露
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(todoReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(todoReceiver, filter)
        }
        startService(Intent(this, TodoPollService::class.java))
    }

    override fun onStop() {
        super.onStop()
        unregisterReceiver(todoReceiver)
        stopService(Intent(this, TodoPollService::class.java))
    }

    fun switchTab(itemId: Int) {
        bottomNav.selectedItemId = itemId
    }

    private fun show(fragment: Fragment) {
        // 已在容器里就不重复添加（首次进入时 current 就是 workbench，不能靠 !== 判断）
        if (fragment.isAdded) return
        supportFragmentManager.beginTransaction()
            .replace(R.id.container, fragment)
            .commit()
        current = fragment
    }
}