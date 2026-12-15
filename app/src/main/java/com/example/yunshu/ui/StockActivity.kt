package com.example.yunshu.ui

import androidx.appcompat.app.AlertDialog
import com.example.yunshu.R
import com.example.yunshu.model.str
import com.example.yunshu.model.PurchaseItem
import com.example.yunshu.model.str
import com.example.yunshu.model.StockGoodsItem
import com.example.yunshu.model.str
import com.example.yunshu.model.SupplierItem
import com.example.yunshu.net.Repo
import com.google.android.material.chip.ChipGroup
import org.json.JSONArray
import org.json.JSONObject

/** 库房端：办公用品台账（增改删 + 入库 + 低库存预警） */
class StockGoodsActivity : CollabListActivity() {

    private var warnOnly = false

    override fun titleRes() = R.string.stock_goods_title

    override fun newTextRes() = R.string.stock_goods_new

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_filter_all, checked = true) { warnOnly = false; reload() }
        addChip(group, R.string.stock_low) { warnOnly = true; reload() }
    }

    override suspend fun fetch(): List<LineRow> = Repo.stockGoods(this, warnOnly).map { g ->
        LineRow(
            title = g.goodsName,
            sub = listOf(
                g.spec,
                g.category,
                getString(R.string.stock_field_stock) + " " + g.stock + g.unit,
                getString(R.string.stock_field_warn) + " " + g.warnThreshold
            ).filter { it.isNotBlank() }.joinToString(" · "),
            trailing = if (g.stock <= g.warnThreshold) getString(R.string.stock_low) else "",
            action = getString(R.string.stock_inbound),
            onAction = { inbound(g) },
            onClick = { manage(g) }
        )
    }

    override fun onCreateItem() = edit(null)

    private fun manage(g: StockGoodsItem) {
        val labels = arrayOf(getString(R.string.stock_edit), getString(R.string.collab_delete))
        AlertDialog.Builder(this)
            .setTitle(g.goodsName)
            .setItems(labels) { _, which -> if (which == 0) edit(g) else confirmDelete(g) }
            .show()
    }

    private fun edit(g: StockGoodsItem?) {
        FormDialog(this, if (g == null) R.string.stock_goods_new else R.string.stock_edit)
            .text(R.string.stock_field_name, g?.goodsName ?: "")
            .text(R.string.collab_field_category, g?.category ?: "")
            .text(R.string.stock_field_spec, g?.spec ?: "")
            .text(R.string.stock_field_unit, g?.unit ?: "")
            .text(R.string.stock_field_stock, (g?.stock ?: 0).toString(), numeric = true)
            .text(R.string.stock_field_warn, (g?.warnThreshold ?: 5).toString(), numeric = true)
            .show { v ->
                if (v[0].isBlank()) {
                    toast(getString(R.string.stock_need_name))
                    return@show
                }
                val body = JSONObject()
                    .put("goodsName", v[0])
                    .put("category", v[1])
                    .put("spec", v[2])
                    .put("unit", v[3])
                    .put("stock", v[4].toIntOrNull() ?: 0)
                    .put("warnThreshold", v[5].toIntOrNull() ?: 5)
                    .put("status", g?.status ?: 1)
                runTask {
                    Repo.saveGoods(this@StockGoodsActivity, g?.id, body)
                    toast(getString(R.string.collab_saved))
                    reload()
                }
            }
    }

    private fun inbound(g: StockGoodsItem) {
        FormDialog(this, R.string.stock_inbound)
            .text(R.string.stock_inbound_qty, "", numeric = true)
            .text(R.string.stock_field_remark, "")
            .show { v ->
                val qty = v[0].toIntOrNull()
                if (qty == null || qty <= 0) {
                    toast(getString(R.string.stock_need_qty))
                    return@show
                }
                runTask {
                    Repo.goodsInbound(this@StockGoodsActivity, g.id, qty, v[1])
                    toast(getString(R.string.stock_inbound))
                    reload()
                }
            }
    }

    private fun confirmDelete(g: StockGoodsItem) {
        AlertDialog.Builder(this)
            .setMessage(g.goodsName)
            .setPositiveButton(R.string.collab_delete) { _, _ ->
                runTask {
                    Repo.deleteGoods(this@StockGoodsActivity, g.id)
                    toast(getString(R.string.collab_deleted))
                    reload()
                }
            }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }
}

/** 库房端：待出库申领单（预检库存 → 出库） */
class OutboundActivity : CollabListActivity() {

    override fun titleRes() = R.string.stock_outbound_title

    override suspend fun fetch(): List<LineRow> = Repo.outboundList(this).map { a ->
        LineRow(
            title = a.applyNo,
            sub = listOf(
                a.applicantName,
                a.deptName,
                a.goodsSummary,
                getString(R.string.apply_quantity) + " " + a.totalQuantity
            ).filter { it.isNotBlank() }.joinToString(" · "),
            trailing = a.statusName,
            action = getString(R.string.stock_outbound),
            onAction = { out(a.id) },
            onClick = { check(a.id, a.applyNo) }
        )
    }

