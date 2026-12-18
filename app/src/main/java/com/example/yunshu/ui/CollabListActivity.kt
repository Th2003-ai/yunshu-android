package com.example.yunshu.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.yunshu.R
import com.example.yunshu.model.ContactItem
import com.example.yunshu.net.Repo
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 协同办公通用列表页骨架：标题栏 + 筛选胶囊 + 列表 + 空态 + 新建按钮。
 * 日程 / 任务 / 邮箱 / 文档 / 日报 五个页面各自只实现「取数据 + 拼行 + 新建表单」。
 */
abstract class CollabListActivity : AppCompatActivity() {

    protected lateinit var adapter: LineAdapter
    private lateinit var tvEmpty: TextView
    private lateinit var tvPageCount: TextView
    private var loading = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_collab)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        setTitle(titleRes())
        toolbar.setNavigationOnClickListener { finish() }
        applyPageStyle(toolbar)

        tvPageCount = findViewById(R.id.tvPageCount)
        tvEmpty = findViewById(R.id.tvEmpty)
        adapter = LineAdapter()
        val rv = findViewById<RecyclerView>(R.id.rv)
        rv.layoutManager = LinearLayoutManager(this)
        rv.adapter = adapter

        val btnNew = findViewById<MaterialButton>(R.id.btnNew)
        val newText = newTextRes()
        if (newText == 0) {
            btnNew.visibility = View.GONE
        } else {
            btnNew.setText(newText)
            btnNew.setOnClickListener { onCreateItem() }
        }

        setupChips(findViewById(R.id.chipGroup))
        reload()
    }

    protected abstract fun titleRes(): Int

    /** 返回 0 表示没有「新建」按钮（只读列表页） */
    protected open fun newTextRes(): Int = 0

    protected abstract suspend fun fetch(): List<LineRow>

    protected open fun setupChips(group: ChipGroup) {}

    protected open fun onCreateItem() {}

    /** 页面身份：主色 + 图标 + 一句说明。各页靠这三样区分，不再是同一张白底列表 */
    private data class PageStyle(val colorRes: Int, val iconRes: Int, val descRes: Int)

    private fun pageStyle(): PageStyle = when (titleRes()) {
        R.string.appr_title ->
            PageStyle(R.color.accent_violet, R.drawable.ic_app_task, R.string.page_desc_approval)
        R.string.stock_goods_title ->
            PageStyle(R.color.accent_blue, R.drawable.ic_app_grid, R.string.page_desc_stock_goods)
        R.string.stock_outbound_title ->
            PageStyle(R.color.accent_orange, R.drawable.ic_app_list, R.string.page_desc_stock_outbound)
        R.string.stock_record_title ->
            PageStyle(R.color.accent_teal, R.drawable.ic_app_list, R.string.page_desc_stock_record)
        R.string.stock_supplier_title ->
            PageStyle(R.color.accent_green, R.drawable.ic_app_person, R.string.page_desc_stock_supplier)
        R.string.stock_purchase_title ->
            PageStyle(R.color.accent_cyan, R.drawable.ic_app_grid, R.string.page_desc_stock_purchase)
        R.string.stock_check_title ->
            PageStyle(R.color.accent_pink, R.drawable.ic_app_task, R.string.page_desc_stock_check)
        R.string.asset_title ->
            PageStyle(R.color.accent_blue, R.drawable.ic_app_grid, R.string.page_desc_asset)
        R.string.asset_record_title ->
            PageStyle(R.color.accent_teal, R.drawable.ic_app_list, R.string.page_desc_asset_record)
        R.string.board_title ->
            PageStyle(R.color.accent_violet, R.drawable.ic_app_calendar, R.string.page_desc_board)
        R.string.stat_title ->
            PageStyle(R.color.accent_orange, R.drawable.ic_app_clock, R.string.page_desc_stat)
        R.string.collab_schedule_title ->
            PageStyle(R.color.accent_blue, R.drawable.ic_app_calendar, R.string.page_desc_schedule)
        R.string.collab_task_title ->
            PageStyle(R.color.accent_teal, R.drawable.ic_app_task, R.string.page_desc_task)
        R.string.collab_mail_title ->
            PageStyle(R.color.accent_violet, R.drawable.ic_app_mail, R.string.page_desc_mail)
        R.string.collab_doc_title ->
            PageStyle(R.color.accent_green, R.drawable.ic_app_list, R.string.page_desc_doc)
        R.string.collab_report_title ->
            PageStyle(R.color.accent_orange, R.drawable.ic_app_edit, R.string.page_desc_report)
        else -> PageStyle(R.color.brand, R.drawable.ic_app_default, 0)
    }

    private fun applyPageStyle(toolbar: MaterialToolbar) {
        val style = pageStyle()
        val accent = ContextCompat.getColor(this, style.colorRes)
        findViewById<View>(R.id.pageHeader).setBackgroundColor(accent)
        toolbar.setNavigationIcon(R.drawable.ic_back)
        toolbar.navigationIcon?.setTint(ContextCompat.getColor(this, R.color.white))
        findViewById<ImageView>(R.id.ivPageTag).setImageResource(style.iconRes)
        val desc = findViewById<TextView>(R.id.tvPageDesc)
        if (style.descRes != 0) desc.setText(style.descRes) else desc.visibility = View.GONE
        window.statusBarColor = accent
    }

    /** labelRes 传 0 时先加空胶囊，调用方随后填 .text（文档分类是运行时才知道的） */
    protected fun addChip(
        group: ChipGroup,
        labelRes: Int,
        checked: Boolean = false,
        onSelect: () -> Unit
    ): Chip {
        val chip = Chip(this)
        if (labelRes != 0) chip.setText(labelRes)
        chip.isCheckable = true
        chip.isChecked = checked
        chip.setOnClickListener {
            chip.isChecked = true
            onSelect()
        }
        group.addView(chip)
        return chip
    }

    fun reload() {
        if (loading) return
        loading = true
        lifecycleScope.launch {
            try {
                val list = fetch()
                adapter.submit(list)
                tvPageCount.text = getString(R.string.page_count, list.size)
                tvEmpty.text = getString(R.string.common_empty)
                tvEmpty.visibility = if (list.isEmpty()) View.VISIBLE else View.GONE
            } catch (e: Exception) {
                adapter.submit(emptyList())
                tvPageCount.text = ""
                tvEmpty.text = e.message ?: getString(R.string.common_network_error)
                tvEmpty.visibility = View.VISIBLE
            } finally {
                loading = false
            }
        }
    }

    protected fun runTask(block: suspend () -> Unit) {
        lifecycleScope.launch {
            try {
                block()
            } catch (e: Exception) {
                toast(e.message ?: getString(R.string.common_network_error))
            }
        }
    }

    protected fun toast(message: CharSequence?) {
        if (!message.isNullOrBlank()) Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    protected fun showDetail(title: String, body: String) {
        AlertDialog.Builder(this)
            .setTitle(title)
            .setMessage(body.ifBlank { getString(R.string.common_empty) })
            .setPositiveButton(R.string.common_ok, null)
            .show()
    }

    /** 选人弹窗：邮件的收件人、任务的负责人共用 */
    protected fun pickContact(onPick: (ContactItem) -> Unit) {
        runTask {
            val list = Repo.contacts(this@CollabListActivity)
            if (list.isEmpty()) {
                toast(getString(R.string.common_empty))
                return@runTask
            }
            AlertDialog.Builder(this@CollabListActivity)
                .setTitle(R.string.collab_pick_contact)
                .setItems(list.map { it.label }.toTypedArray()) { _, which -> onPick(list[which]) }
                .show()
        }
    }
}

