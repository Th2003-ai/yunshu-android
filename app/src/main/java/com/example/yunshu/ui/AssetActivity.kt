package com.example.yunshu.ui

import com.example.yunshu.R
import com.example.yunshu.model.str
import com.example.yunshu.model.AssetItem
import com.example.yunshu.net.Repo
import com.google.android.material.chip.ChipGroup
import org.json.JSONObject

/** 库房端：固定资产台账（领用 / 归还） */
class AssetActivity : CollabListActivity() {

    private var status: Int? = null

    override fun titleRes() = R.string.asset_title

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_filter_all, checked = true) { status = null; reload() }
        addChip(group, R.string.asset_status_1) { status = 1; reload() }
        addChip(group, R.string.asset_status_2) { status = 2; reload() }
        addChip(group, R.string.asset_status_3) { status = 3; reload() }
        addChip(group, R.string.asset_status_4) { status = 4; reload() }
    }

    override suspend fun fetch(): List<LineRow> = Repo.assets(this, status).map { a ->
        val act: (() -> Unit)? = when (a.status) {
            1 -> ({ release(a) })
            2 -> ({ assign(a) })
            else -> null
        }
        LineRow(
            title = a.assetName,
            sub = listOf(
                a.assetNo,
                a.category,
                a.deptName,
                a.keeperName,
                a.location
            ).filter { it.isNotBlank() }.joinToString(" · "),
            trailing = getString(statusRes(a.status)),
            action = act?.let { getString(if (a.status == 1) R.string.asset_release else R.string.asset_assign) },
            onAction = act
        )
    }

    private fun statusRes(status: Int) = when (status) {
        1 -> R.string.asset_status_1
        2 -> R.string.asset_status_2
        3 -> R.string.asset_status_3
        else -> R.string.asset_status_4
    }

    private fun assign(a: AssetItem) {
        FormDialog(this, R.string.asset_assign)
            .text(R.string.asset_field_keeper, a.keeperName)
            .text(R.string.asset_field_dept, a.deptName)
            .text(R.string.stock_field_remark, "")
            .show { v ->
                if (v[0].isBlank()) {
                    toast(getString(R.string.asset_need_keeper))
                    return@show
                }
                runTask {
                    Repo.assetAssign(this@AssetActivity, a.id, v[0], v[1], v[2])
                    toast(getString(R.string.collab_saved))
                    reload()
                }
            }
    }

    private fun release(a: AssetItem) = runTask {
        Repo.assetRelease(this, a.id)
        toast(getString(R.string.collab_saved))
        reload()
    }
}

/** 库房端：资产领用记录（只读） */
class AssetRecordActivity : CollabListActivity() {

    private var recordType: Int? = null

    override fun titleRes() = R.string.asset_record_title

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_filter_all, checked = true) { recordType = null; reload() }
        addChip(group, R.string.asset_assign) { recordType = 1; reload() }
        addChip(group, R.string.asset_release) { recordType = 2; reload() }
    }

    override suspend fun fetch(): List<LineRow> = Repo.assetRecords(this, recordType).map { r ->
        LineRow(
            title = r.assetName.ifBlank { r.assetNo },
            sub = listOf(r.assetNo, r.keeperName, r.deptName, r.operatorName, r.remark, r.createTime)
                .filter { it.isNotBlank() }.joinToString(" · "),
            trailing = getString(if (r.recordType == 2) R.string.asset_release else R.string.asset_assign)
        )
    }
}

/** 管理员：数据看板（综合 + 库存） */
class BoardActivity : CollabListActivity() {

    private var stockTab = false

    override fun onCreate(savedInstanceState: android.os.Bundle?) {
        stockTab = intent.getStringExtra("path")?.contains("stock") == true
        super.onCreate(savedInstanceState)
    }

    override fun titleRes() = R.string.board_title

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.board_overview, checked = !stockTab) { stockTab = false; reload() }
        addChip(group, R.string.board_stock, checked = stockTab) { stockTab = true; reload() }
    }

    override suspend fun fetch(): List<LineRow> {
        val data = Repo.boardOverview(this)
        val out = mutableListOf<LineRow>()
        if (stockTab) {
            val stock = data.optJSONObject("stock") ?: JSONObject()
            out.add(stat(R.string.board_goods, stock.optInt("goodsCount")))
            out.add(stat(R.string.board_stock_total, stock.optInt("totalStock")))
            out.add(stat(R.string.board_low_stock, stock.optInt("lowStock")))
            val warning = data.optJSONArray("warningGoods")
            if (warning != null) {
                for (i in 0 until warning.length()) {
                    val row = warning.optJSONObject(i) ?: continue
                    out.add(
                        LineRow(
                            title = row.str("goodsName"),
                            sub = getString(R.string.stock_field_stock) + " " + row.optInt("stock") +
                                " / " + row.optInt("warnThreshold"),
                            trailing = getString(R.string.stock_low)
                        )
                    )
                }
            }
            return out
        }
        val stats = data.optJSONObject("stats") ?: JSONObject()
        out.add(stat(R.string.board_month_apply, stats.optInt("monthApply")))
        out.add(stat(R.string.board_pending_appr, stats.optInt("pendingApprove")))
        out.add(stat(R.string.board_pending_out, stats.optInt("pendingOutbound")))
        out.add(stat(R.string.board_done, stats.optInt("monthDone")))
        out.add(stat(R.string.board_asset_total, stats.optInt("assetTotal")))
        out.add(stat(R.string.board_asset_in_use, stats.optInt("assetInUse")))
        out.add(stat(R.string.board_asset_idle, stats.optInt("assetIdle")))
        out.add(stat(R.string.board_low_stock, stats.optInt("lowStock")))
        val approval = data.optJSONObject("approval") ?: JSONObject()
        out.add(stat(R.string.board_approved, approval.optInt("approvedCount")))
        out.add(
            LineRow(
                getString(R.string.board_avg_hours),
                "",
                approval.optDouble("avgHours", 0.0).toString()
            )
        )
        return out
    }

    private fun stat(labelRes: Int, value: Int) = LineRow(getString(labelRes), "", value.toString())
}

/** 管理员：月度考勤统计 */
class AttendanceStatActivity : CollabListActivity() {

    private var month = java.time.LocalDate.now().toString().substring(0, 7)

    override fun titleRes() = R.string.stat_title

    override fun setupChips(group: ChipGroup) {
        addChip(group, 0, checked = true) {}.text = month
    }

    override suspend fun fetch(): List<LineRow> = Repo.attendanceStats(this, month).map { s ->
        LineRow(
            title = s.userName,
            sub = listOf(
                getString(R.string.stat_days) + " " + s.totalDays,
                getString(R.string.stat_attend) + " " + s.attendDays,
                getString(R.string.stat_late) + " " + s.lateCount,
                getString(R.string.stat_early) + " " + s.earlyCount,
                getString(R.string.stat_miss) + " " + s.missCount
            ).joinToString(" · ")
        )
    }
}
