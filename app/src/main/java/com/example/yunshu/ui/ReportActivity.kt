package com.example.yunshu.ui

import com.example.yunshu.R
import com.example.yunshu.net.Repo
import com.google.android.material.chip.ChipGroup
import org.json.JSONObject
import java.time.LocalDate

/** 日报周报：我的汇报 / 全部汇报（有权限时），可筛选类型并新建 */
class ReportActivity : CollabListActivity() {

    private var scope = "mine"
    private var currentType: Int? = null

    private val types = intArrayOf(1, 2)

    override fun titleRes() = R.string.collab_report_title

    override fun newTextRes() = R.string.collab_report_new

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_report_mine, true) {
            scope = "mine"
            reload()
        }
        addChip(group, R.string.collab_report_all) {
            scope = "all"
            reload()
        }
        addChip(group, R.string.collab_report_daily) {
            currentType = 1
            reload()
        }
        addChip(group, R.string.collab_report_weekly) {
            currentType = 2
            reload()
        }
    }

    override suspend fun fetch(): List<LineRow> = Repo.reports(this, scope, currentType).map { item ->
        LineRow(
            title = item.title.ifBlank { typeName(item.reportType) + " · " + item.reportDate },
            sub = listOf(item.reportDate, item.userName, item.deptName)
                .filter { it.isNotBlank() }
                .joinToString(" · "),
            trailing = typeName(item.reportType),
            onClick = {
                showDetail(
                    item.title.ifBlank { typeName(item.reportType) + " · " + item.reportDate },
                    listOf(item.content, item.nextPlan.takeIf { it.isNotBlank() }?.let { "下一步：$it" } ?: "")
                        .filter { it.isNotBlank() }
                        .joinToString("\n\n")
                )
            }
        )
    }

    override fun onCreateItem() {
        val labels = arrayOf(getString(R.string.collab_report_daily), getString(R.string.collab_report_weekly))
        FormDialog(this, R.string.collab_report_new)
            .picker(R.string.collab_report_type, labels[0]) { edit ->
                showChoice(this, R.string.collab_report_type, labels, edit)
            }
            .picker(R.string.collab_field_date, LocalDate.now().toString()) { pickDate(it) }
            .text(R.string.collab_field_title)
            .area(R.string.collab_field_work)
            .area(R.string.collab_field_next)
            .show { v ->
                val date = v[1]
                val content = v[3]
                if (date.isBlank()) {
                    toast(getString(R.string.collab_need_date))
                    return@show
                }
                if (content.isBlank()) {
                    toast(getString(R.string.collab_need_content))
                    return@show
                }
                val body = JSONObject()
                    .put("reportType", types[labels.indexOf(v[0]).coerceAtLeast(0)])
                    .put("reportDate", date)
                    .put("title", v[2])
                    .put("content", content)
                    .put("nextPlan", v[4])
                runTask {
                    Repo.createReport(this, body)
                    toast(getString(R.string.collab_saved))
                    scope = "mine"
                    reload()
                }
            }
    }

    private fun typeName(type: Int): String =
        getString(if (type == 2) R.string.collab_report_weekly else R.string.collab_report_daily)
}
