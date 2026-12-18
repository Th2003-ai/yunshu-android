package com.example.yunshu.ui

import android.app.AlertDialog
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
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

/**
 * 通用申请（15 类共用后端接口），但**每类页面长相不同**：
 * 彩色页头取该类主色与图标，标题/说明取该类名字，输入项按该类业务裁剪，
 * 提交按钮与提示同步换色。业务办理六项与证明/内推都从这里进。
 */
class HrApplyActivity : AppCompatActivity() {

    /** 每类的主色、图标、名称、一句说明 */
    private data class Spec(
        val accent: Int, val icon: Int, val name: Int = 0, val desc: Int = 0
    )

    private val specs = mapOf(
        1 to Spec(R.color.accent_violet, R.drawable.ic_app_clock),
        2 to Spec(R.color.accent_cyan, R.drawable.ic_app_clock),
        3 to Spec(R.color.accent_teal, R.drawable.ic_app_clock),
        4 to Spec(R.color.accent_orange, R.drawable.ic_app_grid),
        5 to Spec(R.color.accent_pink, R.drawable.ic_app_list),
        6 to Spec(R.color.accent_violet, R.drawable.ic_app_edit),
        7 to Spec(R.color.accent_orange, R.drawable.ic_app_office),
        8 to Spec(R.color.accent_orange, R.drawable.ic_app_office, R.string.biz_expense, R.string.biz_expense_desc),
        9 to Spec(R.color.accent_pink, R.drawable.ic_app_mail, R.string.biz_borrow, R.string.biz_borrow_desc),
        10 to Spec(R.color.accent_green, R.drawable.ic_app_list, R.string.biz_invoice, R.string.biz_invoice_desc),
        11 to Spec(R.color.accent_blue, R.drawable.ic_app_task, R.string.biz_repair, R.string.biz_repair_desc),
        12 to Spec(R.color.accent_cyan, R.drawable.ic_app_grid, R.string.biz_account, R.string.biz_account_desc),
        13 to Spec(R.color.accent_teal, R.drawable.ic_app_office, R.string.biz_device, R.string.biz_device_desc),
        14 to Spec(R.color.accent_green, R.drawable.ic_app_edit, R.string.hr_cert_name, R.string.hr_cert_desc),
        15 to Spec(R.color.accent_violet, R.drawable.ic_app_person, R.string.hr_referral_name, R.string.hr_referral_desc)
    )

    /** 路径末段与申请类型对应（兼容 /biz/x 与 /hr-admin/x） */
    private val pathType = mapOf(
        "expense" to 8, "borrow" to 9, "invoice" to 10,
        "repair" to 11, "account" to 12, "device" to 13,
        "certificate" to 14, "referral" to 15
    )

    private lateinit var toolbar: MaterialToolbar
    private lateinit var header: LinearLayout
    private lateinit var tvName: android.widget.TextView
    private lateinit var tvDesc: android.widget.TextView
    private lateinit var ivIcon: android.widget.ImageView
    private lateinit var btnSubmit: MaterialButton
    private lateinit var chipsAttendance: ChipGroup
    private lateinit var chipsMisc: ChipGroup
    private lateinit var fieldBox: LinearLayout
    private lateinit var etTitle: TextInputEditText
    private lateinit var etReason: TextInputEditText

    private var applyType = 1
    private var preset = 0
    private var etStart: TextInputEditText? = null
    private var etEnd: TextInputEditText? = null
    private var etPlace: TextInputEditText? = null
    private var etGoods: TextInputEditText? = null
    private var etQty: TextInputEditText? = null
    private var etAmount: TextInputEditText? = null

