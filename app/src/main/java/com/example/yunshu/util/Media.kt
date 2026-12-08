package com.example.yunshu.util

import android.content.Context
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import android.widget.VideoView

/**
 * 多媒体工具（课程「多媒体应用开发」）：
 *  - MediaPlayer 播放系统提示音（新待办 / 新公告）
 *  - VideoView 预留播放宣传片（演示用）
 * 播放完立即 release，避免泄漏。
 */
object Media {

    private const val TAG = "Media"
    private var player: MediaPlayer? = null

    /** 播放系统通知音；没有可播放资源就静默失败 */
    fun ding(context: Context, uri: Uri? = null) {
        try {
            player?.release()
            val sound = uri ?: android.media.RingtoneManager.getDefaultUri(
                android.media.RingtoneManager.TYPE_NOTIFICATION
            )
            player = MediaPlayer().apply {
                setDataSource(context, sound)
                setOnCompletionListener { it.release() }
                prepare()
                start()
            }
        } catch (e: Exception) {
            Log.w(TAG, "ding failed: ${e.message}")
        }
    }

    /** 用 VideoView 播放一段网络/本地视频（答辩演示「多媒体播放」） */
    fun playVideo(view: VideoView, path: String) {
        view.setVideoPath(path)
        view.setOnPreparedListener { it.start() }
        view.start()
    }

    fun release() {
        player?.release()
        player = null
    }
}