    private fun check(id: Long, applyNo: String) = runTask {
        val json = Repo.outboundCheck(this, id)
        val items = json.optJSONArray("items")
        val sb = StringBuilder()
        if (items != null) {
            for (i in 0 until items.length()) {
                val row = items.optJSONObject(i) ?: continue
                sb.append("· ").append(row.str("goodsName"))
                    .append(" x").append(row.optInt("quantity"))
                    .append(" / ").append(getString(R.string.stock_field_stock))
                    .append(' ').append(row.optInt("stock")).append('\n')
            }
        }
        showDetail(applyNo, sb.toString())
    }

    private fun out(id: Long) = runTask {
        val result = Repo.outbound(this, id)
        val message = result.str("message")
        toast(
            message.ifBlank {
                if (result.optBoolean("success")) getString(R.string.stock_outbound) else getString(R.string.stock_low)
            }
        )
        reload()
    }
}

/** 库房端：库存流水 */
class StockRecordActivity : CollabListActivity() {

    private var recordType: Int? = null

    override fun titleRes() = R.string.stock_record_title

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_filter_all, checked = true) { recordType = null; reload() }
        addChip(group, R.string.stock_record_in) { recordType = 1; reload() }
        addChip(group, R.string.stock_record_out) { recordType = 2; reload() }
        addChip(group, R.string.stock_record_adjust) { recordType = 3; reload() }
    }

    override suspend fun fetch(): List<LineRow> = Repo.stockRecords(this, recordType).map { r ->
        LineRow(
            title = r.goodsName + " " + if (r.changeQuantity >= 0) "+" else "" + r.changeQuantity,
            sub = listOf(r.spec, r.applyNo, r.operatorName, r.remark, r.createTime)
                .filter { it.isNotBlank() }.joinToString(" · "),
            trailing = getString(R.string.stock_field_stock) + " " + r.stockAfter
        )
    }
}

/** 库房端：供应商 */
class SupplierActivity : CollabListActivity() {

    override fun titleRes() = R.string.stock_supplier_title

    override fun newTextRes() = R.string.stock_supplier_new

    override suspend fun fetch(): List<LineRow> = Repo.suppliers(this).map { s ->
        LineRow(
            title = s.supplierName,
            sub = listOf(s.supplierNo, s.contactName, s.phone, s.address)
                .filter { it.isNotBlank() }.joinToString(" · "),
            onClick = { edit(s) }
        )
    }

    override fun onCreateItem() = edit(null)

    private fun edit(s: SupplierItem?) {
        FormDialog(this, if (s == null) R.string.stock_supplier_new else R.string.stock_edit)
            .text(R.string.stock_field_supplier_no, s?.supplierNo ?: "")
            .text(R.string.stock_field_supplier, s?.supplierName ?: "")
            .text(R.string.collab_field_category, s?.category ?: "")
            .text(R.string.stock_field_contact, s?.contactName ?: "")
            .text(R.string.stock_field_phone, s?.phone ?: "")
            .text(R.string.stock_field_address, s?.address ?: "")
            .show { v ->
                if (v[1].isBlank()) {
                    toast(getString(R.string.stock_need_supplier))
                    return@show
                }
                val no = v[0].ifBlank {
                    "GYS-" + java.time.LocalDateTime.now().format(
                        java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                    )
                }
                val body = JSONObject()
                    .put("supplierNo", no)
                    .put("supplierName", v[1])
                    .put("category", v[2])
                    .put("contactName", v[3])
                    .put("phone", v[4])
                    .put("address", v[5])
                    .put("status", s?.status ?: 1)
                runTask {
                    Repo.saveSupplier(this@SupplierActivity, s?.id, body)
                    toast(getString(R.string.collab_saved))
                    reload()
                }
            }
    }
}

/** 库房端：采购建议（低库存自动生成 → 采购入库 / 忽略） */
class PurchaseActivity : CollabListActivity() {

    private var status = 0

    override fun titleRes() = R.string.stock_purchase_title

