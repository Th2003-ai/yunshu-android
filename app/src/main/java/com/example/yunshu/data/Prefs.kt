package com.example.yunshu.data

import android.content.Context
import android.content.SharedPreferences
import com.example.yunshu.BuildConfig

/**
 * 轻量本地存储：账号、Token、服务器地址。
 * 对应课程「数据存储与访问」中的 SharedPreferences。
 */
object Prefs {

    private const val FILE = "yunshu_prefs"
    private const val KEY_SERVER = "server"
    private const val KEY_TOKEN = "token"
    private const val KEY_USERNAME = "username"
    private const val KEY_NICKNAME = "nickname"
    private const val KEY_DEPT = "dept"
    private const val KEY_ROLES = "roles"

    private fun sp(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun server(context: Context): String =
        sp(context).getString(KEY_SERVER, null) ?: BuildConfig.DEFAULT_BASE_URL

    fun setServer(context: Context, value: String) =
        sp(context).edit().putString(KEY_SERVER, value.trim().trimEnd('/')).apply()

    fun token(context: Context): String? = sp(context).getString(KEY_TOKEN, null)

    fun username(context: Context): String = sp(context).getString(KEY_USERNAME, "") ?: ""

    fun nickname(context: Context): String =
        sp(context).getString(KEY_NICKNAME, null) ?: username(context)

    fun dept(context: Context): String = sp(context).getString(KEY_DEPT, "") ?: ""

    fun roles(context: Context): String = sp(context).getString(KEY_ROLES, "") ?: ""

    /** 登录成功后一次性写入会话信息 */
    fun saveSession(
        context: Context,
        token: String,
        username: String,
        nickname: String,
        dept: String,
        roles: String
    ) {
        sp(context).edit()
            .putString(KEY_TOKEN, token)
            .putString(KEY_USERNAME, username)
            .putString(KEY_NICKNAME, nickname)
            .putString(KEY_DEPT, dept)
            .putString(KEY_ROLES, roles)
            .apply()
    }

    fun clearSession(context: Context) {
        sp(context).edit()
            .remove(KEY_TOKEN)
            .remove(KEY_NICKNAME)
            .remove(KEY_DEPT)
            .remove(KEY_ROLES)
            .apply()
    }

    fun isLoggedIn(context: Context): Boolean = !token(context).isNullOrBlank()
}