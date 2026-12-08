package com.example.yunshu.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.fragment.app.Fragment
import com.example.yunshu.BuildConfig
import com.example.yunshu.R
import com.example.yunshu.data.Prefs
import java.io.File

/**
 * 我的页签：渐变头部、设置项（服务器 / 语言 / 清缓存 / 反馈 / 关于）、退出登录。
 * 语言切换用 AppCompatDelegate.setApplicationLocales（多语言实验要求）。
 */
class ProfileFragment : Fragment() {

    private lateinit var tvName: TextView
    private lateinit var tvMeta: TextView
    private lateinit var tvAvatar: TextView
    private val langButtons = mutableListOf<Pair<String, com.google.android.material.button.MaterialButton>>()

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View = inflater.inflate(R.layout.fragment_profile, container, false)

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        tvAvatar = view.findViewById(R.id.tvAvatar)
        tvName = view.findViewById(R.id.tvName)
        tvMeta = view.findViewById(R.id.tvMeta)

        val nickname = Prefs.nickname(requireContext()).orEmpty()
        tvAvatar.text = nickname.take(1).ifEmpty { "枢" }
        tvName.text = nickname.ifEmpty { Prefs.username(requireContext()).orEmpty() }
        tvMeta.text = listOf(Prefs.dept(requireContext()), Prefs.roles(requireContext()))
            .filter { it.isNotBlank() }.joinToString(" · ")
        view.findViewById<TextView>(R.id.tvVersion).text =
            getString(R.string.profile_version, BuildConfig.VERSION_NAME)

        // 服务器行
        bindRow(view.findViewById(R.id.rowServer), R.drawable.ic_app_grid, R.color.accent_blue) {
            Prefs.server(requireContext())
        }.setOnClickListener {
            Toast.makeText(requireContext(), Prefs.server(requireContext()), Toast.LENGTH_SHORT).show()
        }

        // 清理缓存：只清 cacheDir，不动登录态
        val cacheRow = bindRow(view.findViewById(R.id.rowCache), R.drawable.ic_app_task, R.color.accent_orange) {
            cacheSize()
        }
        cacheRow.setOnClickListener {
            requireContext().cacheDir.deleteRecursively()
            Toast.makeText(requireContext(), R.string.profile_cache_done, Toast.LENGTH_SHORT).show()
            cacheRow.findViewById<TextView>(R.id.tvValue).text = cacheSize()
        }

        bindRow(view.findViewById(R.id.rowFeedback), R.drawable.ic_app_mail, R.color.accent_violet) { "" }
            .setOnClickListener {
                Toast.makeText(requireContext(), R.string.profile_feedback_done, Toast.LENGTH_SHORT).show()
            }

        bindRow(view.findViewById(R.id.rowAbout), R.drawable.ic_app_person, R.color.accent_teal) {
            getString(R.string.profile_version, BuildConfig.VERSION_NAME)
        }.setOnClickListener {
            Toast.makeText(requireContext(), getString(R.string.app_name), Toast.LENGTH_SHORT).show()
        }

        langButtons += "zh-CN" to view.findViewById(R.id.btnZh)
        langButtons += "en" to view.findViewById(R.id.btnEn)
        langButtons += "fr" to view.findViewById(R.id.btnFr)
        langButtons.forEach { (tag, btn) -> btn.setOnClickListener { switchLang(tag) } }
        highlightLang()

        view.findViewById<View>(R.id.btnLogout).setOnClickListener { logout() }
    }

    /** 给 item_setting 里的图标上色并填默认值，返回整行方便挂点击。 */
    private fun bindRow(row: View, icon: Int, color: Int, value: () -> String): View {
        val label = when (row.id) {
            R.id.rowServer -> R.string.profile_server
            R.id.rowCache -> R.string.profile_cache
            R.id.rowFeedback -> R.string.profile_feedback
            else -> R.string.profile_about
        }
        row.findViewById<TextView>(R.id.tvLabel).setText(label)
        row.findViewById<TextView>(R.id.tvValue).text = value()
        val iv = row.findViewById<ImageView>(R.id.ivIcon)
        iv.setImageResource(icon)
        iv.imageTintList = android.content.res.ColorStateList.valueOf(requireContext().getColor(color))
        return row
    }

    private fun cacheSize(): String {
        val bytes = File(requireContext().cacheDir.absolutePath).walkBottomUp().filter { it.isFile }
            .sumOf { it.length() }
        return when {
            bytes > 1024 * 1024 -> String.format("%.1f MB", bytes / 1024f / 1024f)
            bytes > 1024 -> "${bytes / 1024} KB"
            else -> "$bytes B"
        }
    }

    private fun switchLang(tag: String) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        highlightLang()
    }

    /** 当前生效的语言按钮用实心蓝 + 勾，其余描边。 */
    private fun highlightLang() {
        val current = AppCompatDelegate.getApplicationLocales()
        val tag = current.toLanguageTags().ifEmpty { "zh-CN" }
        val labels = mapOf("zh-CN" to "中文", "en" to "English", "fr" to "Français")
        langButtons.forEach { (t, btn) ->
            val on = tag.startsWith(t.take(2))
            btn.text = if (on) "${labels[t]} ✓" else labels[t]
            btn.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(
                    requireContext().getColor(if (on) R.color.brand else android.R.color.white)
                )
            )
            btn.setTextColor(requireContext().getColor(if (on) android.R.color.white else R.color.text_main))
        }
    }

    private fun logout() {
        Prefs.clearSession(requireContext())
        startActivity(Intent(requireContext(), LoginActivity::class.java))
        activity?.finish()
    }
}