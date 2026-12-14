package com.example.yunshu.net

import android.content.Context
import android.content.Intent
import com.example.yunshu.R
import com.example.yunshu.data.Prefs
import com.example.yunshu.ui.LoginActivity
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.ByteArrayOutputStream
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/** 业务异常：后端返回 code != 200 时抛出，message 直接展示给用户 */
class ApiException(message: String) : Exception(message)

/**
 * 极简 HTTP 客户端：HttpURLConnection + org.json，无第三方库。
 * 统一处理后端的 { code, message, data, timestamp } 信封。
 */
object Http {

    private const val TIMEOUT = 15_000

    fun get(context: Context, path: String): JSONObject? = request(context, "GET", path, null)

    fun post(context: Context, path: String, body: JSONObject?): JSONObject? =
        request(context, "POST", path, body)

    fun put(context: Context, path: String, body: JSONObject?): JSONObject? =
        request(context, "PUT", path, body)

    fun delete(context: Context, path: String): JSONObject? = request(context, "DELETE", path, null)

    /** 表单上传（文档空间用）：单文件 + 普通字段，multipart/form-data */
    fun upload(
        context: Context,
        path: String,
        fields: Map<String, String>,
        fileField: String,
        fileName: String,
        mime: String,
        bytes: ByteArray
    ): JSONObject? {
        val boundary = "----Yunshu${System.currentTimeMillis()}"
        val out = ByteArrayOutputStream()
        val crlf = "\r\n"
        fields.forEach { (k, v) ->
            out.write("--$boundary$crlf".toByteArray())
            out.write("Content-Disposition: form-data; name=\"$k\"$crlf$crlf".toByteArray())
            out.write(v.toByteArray(Charsets.UTF_8))
            out.write(crlf.toByteArray())
        }
        out.write("--$boundary$crlf".toByteArray())
        out.write(
            "Content-Disposition: form-data; name=\"$fileField\"; filename=\"$fileName\"$crlf".toByteArray()
        )
        out.write("Content-Type: $mime$crlf$crlf".toByteArray())
        out.write(bytes)
        out.write(crlf.toByteArray())
        out.write("--$boundary--$crlf".toByteArray())

        val conn = open(context, "POST", path).apply {
            doOutput = true
            setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        }
        return try {
            conn.outputStream.use { it.write(out.toByteArray()) }
            envelope(context, conn)
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            throw ApiException(context.getString(R.string.common_network_error))
        } finally {
            conn.disconnect()
        }
    }

    private fun open(context: Context, method: String, path: String): HttpURLConnection {
        val base = Prefs.server(context)
        return (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = TIMEOUT
            readTimeout = TIMEOUT
            setRequestProperty("Accept", "application/json")
            Prefs.token(context)?.takeIf { it.isNotBlank() }?.let {
                setRequestProperty("Authorization", "Bearer $it")
            }
        }
    }

    private fun request(context: Context, method: String, path: String, body: JSONObject?): JSONObject? {
        val conn = open(context, method, path)
        if (body != null) {
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        }
        return try {
            if (body != null) {
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            envelope(context, conn)
        } catch (e: ApiException) {
            throw e
        } catch (e: Exception) {
            throw ApiException(context.getString(R.string.common_network_error))
        } finally {
            conn.disconnect()
        }
    }

    /** 读 { code, message, data } 信封，data 统一成 JSONObject（数组包成 __array） */
    private fun envelope(context: Context, conn: HttpURLConnection): JSONObject? {
        val code = conn.responseCode
        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.let {
            BufferedReader(InputStreamReader(it, Charsets.UTF_8)).use { r -> r.readText() }
        }.orEmpty()

        if (code == 401) {
            // 令牌过期：清本地会话并回登录页，否则用户只会看到"网络异常"
            Prefs.clearSession(context)
            context.startActivity(
                Intent(context, LoginActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            )
            throw ApiException(context.getString(R.string.common_login_expired))
        }
        if (text.isBlank()) return null

        val json = JSONObject(text)
        val bizCode = json.optInt("code", -1)
        if (bizCode != 200) {
            throw ApiException(json.optString("message").ifBlank { "请求失败（$code）" })
        }
        return when (val data = json.opt("data")) {
            is JSONObject -> data
            is JSONArray -> JSONObject().put("__array", data)
            null, JSONObject.NULL -> JSONObject()
            else -> JSONObject().put("value", data)
        }
    }
}
