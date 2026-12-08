package com.example.yunshu.service

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log
import com.example.yunshu.net.Repo
import com.example.yunshu.ui.MainActivity
import com.example.yunshu.ui.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * 待办轮询服务（startService 方式）。
 * 每 30 秒请求一次 /api/todo/summary，数量变化时：
 *  1) sendBroadcast 发给界面刷新角标（对应课程「服务→界面：自定义 action 广播」）；
 *  2) 调 NotificationHelper 发系统通知。
 */
class TodoPollService : Service() {

    companion object {
        private const val TAG = "TodoPollService"
        const val ACTION_TODO_CHANGED = "com.example.yunshu.ACTION_TODO_CHANGED"
        const val EXTRA_COUNT = "count"
        private const val INTERVAL = 30_000L
    }

    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.IO + job)
    private var loop: Job? = null
    private var lastCount = -1

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "onCreate")
        NotificationHelper.ensureChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "onStartCommand")
        if (loop == null) {
            loop = scope.launch {
                while (isActive) {
                    pollOnce()
                    delay(INTERVAL)
                }
            }
        }
        return START_NOT_STICKY
    }

    private suspend fun pollOnce() {
        try {
            val summary = Repo.todoSummary(this)
            val count = summary.total
            if (count != lastCount) {
                // 自定义 action + setPackage：Android 8.0 之后隐式广播必须限定包名
                val broadcast = Intent(ACTION_TODO_CHANGED)
                    .setPackage(packageName)
                    .putExtra(EXTRA_COUNT, count)
                sendBroadcast(broadcast)
                if (lastCount in 0 until count) {
                    NotificationHelper.notifyTodo(this, count)
                }
                lastCount = count
            }
        } catch (e: Exception) {
            Log.w(TAG, "poll failed: ${e.message}")
        }
    }

    override fun onDestroy() {
        Log.d(TAG, "onDestroy")
        job.cancel()
        super.onDestroy()
    }
}