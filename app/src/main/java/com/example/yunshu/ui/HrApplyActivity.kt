package com.example.yunshu.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.yunshu.R
import com.example.yunshu.model.ApplyTypeOption
import com.example.yunshu.net.Repo
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * 通用申请（15 类共用）：请假/加班/调休/外出/出差/用章/采购/报销/借款/发票/报修/账号/设备/证明/内推。
 * 表单字段按类型动态生成，提交走 POST /api/hr/apply/submit，与 Web 端完全同一套接口。
 */
class HrApplyActivity : AppCompatActivity() {

    private lateinit var chipGroup: ChipGroup
    private lateinit var fieldBox: LinearLayout
    private lateinit var etTitle: TextInputEditText
    private lateinit var etReason: TextInputEditText

    private var applyType = 1
    private var etStart: TextInputEditText? = null
    private var etEnd: TextInputEditText? = null
    private var etPlace: TextInputEditText? = null
    private var etGoods: TextInputEditText? = null
    private var etQty: TextInputEditText? = null
    private var etAmount: TextInputEditText? = null

    /** 路径末段与申请类型对应（兼容 /biz/x 与 /hr-admin/x） */
    private val pathType = mapOf(
        "expense" to 8, "borrow" to 9, "invoice" to 10,
        "repair" to 11, "account" to 12, "device" to 13,
        "certificate" to 14, "referral" to 15
    )

    /** 从业务办理中心进来时，页面直接以该类型的名字和用途命名 */
    private val typeName = mapOf(
        8 to R.string.biz_expense, 9 to R.string.biz_borrow, 10 to R.string.biz_invoice,
        11 to R.string.biz_repair, 12 to R.string.biz_account, 13 to R.string.biz_device
    )
    private val typeDesc = mapOf(
        8 to R.string.biz_expense_desc, 9 to R.string.biz_borrow_desc, 10 to R.string.biz_invoice_desc,
        11 to R.string.biz_repair_desc, 12 to R.string.biz_account_desc, 13 to R.string.biz_device_desc
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hr_apply)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        chipGroup = findViewById(R.id.chipGroup)
        fieldBox = findViewById(R.id.fieldBox)
        etTitle = findViewById(R.id.etTitle)
        etReason = findViewById(R.id.etReason)

        val rawPath = intent.getStringExtra("path").orEmpty()
        val preset = pathType[rawPath.substringAfterLast('/')]
            ?: intent.getIntExtra("type", 0)

        // 已预置类型：隐藏 15 个类型胶囊，标题直接写这个业务的名字，六页不再长得一样
        if (preset > 0) {
            findViewById<android.view.View>(R.id.cardType).visibility = android.view.View.GONE
            typeName[preset]?.let {
                supportActionBar?.title = getString(it)
                toolbar.title = getString(it)
            }
            typeDesc[preset]?.let { toolbar.subtitle = getString(it) }
        }

