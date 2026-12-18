package com.example.yunshu.ui

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import com.example.yunshu.R
import com.example.yunshu.data.Prefs
import com.example.yunshu.databinding.FragmentWorkbenchBinding
import com.example.yunshu.model.MenuNode
import com.example.yunshu.net.Repo
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 工作台：按后端下发的菜单动态生成应用宫格（与网页端同源），
 * 点击应用按 path 路由到对应页面。
 */
class WorkbenchFragment : Fragment() {

    private var _binding: FragmentWorkbenchBinding? = null
    private val binding get() = _binding!!

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?
    ): View {
        _binding = FragmentWorkbenchBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        renderUser()
        binding.cardNotice.setOnClickListener {
            startActivity(Intent(requireContext(), NoticeListActivity::class.java))
        }
        loadData()
    }

    override fun onResume() {
        super.onResume()
        loadTodo()
    }

    private fun renderUser() {
        val ctx = requireContext()
        val nickname = Prefs.nickname(ctx)
        val dept = Prefs.dept(ctx)
        val roles = Prefs.roles(ctx)
        val hour = SimpleDateFormat("HH", Locale.getDefault()).format(Date()).toInt()
        val greet = when (hour) {
            in 5..11 -> getString(R.string.greet_morning)
            in 12..13 -> getString(R.string.greet_noon)
            in 14..18 -> getString(R.string.greet_afternoon)
            else -> getString(R.string.greet_evening)
        }
        binding.tvGreeting.text = "$greet，$nickname"
        binding.tvSub.text = listOf(dept, roles).filter { it.isNotEmpty() }.joinToString(" · ")
        binding.tvAvatar.text = nickname.take(1).ifEmpty { "云" }
        binding.tvTodoBadge.visibility = View.GONE
    }

    private fun loadData() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val me = Repo.me(requireContext())
                renderGroups(me.menus)
                val (notices, _) = Repo.notices(requireContext(), 1, 1)
                binding.tvNoticeTitle.text =
                    notices.firstOrNull()?.title ?: getString(R.string.notice_empty)
            } catch (e: Exception) {
                binding.tvEmpty.visibility = View.VISIBLE
                binding.tvEmpty.text = e.message
            }
        }
        loadTodo()
    }

    private fun loadTodo() {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val summary = Repo.todoSummary(requireContext())
                binding.tvTodoBadge.visibility = if (summary.total > 0) View.VISIBLE else View.GONE
                binding.tvTodoBadge.text = summary.total.toString()
            } catch (_: Exception) {
                // 忽略：待办数量拉不到不影响工作台
            }
        }
    }
    /** 把菜单树渲染成「分组标题 + 宫格」，每个应用一个颜色 */

    /** 把菜单树渲染成「分组标题 + 4 列宫格」，每个应用一个颜色 */
    private fun renderGroups(menus: List<MenuNode>) {
        val container = binding.groupsContainer
        container.removeAllViews()
        val loose = mutableListOf<MenuNode>()
        var count = 0
        var groupIndex = 0

        menus.forEach { node ->
            val apps = if (node.children.isNotEmpty()) node.children else {
                // 根级就是叶子菜单时收进「快捷入口」
                loose.add(node)
                emptyList()
            }
            if (apps.isNotEmpty()) {
                container.addView(buildGroup(node.name, apps, groupAccent(groupIndex++)))
                count += apps.size
            }
        }
        if (loose.isNotEmpty()) {
            container.addView(buildGroup(getString(R.string.group_quick), loose, groupAccent(groupIndex)))
            count += loose.size
        }
        binding.tvEmpty.visibility = if (count == 0) View.VISIBLE else View.GONE
    }

    /** 分组主色：一组一个颜色，组标题竖条、计数和图标同色，整体配色成体系 */
    private fun groupAccent(index: Int): Int {
        val palette = intArrayOf(
            R.color.accent_blue, R.color.accent_violet, R.color.accent_teal,
            R.color.accent_orange, R.color.accent_pink, R.color.accent_green,
            R.color.accent_cyan, R.color.brand
        )
        return ContextCompat.getColor(requireContext(), palette[index % palette.size])
    }

    private fun buildGroup(title: String, apps: List<MenuNode>, accent: Int): View {
        val item = layoutInflater.inflate(R.layout.item_group, binding.groupsContainer, false)
        item.findViewById<TextView>(R.id.tvGroup).text = title
        item.findViewById<TextView>(R.id.tvCount).apply {
            text = "${apps.size} 个"
            setTextColor(accent)
        }
        item.findViewById<View>(R.id.barGroup).backgroundTintList =
            android.content.res.ColorStateList.valueOf(accent)
        val grid = item.findViewById<GridLayout>(R.id.grid)
        // 应用少于 4 个时按实际数量分列，撑满卡片宽度，避免右侧留白
        grid.columnCount = if (apps.size >= 4) 4 else maxOf(2, apps.size)
        apps.forEach { app ->
            val cell = layoutInflater.inflate(R.layout.item_app, grid, false)
            val ivIcon = cell.findViewById<ImageView>(R.id.ivIcon)
            ivIcon.setImageResource(iconOf(app))
            // 实色底 + 白色图标，同组同色，比花花绿绿更整齐
            ivIcon.imageTintList =
                android.content.res.ColorStateList.valueOf(ContextCompat.getColor(requireContext(), R.color.white))
            ivIcon.backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
            cell.findViewById<TextView>(R.id.tvName).text = app.name
            cell.setOnClickListener { open(app) }
            grid.addView(cell)
        }
        return item
    }

    private fun withAlpha(color: Int, alpha: Float): Int =
        (color and 0x00FFFFFF) or ((alpha * 255).toInt() shl 24)

    /** 菜单 path → 图标；菜单里只存了名字，这里按路径前缀映射 */
    private fun iconOf(app: MenuNode): Int {
        val path = app.path
        val name = app.name
        return when {
            path.startsWith("/apply/create") -> R.drawable.ic_app_edit
            path.startsWith("/apply") -> R.drawable.ic_app_list
            path.startsWith("/notice") -> R.drawable.ic_app_bell
            path.startsWith("/meeting") -> R.drawable.ic_app_office
            path.startsWith("/todo") -> R.drawable.ic_app_task
            path.contains("/hr/employee") || path.contains("/hr/org") -> R.drawable.ic_app_person
            path.contains("attendance") -> R.drawable.ic_app_clock
            path.contains("training") || path.contains("salary") -> R.drawable.ic_app_calendar
            path.contains("/hr/apply") || path.contains("/biz") -> R.drawable.ic_app_edit
            path.contains("/hr/my") || path.contains("certificate") || path.contains("referral") -> R.drawable.ic_app_list
            path.startsWith("/collab/doc") || path.startsWith("/collab/mail") -> R.drawable.ic_app_mail
            path.startsWith("/collab/task") || path.startsWith("/collab/schedule") -> R.drawable.ic_app_task
            path.startsWith("/stock") || path.startsWith("/asset") -> R.drawable.ic_app_grid
            path.startsWith("/approval") -> R.drawable.ic_app_task
            name.contains("考勤") -> R.drawable.ic_app_clock
            name.contains("公告") -> R.drawable.ic_app_bell
            name.contains("会议") -> R.drawable.ic_app_office
            name.contains("申请") -> R.drawable.ic_app_edit
            else -> R.drawable.ic_app_default
        }
    }


    private fun open(app: MenuNode) {
        val path = app.path
        val go = { cls: Class<*>, extra: String? ->
            val i = Intent(requireContext(), cls)
            if (extra != null) i.putExtra("path", extra)
            startActivity(i)
        }
        when {
            path == "/biz" || path.startsWith("/biz/") -> go(BizCenterActivity::class.java, null)
            path.startsWith("/approval") -> go(ApprovalActivity::class.java, null)
            path.startsWith("/stock/goods") -> go(StockGoodsActivity::class.java, null)
            path.startsWith("/stock/outbound") -> go(OutboundActivity::class.java, null)
            path.startsWith("/stock/record") -> go(StockRecordActivity::class.java, null)
            path.startsWith("/stock/supplier") -> go(SupplierActivity::class.java, null)
            path.startsWith("/stock/purchase") -> go(PurchaseActivity::class.java, null)
            path.startsWith("/stock/check") -> go(StockCheckActivity::class.java, null)
            path.startsWith("/stock/dashboard") -> go(BoardActivity::class.java, "stock")
            path.startsWith("/asset/list") || path.startsWith("/asset/ledger") -> go(AssetActivity::class.java, null)
            path.startsWith("/asset/record") -> go(AssetRecordActivity::class.java, null)
            path.startsWith("/board") -> go(BoardActivity::class.java, null)
            path.startsWith("/hr/attendance/stat") -> go(AttendanceStatActivity::class.java, null)
            path.startsWith("/notice") -> go(NoticeListActivity::class.java, null)
            path == "/apply/create" -> go(ApplySubmitActivity::class.java, null)
            path.startsWith("/apply") -> go(ApplyListActivity::class.java, null)
            path.startsWith("/todo") -> (activity as? MainActivity)?.switchTab(R.id.nav_todo)
            path.startsWith("/collab/schedule") -> go(ScheduleActivity::class.java, null)
            path.startsWith("/collab/task") -> go(TaskActivity::class.java, null)
            path.startsWith("/collab/mail") -> go(MailActivity::class.java, null)
            path.startsWith("/collab/doc") -> go(DocActivity::class.java, null)
            path.contains("report") -> go(ReportActivity::class.java, null)
            path.contains("/hr/apply") || path.contains("/biz") ||
                path.contains("certificate") || path.contains("referral") ->
                go(HrApplyActivity::class.java, path)
            path.contains("/hr/my") -> go(HrApplyListActivity::class.java, null)
            path.contains("attendance") -> go(AttendanceActivity::class.java, null)
            path.contains("meeting") -> go(MeetingActivity::class.java, null)
            path.contains("salary") -> go(SalaryActivity::class.java, null)
            path.contains("training") -> go(TrainingActivity::class.java, null)
            else -> toast(getString(R.string.app_planned, app.name))
        }
    }

    private fun toast(text: String) = Toast.makeText(requireContext(), text, Toast.LENGTH_SHORT).show()

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}