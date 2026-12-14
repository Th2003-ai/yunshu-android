package com.example.yunshu.ui

import com.example.yunshu.R
import com.example.yunshu.net.Repo
import com.google.android.material.chip.ChipGroup
import org.json.JSONObject

/** 任务协作：我负责 / 我派发两个视角，可推进状态（待处理 → 进行中 → 已完成） */
class TaskActivity : CollabListActivity() {

    private var scope = "assigned"
    private var assigneeId = 0L
    private var assigneeName = ""

    override fun titleRes() = R.string.collab_task_title

    override fun newTextRes() = R.string.collab_task_new

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_mine, true) {
            scope = "assigned"
            reload()
        }
        addChip(group, R.string.collab_created) {
            scope = "created"
            reload()
        }
    }

    override suspend fun fetch(): List<LineRow> = Repo.collabTasks(this, scope, null).map { item ->
        val next = when (item.status) {
            1 -> 2 to getString(R.string.collab_start)
            2 -> 3 to getString(R.string.collab_finish)
            else -> null
        }
        LineRow(
            title = item.title,
            sub = buildList {
                if (item.assigneeName.isNotBlank()) add(item.assigneeName)
                if (item.dueDate.isNotBlank()) {
                    add(getString(R.string.collab_field_due) + " " + item.dueDate)
                }
                add(priorityName(item.priority))
            }.joinToString(" · "),
            trailing = statusName(item.status),
            action = next?.second,
            onAction = {
                next?.let { (target, _) ->
                    runTask {
                        Repo.setTaskStatus(this, item.id, target)
                        toast(getString(R.string.collab_saved))
                        reload()
                    }
                }
            },
            onClick = { showDetail(item.title, item.content) }
        )
    }

    override fun onCreateItem() {
        assigneeId = 0L
        assigneeName = ""
        val priorities = arrayOf(
            getString(R.string.collab_priority_1),
            getString(R.string.collab_priority_2),
            getString(R.string.collab_priority_3)
        )
        FormDialog(this, R.string.collab_task_new)
            .text(R.string.collab_field_title)
            .area(R.string.collab_field_content)
            .picker(R.string.collab_field_assignee) { edit ->
                pickContact { contact ->
                    assigneeId = contact.id
                    assigneeName = contact.nickname
                    edit.setText(contact.label)
                }
            }
            .picker(R.string.collab_field_due) { pickDate(it) }
            .picker(R.string.collab_field_priority, priorities[1]) { edit ->
                showChoice(this, R.string.collab_field_priority, priorities, edit)
            }
            .show { v ->
                val title = v[0]
                val due = v[3]
                if (title.isBlank()) {
                    toast(getString(R.string.collab_need_title))
                    return@show
                }
                if (assigneeId == 0L) {
                    toast(getString(R.string.collab_need_assignee))
                    return@show
                }
                val body = JSONObject()
                    .put("title", title)
                    .put("content", v[1])
                    .put("assigneeId", assigneeId)
                    .put("assigneeName", assigneeName)
                    .put("priority", priorities.indexOf(v[4]) + 1)
                if (due.isNotBlank()) body.put("dueDate", due)
                runTask {
                    Repo.createTask(this, body)
                    toast(getString(R.string.collab_saved))
                    reload()
                }
            }
    }

    private fun statusName(status: Int): String = getString(
        when (status) {
            2 -> R.string.collab_status_doing
            3 -> R.string.collab_status_done
            4 -> R.string.collab_status_canceled
            else -> R.string.collab_status_todo
        }
    )

    private fun priorityName(priority: Int): String = getString(
        when (priority) {
            1 -> R.string.collab_priority_1
            3 -> R.string.collab_priority_3
            else -> R.string.collab_priority_2
        }
    )
}