        findViewById<MaterialButton>(R.id.btnSubmit).setOnClickListener { submit() }
        loadTypes(preset)
    }

    private fun loadTypes(preset: Int) {
        lifecycleScope.launch {
            try {
                val types = Repo.applyTypes(this@HrApplyActivity)
                buildChips(types, preset)
            } catch (e: Exception) {
                Toast.makeText(this@HrApplyActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun buildChips(types: List<ApplyTypeOption>, preset: Int) {
        chipGroup.removeAllViews()
        types.forEach { option ->
            val chip = Chip(this).apply {
                text = option.label
                isCheckable = true
                isChecked = option.value == (if (preset > 0) preset else 1)
                setOnClickListener {
                    applyType = option.value
                    supportActionBar?.title = option.label
                    buildFields(option.value)
                }
            }
            chipGroup.addView(chip)
        }
        applyType = types.firstOrNull { it.value == (if (preset > 0) preset else 1) }?.value ?: 1
        buildFields(applyType)
    }

    /** 按类型生成所需输入项 */
    private fun buildFields(type: Int) {
        fieldBox.removeAllViews()
        etStart = null; etEnd = null; etPlace = null; etGoods = null; etQty = null; etAmount = null

        when (type) {
            in 1..5 -> {
                etStart = addTimeField(R.string.hr_field_start)
                etEnd = addTimeField(R.string.hr_field_end)
                if (type == 5) etPlace = addTextField(R.string.hr_field_place_trip)
            }
            6 -> {
                etPlace = addPickField(R.string.hr_field_seal, arrayOf("公司公章", "合同章", "财务章", "人事章"))
                etQty = addNumberField(R.string.hr_field_copies)
            }
            7 -> {
                etGoods = addTextField(R.string.hr_field_goods_buy)
                etQty = addNumberField(R.string.hr_field_qty)
            }
            8 -> etAmount = addNumberField(R.string.hr_field_amount_expense)
            9 -> etAmount = addNumberField(R.string.hr_field_amount_borrow)
            10 -> etGoods = addTextField(R.string.hr_field_invoice)
            12 -> etGoods = addTextField(R.string.hr_field_system)
            13 -> {
                etGoods = addTextField(R.string.hr_field_device)
                etQty = addNumberField(R.string.hr_field_qty)
            }
            14 -> etGoods = addPickField(R.string.hr_field_cert_type, arrayOf("在职证明", "收入证明", "离职证明"))
            15 -> {
                etGoods = addTextField(R.string.hr_field_candidate)
                etPlace = addTextField(R.string.hr_field_position)
            }
        }
    }

    private fun addTextField(hintRes: Int): TextInputEditText {
        val box = fieldBox(TextInputLayout.BOX_BACKGROUND_OUTLINE)
        box.setHint(hintRes)
        val et = TextInputEditText(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setSingleLine()
        }
        box.addView(et)
        return et
    }

    private fun addNumberField(hintRes: Int): TextInputEditText =
        addTextField(hintRes).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL }

    /** 点击弹出单选对话框的字段（用章类型、证明类型） */
    private fun addPickField(hintRes: Int, options: Array<String>): TextInputEditText {
        val et = addTextField(hintRes)
        et.isFocusable = false
        et.isClickable = true
        et.setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle(hintRes)
                .setItems(options) { _, which -> et.setText(options[which]) }
                .show()
        }
        return et
    }

    /** 日期 + 时间选择，最终格式 yyyy-MM-dd HH:mm */
    private fun addTimeField(hintRes: Int): TextInputEditText {
        val box = fieldBox(TextInputLayout.BOX_BACKGROUND_OUTLINE)
        box.setHint(hintRes)
        val et = TextInputEditText(this).apply {
            layoutParams = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            isFocusable = false
            isClickable = true
            hint = ""
        }
        box.addView(et)
        et.setOnClickListener {
            val now = LocalDateTime.now()
            DatePickerDialog(this, { _, y, m, d ->
                TimePickerDialog(this, { _, h, min ->
                    et.setText(String.format("%04d-%02d-%02d %02d:%02d", y, m + 1, d, h, min))
                }, now.hour, now.minute, true).show()
            }, now.year, now.monthValue - 1, now.dayOfMonth).show()
        }
        return et
    }

    private fun fieldBox(boxMode: Int): TextInputLayout = TextInputLayout(
        this, null, com.google.android.material.R.attr.textInputOutlinedStyle
    ).apply {
        layoutParams = LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { topMargin = dp(10) }
        this.boxBackgroundMode = boxMode
    }.also { fieldBox.addView(it) }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun submit() {
        val title = etTitle.text?.toString()?.trim().orEmpty()
        if (title.isEmpty()) {
            Toast.makeText(this, R.string.hr_apply_field_title, Toast.LENGTH_SHORT).show()
            return
        }
        val body = JSONObject()
            .put("applyType", applyType)
            .put("title", title)
            .put("reason", etReason.text?.toString()?.trim().orEmpty())
        putTime(body, "startTime", etStart)
        putTime(body, "endTime", etEnd)
        text(etPlace)?.let { body.put("place", it) }
        text(etGoods)?.let { body.put("goodsName", it) }
        text(etQty)?.toIntOrNull()?.let { body.put("quantity", it) }
        text(etAmount)?.toDoubleOrNull()?.let { body.put("budgetAmount", it) }

        lifecycleScope.launch {
            try {
                Repo.submitHrApply(this@HrApplyActivity, body)
                Toast.makeText(this@HrApplyActivity, R.string.hr_apply_ok, Toast.LENGTH_SHORT).show()
                finish()
            } catch (e: Exception) {
                // 后端业务异常（缺字段、重复提交）直接展示
                Toast.makeText(this@HrApplyActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun putTime(body: JSONObject, key: String, et: TextInputEditText?) {
        val v = text(et) ?: return
        body.put(key, v.replace(" ", "T") + ":00")
    }

    private fun text(et: TextInputEditText?): String? =
        et?.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
}