    override fun newTextRes() = R.string.stock_purchase_scan

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.stock_purchase_pending, checked = true) { status = 0; reload() }
        addChip(group, R.string.stock_purchase_done) { status = 1; reload() }
        addChip(group, R.string.stock_purchase_ignored) { status = 2; reload() }
    }

    override suspend fun fetch(): List<LineRow> = Repo.purchases(this, status).map { p ->
        val act: (() -> Unit)? = if (p.status == 0) ({ inbound(p) }) else null
        LineRow(
            title = p.goodsName,
            sub = listOf(
                p.spec,
                p.category,
                getString(R.string.stock_field_stock) + " " + p.currentStock + "/" + p.warnThreshold,
                getString(R.string.stock_purchase_suggest) + " " + p.suggestQuantity + p.unit
            ).filter { it.isNotBlank() }.joinToString(" · "),
            trailing = p.createTime,
            action = if (p.status == 0) getString(R.string.stock_purchase_do) else null,
            onAction = act,
            onClick = { if (p.status == 0) confirmIgnore(p) }
        )
    }

    override fun onCreateItem() = runTask {
        val added = Repo.purchaseScan(this)
        toast(getString(R.string.stock_purchase_scanned, added))
        reload()
    }

    private fun inbound(p: PurchaseItem) {
        FormDialog(this, R.string.stock_purchase_do)
            .text(R.string.stock_inbound_qty, p.suggestQuantity.toString(), numeric = true)
            .text(R.string.stock_field_remark, "")
            .show { v ->
                val qty = v[0].toIntOrNull()
                if (qty == null || qty <= 0) {
                    toast(getString(R.string.stock_need_qty))
                    return@show
                }
                runTask {
                    Repo.purchaseInbound(this@PurchaseActivity, p.id, qty, v[1])
                    toast(getString(R.string.stock_inbound))
                    reload()
                }
            }
    }

    private fun confirmIgnore(p: PurchaseItem) {
        AlertDialog.Builder(this)
            .setMessage(p.goodsName)
            .setPositiveButton(R.string.stock_purchase_ignore) { _, _ ->
                runTask {
                    Repo.purchaseIgnore(this@PurchaseActivity, p.id)
                    toast(getString(R.string.collab_saved))
                    reload()
                }
            }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }
}

/** 库房端：库存盘点（新建 → 录实盘 → 完成，差异自动调账） */
class StockCheckActivity : CollabListActivity() {

    private var status: Int? = null

    override fun titleRes() = R.string.stock_check_title

    override fun newTextRes() = R.string.stock_check_new

    override fun setupChips(group: ChipGroup) {
        addChip(group, R.string.collab_filter_all, checked = true) { status = null; reload() }
        addChip(group, R.string.collab_status_doing) { status = 0; reload() }
        addChip(group, R.string.collab_status_done) { status = 1; reload() }
    }

    override suspend fun fetch(): List<LineRow> = Repo.stockChecks(this, status).map { c ->
        val act: (() -> Unit)? = if (c.status == 0) ({ fill(c.id) }) else null
        LineRow(
            title = c.checkNo,
            sub = listOf(
                c.category,
                getString(R.string.stock_check_items) + " " + c.itemCount,
                getString(R.string.stock_field_diff) + " " + c.diffCount,
                c.createTime
            ).filter { it.isNotBlank() }.joinToString(" · "),
            trailing = if (c.status == 1) getString(R.string.collab_status_done) else getString(R.string.collab_status_doing),
            action = if (c.status == 0) getString(R.string.stock_check_fill) else null,
            onAction = act
        )
    }

    override fun onCreateItem() {
        FormDialog(this, R.string.stock_check_new)
            .text(R.string.collab_field_category, "")
            .text(R.string.stock_field_remark, "")
            .show { v ->
                runTask {
                    val id = Repo.createStockCheck(this, v[0], v[1])
                    reload()
                    fill(id)
                }
            }
    }

    private fun fill(id: Long) = runTask {
        val json = Repo.stockCheckDetail(this, id)
        val items = json.optJSONArray("items") ?: JSONArray()
        if (items.length() == 0) {
            toast(getString(R.string.common_empty))
            return@runTask
        }
        val dialog = FormDialog(this, R.string.stock_check_fill)
        for (i in 0 until items.length()) {
            val item = items.optJSONObject(i) ?: continue
            val label = item.str("goodsName") + " (" + getString(R.string.stock_check_book) + " " +
                item.optInt("bookStock") + item.str("unit") + ")"
            val actual = item.optInt("actualStock")
            dialog.textRaw(label, if (actual > 0) actual.toString() else "", numeric = true)
        }
        dialog.show { v ->
            val payload = JSONArray()
            for (i in 0 until items.length()) {
                val item = items.optJSONObject(i) ?: continue
                val actual = v.getOrNull(i)?.toIntOrNull() ?: continue
                payload.put(JSONObject().put("id", item.optLong("id")).put("actualStock", actual))
            }
            if (payload.length() == 0) {
                toast(getString(R.string.stock_need_qty))
                return@show
            }
            runTask {
                Repo.saveCheckItems(this, id, payload)
                finish(id)
            }
        }
    }

    private fun finish(id: Long) = runTask {
        val result = Repo.finishCheck(this, id)
        toast(getString(R.string.stock_check_done, result.optInt("diffCount"), result.optInt("lossTotal")))
        reload()
    }
}