/** 协同办公的新建/编辑弹窗：按需追加输入框，确定后按顺序回传文本 */
class FormDialog(private val activity: AppCompatActivity, private val titleRes: Int) {

    private val box = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dip(20), dip(12), dip(20), 0)
    }
    private val getters = mutableListOf<() -> String>()

    fun text(hintRes: Int, value: String = "", numeric: Boolean = false): FormDialog {
        val edit = newEdit(activity.getString(hintRes), value)
        if (numeric) edit.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        getters.add { edit.text?.toString()?.trim().orEmpty() }
        return this
    }

    /** 提示文案不是字符串资源时用（盘点明细的「品名 + 账面数量」是运行时拼的） */
    fun textRaw(label: String, value: String = "", numeric: Boolean = false): FormDialog {
        val edit = newEdit(label, value)
        if (numeric) edit.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        getters.add { edit.text?.toString()?.trim().orEmpty() }
        return this
    }

    fun area(hintRes: Int, value: String = ""): FormDialog {
        val edit = newEdit(activity.getString(hintRes), value)
        edit.setSingleLine(false)
        edit.minLines = 3
        edit.gravity = android.view.Gravity.TOP
        getters.add { edit.text?.toString()?.trim().orEmpty() }
        return this
    }

    /** 只读框：点击后由调用方弹日期/时间/选人对话框，结果写回该框 */
    fun picker(hintRes: Int, value: String = "", onPick: (TextInputEditText) -> Unit): FormDialog {
        val edit = newEdit(activity.getString(hintRes), value)
        edit.isFocusable = false
        edit.setOnClickListener { onPick(edit) }
        getters.add { edit.text?.toString()?.trim().orEmpty() }
        return this
    }

    fun show(onOk: (List<String>) -> Unit) {
        AlertDialog.Builder(activity)
            .setTitle(titleRes)
            .setView(ScrollView(activity).apply { addView(box) })
            .setPositiveButton(R.string.common_ok) { _, _ -> onOk(getters.map { it() }) }
            .setNegativeButton(R.string.common_cancel, null)
            .show()
    }

    private fun newEdit(label: String, value: String): TextInputEditText {
        val layout = TextInputLayout(activity).apply { hint = label }
        val edit = TextInputEditText(layout.context).apply { setText(value) }
        layout.addView(edit)
        box.addView(
            layout,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dip(4) }
        )
        return edit
    }

    private fun dip(v: Int): Int = (v * activity.resources.displayMetrics.density).toInt()
}

/** 弹日期+时间选择，结果写成 yyyy-MM-dd HH:mm */
fun AppCompatActivity.pickDateTime(edit: EditText, base: LocalDateTime = LocalDateTime.now()) {
    DatePickerDialog(this, { _, y, m, d ->
        TimePickerDialog(this, { _, h, min ->
            edit.setText(LocalDateTime.of(y, m + 1, d, h, min).format(DATE_TIME))
        }, base.hour, base.minute, true).show()
    }, base.year, base.monthValue - 1, base.dayOfMonth).show()
}

/** 弹日期选择，结果写成 yyyy-MM-dd */
fun AppCompatActivity.pickDate(edit: EditText, base: LocalDate = LocalDate.now()) {
    DatePickerDialog(this, { _, y, m, d ->
        edit.setText(LocalDate.of(y, m + 1, d).toString())
    }, base.year, base.monthValue - 1, base.dayOfMonth).show()
}

/** 单选弹窗，结果文字写回输入框 */
fun showChoice(context: Context, titleRes: Int, labels: Array<String>, edit: EditText) {
    AlertDialog.Builder(context)
        .setTitle(titleRes)
        .setItems(labels) { _, which -> edit.setText(labels[which]) }
        .show()
}

val DATE_TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