    /** 后端没有对应列的小字段，提交时拼进事由 */
    private data class Extra(val label: Int, val et: TextInputEditText)
    private val extras = mutableListOf<Extra>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_hr_apply)

        toolbar = findViewById(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }
        header = findViewById(R.id.applyHeader)
        tvName = findViewById(R.id.tvHeadName)
        tvDesc = findViewById(R.id.tvHeadDesc)
        ivIcon = findViewById(R.id.ivHeadIcon)
        btnSubmit = findViewById(R.id.btnSubmit)
        chipsAttendance = findViewById(R.id.chipAttendance)
        chipsMisc = findViewById(R.id.chipMisc)
        fieldBox = findViewById(R.id.fieldBox)
        etTitle = findViewById(R.id.etTitle)
        etReason = findViewById(R.id.etReason)

        preset = pathType[intent.getStringExtra("path").orEmpty().substringAfterLast('/')]
            ?: intent.getIntExtra("type", 0)

        if (preset > 0) {
            findViewById<View>(R.id.cardType).visibility = View.GONE
            paint(preset)
        } else {
            paint(0)
        }

        btnSubmit.setOnClickListener { submit() }
        loadTypes()
    }

    /** 页头 / 按钮 / 提示随类型换色换字；type=0 表示通用申请页 */
    private fun paint(type: Int) {
        val spec = specs[type] ?: specs.getValue(1)
        val accent = ContextCompat.getColor(this, spec.accent)
        header.background = GradientDrawable().apply {
            setColor(accent)
            cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, dp(22).toFloat(), dp(22).toFloat(), dp(22).toFloat(), dp(22).toFloat())
        }
        @Suppress("DEPRECATION") window.statusBarColor = accent
        toolbar.setTitleTextColor(ContextCompat.getColor(this, R.color.white))
        toolbar.navigationIcon?.setTint(ContextCompat.getColor(this, R.color.white))
        // 白色圆底上放该类型主色图标
        ivIcon.setImageResource(spec.icon)
        ivIcon.imageTintList = android.content.res.ColorStateList.valueOf(accent)
        btnSubmit.backgroundTintList = android.content.res.ColorStateList.valueOf(accent)
        btnSubmit.setTextColor(ContextCompat.getColor(this, R.color.white))
        tvName.text = if (type == 0) getString(R.string.hr_apply_title) else getString(spec.name)
        tvDesc.text = if (type == 0) getString(R.string.apply_pick_type) else getString(spec.desc)
    }

    private fun loadTypes() {
        lifecycleScope.launch {
            try {
                val types = Repo.applyTypes(this@HrApplyActivity)
                buildChips(types)
            } catch (e: Exception) {
                Toast.makeText(this@HrApplyActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun buildChips(types: List<ApplyTypeOption>) {
        chipsAttendance.removeAllViews()
        chipsMisc.removeAllViews()
        var attendance = 0
        var misc = 0
        types.forEach { option ->
            val chip = Chip(this).apply {
                text = option.label
                isCheckable = true
                isChecked = option.value == (if (preset > 0) preset else 1)
                setOnClickListener {
                    applyType = option.value
                    uncheckAll(this)
                    if (preset == 0) {
                        // 通用页：标题跟着所选类型走
                        val spec = specs[option.value] ?: specs.getValue(1)
                        paint(option.value)
                        tvName.text = option.label
                        tvDesc.text = getString(spec.desc.let { if (it == 0) R.string.apply_pick_type else it })
                    }
                    buildFields(option.value)
                }
            }
            if (option.value <= 5) { chipsAttendance.addView(chip); attendance++ } else { chipsMisc.addView(chip); misc++ }
        }
        findViewById<View>(R.id.tvGroupAttendance).visibility = if (attendance > 0) View.VISIBLE else View.GONE
        findViewById<View>(R.id.chipAttendance).visibility = if (attendance > 0) View.VISIBLE else View.GONE
        findViewById<View>(R.id.tvGroupMisc).visibility = if (misc > 0) View.VISIBLE else View.GONE
        findViewById<View>(R.id.chipMisc).visibility = if (misc > 0) View.VISIBLE else View.GONE

        val wanted = if (preset > 0) preset else 1
        applyType = types.firstOrNull { it.value == wanted }?.value ?: types.firstOrNull()?.value ?: 1
        buildFields(applyType)
    }

    private fun uncheckAll(chip: Chip) {
        listOf(chipsAttendance, chipsMisc).forEach { group ->
            for (i in 0 until group.childCount) (group.getChildAt(i) as? Chip)?.takeIf { it !== chip }?.isChecked = false
        }
    }

    /** 每类只出自己需要的输入项 */
    private fun buildFields(type: Int) {
        fieldBox.removeAllViews()
        extras.clear()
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
            // 费用报销：金额、发生日期、费用类型、发票张数
            8 -> {
                etAmount = addNumberField(R.string.hr_field_amount_expense)
                etStart = addTimeField(R.string.hr_field_expense_date)
                extras += Extra(R.string.hr_field_expense_kind, addPickField(R.string.hr_field_expense_kind, arrayOf("交通", "差旅", "办公用品", "招待", "通信")))
                extras += Extra(R.string.hr_field_invoice_count, addNumberField(R.string.hr_field_invoice_count))
            }
            // 借款：金额 + 预计归还日期
            9 -> {
                etAmount = addNumberField(R.string.hr_field_amount_borrow)
                etEnd = addTimeField(R.string.hr_field_borrow_return)
            }
            // 发票登记：号码、金额、开票日期、抬头
            10 -> {
                etGoods = addTextField(R.string.hr_field_invoice_no)
                etAmount = addNumberField(R.string.hr_field_amount_expense)
                etStart = addTimeField(R.string.hr_field_invoice_date)
                extras += Extra(R.string.hr_field_invoice, addTextField(R.string.hr_field_invoice))
            }
            // IT 报修：设备编号、故障类型、紧急程度
            11 -> {
                etGoods = addTextField(R.string.hr_field_device_no)
                extras += Extra(R.string.hr_field_fault_type, addPickField(R.string.hr_field_fault_type, arrayOf("电脑硬件", "网络", "软件系统", "打印机/外设", "账号权限")))
                extras += Extra(R.string.hr_field_urgent, addPickField(R.string.hr_field_urgent, arrayOf("一般", "较急", "紧急")))
            }
            // 账号申请：系统、账号类型、权限
            12 -> {
                etGoods = addTextField(R.string.hr_field_system)
                extras += Extra(R.string.hr_field_account_kind, addPickField(R.string.hr_field_account_kind, arrayOf("新开账号", "权限变更", "密码重置", "停用")))
                extras += Extra(R.string.hr_field_permission, addTextField(R.string.hr_field_permission))
            }
            // 设备领用：设备、数量、领用与归还日期
            13 -> {
                etGoods = addTextField(R.string.hr_field_device)
                etQty = addNumberField(R.string.hr_field_qty)
            }
            // 证明开具：类型、份数、收件地址
            14 -> {
                etGoods = addPickField(R.string.hr_field_cert_type, arrayOf("在职证明", "收入证明", "离职证明", "实习证明"))
                etQty = addNumberField(R.string.hr_field_copies)
                etPlace = addTextField(R.string.hr_field_mail_to)
            }
            // 内推招聘：候选人、岗位、联系方式、关系
            15 -> {
                etGoods = addTextField(R.string.hr_field_candidate)
                etPlace = addTextField(R.string.hr_field_position)
                extras += Extra(R.string.hr_field_contact, addTextField(R.string.hr_field_contact))
                extras += Extra(R.string.hr_field_relation, addTextField(R.string.hr_field_relation))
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
        addTextField(hintRes).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
        }

    /** 点击弹出单选对话框的字段（用章类型、费用类型、紧急程度…） */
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
        // 后端没有对应列的小字段拼成"标签：值"补进事由
        val detail = extras.mapNotNull { ex ->
            text(ex.et)?.let { "${getString(ex.label)}：$it" }
        }.joinToString("；")
        val reason = listOfNotNull(etReason.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }, detail.takeIf { it.isNotEmpty() })
            .joinToString("\n")

        val body = JSONObject()
            .put("applyType", applyType)
            .put("title", title)
            .put("reason", reason)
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
