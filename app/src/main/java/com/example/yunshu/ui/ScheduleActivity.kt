package com.example.yunshu.ui

import com.example.yunshu.R
import com.example.yunshu.net.Repo
import com.google.android.material.chip.ChipGroup

/** 日程安排：列表 + 完成/恢复 + 新建（标题/内容/起止时间/地点/重要程度） */
class ScheduleActivity : CollabListActivity() {

    private var status: Int? = null

    override fun titleRes() = R.string.collab_schedule_title

    override fun newTextRes() = R.string.collab_schedule_new

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_filter_all, true) {
            status = null
            reload()
        }
        addChip(group, R.string.collab_todo) {
            status = 0
            reload()
        }
        addChip(group, R.string.collab_done) {
            status = 1
            reload()
        }
    }

    override suspend fun fetch(): List<LineRow> = Repo.schedules(this, status).map { item ->
        val done = item.status == 1
        LineRow(
            title = item.title,
            sub = listOf(item.startTime, item.place).filter { it.isNotBlank() }.joinToString(" · "),
            trailing = levelName(item.level) + " · " +
                getString(if (done) R.string.collab_done else R.string.collab_todo),
            action = getString(if (done) R.string.collab_restore else R.string.collab_finish),
            onAction = {
                runTask {
                    Repo.setScheduleStatus(this, item.id, if (done) 0 else 1)
                    toast(getString(if (done) R.string.collab_restored else R.string.collab_finished))
                    reload()
                }
            },
            onClick = { showDetail(item.title, item.content) }
        )
    }

    override fun onCreateItem() {
        val levels = arrayOf(
            getString(R.string.collab_level_1),
            getString(R.string.collab_level_2),
            getString(R.string.collab_level_3)
        )
        FormDialog(this, R.string.collab_schedule_new)
            .text(R.string.collab_field_title)
            .area(R.string.collab_field_content)
            .picker(R.string.collab_field_start) { pickDateTime(it) }
            .picker(R.string.collab_field_end) { pickDateTime(it) }
            .text(R.string.collab_field_place)
            .picker(R.string.collab_field_level, levels[0]) { edit ->
                showChoice(this, R.string.collab_field_level, levels, edit)
            }
            .show { v ->
                val title = v[0]
                val start = v[2]
                val end = v[3]
                if (title.isBlank()) {
                    toast(getString(R.string.collab_need_title))
                    return@show
                }
                if (start.isBlank() || end.isBlank()) {
                    toast(getString(R.string.collab_need_time))
                    return@show
                }
                val body = org.json.JSONObject()
                    .put("title", title)
                    .put("content", v[1])
                    .put("startTime", iso(start))
                    .put("endTime", iso(end))
                    .put("place", v[4])
                    .put("level", levels.indexOf(v[5]) + 1)
                runTask {
                    Repo.createSchedule(this, body)
                    toast(getString(R.string.collab_saved))
                    reload()
                }
            }
    }

    private fun levelName(level: Int): String = getString(
        when (level) {
            2 -> R.string.collab_level_2
            3 -> R.string.collab_level_3
            else -> R.string.collab_level_1
        }
    )

    /** "yyyy-MM-dd HH:mm" → "yyyy-MM-ddTHH:mm:00"，后端 LocalDateTime 按 ISO 解析 */
    private fun iso(text: String): String = text.replace(' ', 'T') + ":00"
}
