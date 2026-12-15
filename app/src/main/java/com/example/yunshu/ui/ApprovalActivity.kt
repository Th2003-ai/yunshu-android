package com.example.yunshu.ui

import androidx.appcompat.app.AlertDialog
import com.example.yunshu.R
import com.example.yunshu.model.str
import com.example.yunshu.model.ApprovalTaskItem
import com.example.yunshu.net.Repo
import com.google.android.material.chip.ChipGroup
import org.json.JSONObject

/**
 * 审批中心：待审批 / 审批历史。
 * 办公用品申领（APPLY_FORM）与人事行政申请（HR_APPLY）由后端合并成一份待办。
 */
class ApprovalActivity : CollabListActivity() {

    private var pending = true

    override fun titleRes() = R.string.appr_title

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.appr_pending, checked = true) { pending = true; reload() }
        addChip(group, R.string.appr_history) { pending = false; reload() }
    }

    override suspend fun fetch(): List<LineRow> =
        Repo.approvalTasks(this, pending, null).map { task ->
            val act: (() -> Unit)? = if (pending) ({ ask(task) }) else null
            LineRow(
                title = task.title.ifBlank { task.bizName },
                sub = listOf(task.bizName, task.applicantName, task.summary, task.createTime)
                    .filter { it.isNotBlank() }
                    .joinToString(" · "),
                trailing = if (pending) task.bizName else task.statusName,
                action = if (pending) getString(R.string.appr_approve) else null,
                onAction = act,
                onClick = { open(task) }
            )
        }

    /** 点行看单据明细 */
    private fun open(task: ApprovalTaskItem) {
        runTask {
            val json = Repo.approvalDetail(this@ApprovalActivity, task)
            showDetail(task.title, body(task, json))
        }
    }

    /** 行尾按钮：通过 / 驳回 二选一 */
    private fun ask(task: ApprovalTaskItem) {
        val labels = arrayOf(getString(R.string.appr_approve), getString(R.string.appr_reject))
        AlertDialog.Builder(this)
            .setTitle(task.title)
            .setItems(labels) { _, which ->
                if (which == 0) decide(task, true, "") else askReject(task)
            }
            .show()
    }

    private fun askReject(task: ApprovalTaskItem) {
        FormDialog(this, R.string.appr_reject)
            .area(R.string.appr_reason)
            .show { v ->
                val reason = v[0]
                if (reason.isBlank()) {
                    toast(getString(R.string.appr_need_reason))
                    return@show
                }
                decide(task, false, reason)
            }
    }

    private fun decide(task: ApprovalTaskItem, approved: Boolean, reason: String) {
        runTask {
            Repo.approveTask(this@ApprovalActivity, task, approved, reason)
            toast(getString(R.string.appr_done))
            reload()
        }
    }

    private fun body(task: ApprovalTaskItem, json: JSONObject): String {
        val sb = StringBuilder()
        if (task.bizType == "HR_APPLY") {
            kv(sb, R.string.appr_field_no, json.str("applyNo"))
            kv(sb, R.string.appr_field_type, json.str("typeName"))
            kv(sb, R.string.appr_field_applicant, json.str("applicantName"))
            kv(sb, R.string.appr_field_reason, json.str("reason"))
            kv(sb, R.string.collab_field_start, json.str("startTime").replace("T", " "))
            kv(sb, R.string.collab_field_end, json.str("endTime").replace("T", " "))
            kv(sb, R.string.collab_field_place, json.str("place"))
        } else {
            val form = json.optJSONObject("form") ?: JSONObject()
            kv(sb, R.string.appr_field_no, form.str("applyNo"))
            kv(sb, R.string.appr_field_applicant, form.str("applicantName"))
            kv(sb, R.string.appr_field_dept, form.str("deptName"))
            kv(sb, R.string.appr_field_reason, form.str("applyReason"))
            val items = json.optJSONArray("items")
            if (items != null) {
                for (i in 0 until items.length()) {
                    val it = items.optJSONObject(i) ?: continue
                    sb.append("· ").append(it.str("goodsName"))
                    val spec = it.str("spec")
                    if (spec.isNotBlank()) sb.append(' ').append(spec)
                    sb.append(" x").append(it.optInt("quantity")).append(it.str("unit")).append('\n')
                }
            }
        }
        kv(sb, R.string.appr_field_status, task.statusName)
        kv(sb, R.string.appr_field_time, task.createTime)
        return sb.toString()
    }

    private fun kv(sb: StringBuilder, labelRes: Int, value: String) {
        // 后端 null 字段经 JSONObject 会变成字符串 "null"，别显示出来
        if (value.isNotBlank() && value != "null") sb.append(getString(labelRes)).append(": ").append(value).append('\n')
    }
}
