package com.example.yunshu.model

import org.json.JSONObject

/** 工作台应用（来源于后端菜单树，C 类菜单即一个应用） */
data class MenuNode(
    val id: Long,
    val name: String,
    val path: String,
    val icon: String,
    val children: List<MenuNode>
)

data class UserInfo(
    val id: Long,
    val username: String,
    val nickname: String,
    val deptName: String,
    val roleNames: List<String>
) {
    companion object {
        fun from(json: JSONObject): UserInfo {
            val roles = mutableListOf<String>()
            val arr = json.optJSONArray("roles")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    arr.optJSONObject(i)?.str("roleName")?.let { if (it.isNotEmpty()) roles.add(it) }
                }
            }
            return UserInfo(
                id = json.optLong("id"),
                username = json.str("username"),
                nickname = json.str("nickname").ifEmpty { json.str("username") },
                deptName = json.str("deptName"),
                roleNames = roles
            )
        }
    }
}

data class NoticeItem(
    val id: Long,
    val title: String,
    val content: String,
    val categoryName: String,
    val publisherName: String,
    val topFlag: Int,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = NoticeItem(
            id = json.optLong("id"),
            title = json.str("title"),
            content = json.str("content"),
            categoryName = json.str("categoryName"),
            publisherName = json.str("publisherName"),
            topFlag = json.optInt("topFlag"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}

data class ApplyItem(
    val id: Long,
    val applyNo: String,
    val goodsSummary: String,
    val applyReason: String,
    val totalQuantity: Int,
    val status: Int,
    val statusName: String,
    val approverName: String,
    val rejectReason: String,
    val createTime: String,
    val applicantName: String = "",
    val deptName: String = ""
) {
    companion object {
        fun from(json: JSONObject) = ApplyItem(
            id = json.optLong("id"),
            applyNo = json.str("applyNo"),
            goodsSummary = json.str("goodsSummary"),
            applyReason = json.str("applyReason"),
            totalQuantity = json.optInt("totalQuantity"),
            status = json.optInt("status"),
            statusName = json.str("statusName"),
            approverName = json.str("approverName"),
            rejectReason = json.str("rejectReason", ""),
            createTime = json.str("createTime").replace("T", " "),
            applicantName = json.str("applicantName"),
            deptName = json.str("deptName")
        )
    }
}

data class GoodsItem(
    val id: Long,
    val name: String,
    val spec: String,
    val unit: String,
    val stock: Int,
    var quantity: Int = 0
) {
    companion object {
        fun from(json: JSONObject) = GoodsItem(
            id = json.optLong("id"),
            name = json.str("goodsName"),
            spec = json.str("spec"),
            unit = json.str("unit"),
            stock = json.optInt("stock")
        )
    }
}

data class MessageItem(
    val id: Long,
    val title: String,
    val content: String,
    val readFlag: Int,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = MessageItem(
            id = json.optLong("id"),
            title = json.str("title"),
            content = json.str("content"),
            readFlag = json.optInt("readFlag"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}

/** 通用申请的 15 种类型（/api/hr/apply/types） */
data class ApplyTypeOption(val value: Int, val label: String) {
    companion object {
        fun from(json: JSONObject) =
            ApplyTypeOption(json.optInt("value"), json.str("label"))
    }
}

/** 通用申请单（请假/加班/出差/报销/报修…共用一张表） */
data class HrApplyItem(
    val id: Long,
    val applyNo: String,
    val applyType: Int,
    val typeName: String,
    val title: String,
    val reason: String,
    val statusName: String,
    val approverName: String,
    val approveRemark: String,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = HrApplyItem(
            id = json.optLong("id"),
            applyNo = json.str("applyNo"),
            applyType = json.optInt("applyType"),
            typeName = json.str("typeName"),
            title = json.str("title"),
            reason = json.str("reason"),
            statusName = json.str("statusName"),
            approverName = json.str("approverName"),
            approveRemark = json.str("approveRemark"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}

/** 考勤记录行 */
data class AttendanceItem(
    val date: String,
    val checkIn: String,
    val checkOut: String,
    val status: Int,
    val statusName: String
) {
    companion object {
        fun from(json: JSONObject) = AttendanceItem(
            date = json.str("attendDate"),
            checkIn = json.str("checkIn").replace("T", " ").takeLast(8).let {
                if (it.length == 8) it.substring(0, 5) else ""
            },
            checkOut = json.str("checkOut").replace("T", " ").takeLast(8).let {
                if (it.length == 8) it.substring(0, 5) else ""
            },
            status = json.optInt("status"),
            statusName = json.str("statusName")
        )
    }
}

/** 今日考勤：record 可能为 null */
data class AttendanceToday(val today: String, val workStart: String, val workEnd: String, val record: AttendanceItem?) {
    companion object {
        fun from(json: JSONObject) = AttendanceToday(
            today = json.str("today"),
            workStart = json.str("workStart"),
            workEnd = json.str("workEnd"),
            record = json.optJSONObject("record")?.let { AttendanceItem.from(it) }
        )
    }
}

data class MeetingRoomItem(
    val id: Long,
    val roomName: String,
    val location: String,
    val capacity: Int,
    val facility: String
) {
    companion object {
        fun from(json: JSONObject) = MeetingRoomItem(
            id = json.optLong("id"),
            roomName = json.str("roomName"),
            location = json.str("location"),
            capacity = json.optInt("capacity"),
            facility = json.str("facility")
        )
    }
}

data class BookingItem(
    val id: Long,
    val roomId: Long,
    val roomName: String,
    val title: String,
    val userName: String,
    val date: String,
    val startTime: String,
    val endTime: String,
    val timeRange: String,
    val status: Int,
    val statusName: String
) {
    companion object {
        fun from(json: JSONObject) = BookingItem(
            id = json.optLong("id"),
            roomId = json.optLong("roomId"),
            roomName = json.str("roomName"),
            title = json.str("title"),
            userName = json.str("userName"),
            date = json.str("bookDate"),
            startTime = json.str("startTime"),
            endTime = json.str("endTime"),
            timeRange = json.str("timeRange").ifEmpty {
                "${json.str("startTime")}-${json.str("endTime")}"
            },
            status = json.optInt("status", 1),
            statusName = json.str("statusName")
        )
    }
}

data class SalaryItem(
    val id: Long,
    val month: String,
    val baseSalary: Double,
    val bonus: Double,
    val deduction: Double,
    val socialSecurity: Double,
    val netSalary: Double,
    val remark: String
) {
    companion object {
        fun from(json: JSONObject) = SalaryItem(
            id = json.optLong("id"),
            month = json.str("salaryMonth"),
            baseSalary = json.optDouble("baseSalary", 0.0),
            bonus = json.optDouble("bonus", 0.0),
            deduction = json.optDouble("deduction", 0.0),
            socialSecurity = json.optDouble("socialSecurity", 0.0),
            netSalary = json.optDouble("netSalary", 0.0),
            remark = json.str("remark")
        )
    }
}

data class TrainingItem(
    val id: Long,
    val title: String,
    val lecturer: String,
    val startTime: String,
    val place: String,
    val capacity: Int,
    val signupCount: Int,
    val status: Int,
    val joined: Boolean
) {
    companion object {
        fun from(json: JSONObject) = TrainingItem(
            id = json.optLong("id"),
            title = json.str("title"),
            lecturer = json.str("lecturer"),
            startTime = json.str("startTime").replace("T", " "),
            place = json.str("place"),
            capacity = json.optInt("capacity"),
            signupCount = json.optInt("signupCount"),
            status = json.optInt("status"),
            joined = json.optBoolean("joined")
        )
    }
}

/** 待办汇总，字段与后端 /api/todo/summary 一致 */
data class TodoSummary(val approval: Int, val outbound: Int, val mine: Int) {
    val total: Int get() = approval + outbound
}

/** 待办/审批任务，字段与后端 ApprovalTask 一致 */
data class TodoItem(
    val bizType: String,
    val id: Long,
    val applyNo: String,
    val bizName: String,
    val title: String,
    val summary: String,
    val applicantName: String,
    val deptName: String,
    val statusName: String,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = TodoItem(
            bizType = json.str("bizType"),
            id = json.optLong("id"),
            applyNo = json.str("applyNo"),
            bizName = json.str("bizName"),
            title = json.str("title"),
            summary = json.str("summary"),
            applicantName = json.str("applicantName"),
            deptName = json.str("deptName"),
            statusName = json.str("statusName"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}
// ===== 协同办公（C 端新增模块） =====

/** 日程安排：level 1普通 2重要 3紧急，status 0未完成 1已完成 */
data class ScheduleItem(
    val id: Long,
    val title: String,
    val content: String,
    val startTime: String,
    val endTime: String,
    val place: String,
    val level: Int,
    val status: Int
) {
    companion object {
        fun from(json: JSONObject) = ScheduleItem(
            id = json.optLong("id"),
            title = json.str("title"),
            content = json.str("content"),
            startTime = json.str("startTime").replace("T", " "),
            endTime = json.str("endTime").replace("T", " "),
            place = json.str("place"),
            level = json.optInt("level", 1),
            status = json.optInt("status")
        )
    }
}

/** 任务协作：priority 1低 2中 3高，status 1待处理 2进行中 3已完成 4已取消 */
data class CollabTaskItem(
    val id: Long,
    val title: String,
    val content: String,
    val priority: Int,
    val status: Int,
    val assignerName: String,
    val assigneeId: Long,
    val assigneeName: String,
    val dueDate: String
) {
    companion object {
        fun from(json: JSONObject) = CollabTaskItem(
            id = json.optLong("id"),
            title = json.str("title"),
            content = json.str("content"),
            priority = json.optInt("priority", 2),
            status = json.optInt("status", 1),
            assignerName = json.str("assignerName"),
            assigneeId = json.optLong("assigneeId"),
            assigneeName = json.str("assigneeName"),
            dueDate = json.str("dueDate")
        )
    }
}

/** 内部邮件：readFlag 0未读 1已读 */
data class CollabMailItem(
    val id: Long,
    val senderName: String,
    val receiverId: Long,
    val receiverName: String,
    val subject: String,
    val content: String,
    val readFlag: Int,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = CollabMailItem(
            id = json.optLong("id"),
            senderName = json.str("senderName"),
            receiverId = json.optLong("receiverId"),
            receiverName = json.str("receiverName"),
            subject = json.str("subject"),
            content = json.str("content"),
            readFlag = json.optInt("readFlag"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}

/** 共享文档 */
data class CollabDocItem(
    val id: Long,
    val docName: String,
    val category: String,
    val fileName: String,
    val fileSize: Long,
    val remark: String,
    val uploaderName: String,
    val downloadCount: Int,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = CollabDocItem(
            id = json.optLong("id"),
            docName = json.str("docName"),
            category = json.str("category"),
            fileName = json.str("fileName"),
            fileSize = json.optLong("fileSize"),
            remark = json.str("remark"),
            uploaderName = json.str("uploaderName"),
            downloadCount = json.optInt("downloadCount"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}

/** 日报周报：reportType 1日报 2周报 */
data class CollabReportItem(
    val id: Long,
    val reportType: Int,
    val reportDate: String,
    val title: String,
    val content: String,
    val nextPlan: String,
    val userName: String,
    val deptName: String
) {
    companion object {
        fun from(json: JSONObject) = CollabReportItem(
            id = json.optLong("id"),
            reportType = json.optInt("reportType", 1),
            reportDate = json.str("reportDate"),
            title = json.str("title"),
            content = json.str("content"),
            nextPlan = json.str("nextPlan"),
            userName = json.str("userName"),
            deptName = json.str("deptName")
        )
    }
}

/** 通讯录（选收件人/负责人用） */
data class ContactItem(val id: Long, val nickname: String, val deptName: String) {
    companion object {
        fun from(json: JSONObject) = ContactItem(
            id = json.optLong("id"),
            nickname = json.str("nickname"),
            deptName = json.str("deptName")
        )
    }

    val label: String get() = if (deptName.isEmpty()) nickname else "$nickname · $deptName"
}

/** 审批中心任务：办公用品申领（APPLY_FORM）与通用申请（HR_APPLY）合并后的列表项 */
data class ApprovalTaskItem(
    val bizType: String,
    val id: Long,
    val applyNo: String,
    val bizName: String,
    val title: String,
    val summary: String,
    val applicantName: String,
    val deptName: String,
    val status: Int,
    val statusName: String,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = ApprovalTaskItem(
            bizType = json.str("bizType"),
            id = json.optLong("id"),
            applyNo = json.str("applyNo"),
            bizName = json.str("bizName"),
            title = json.str("title"),
            summary = json.str("summary"),
            applicantName = json.str("applicantName"),
            deptName = json.str("deptName"),
            status = json.optInt("status"),
            statusName = json.str("statusName"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}

/** 办公用品（库存管理用，比选品用的 GoodsItem 多分类/预警/状态） */
data class StockGoodsItem(
    val id: Long,
    val goodsName: String,
    val category: String,
    val spec: String,
    val unit: String,
    val stock: Int,
    val warnThreshold: Int,
    val status: Int
) {
    companion object {
        fun from(json: JSONObject) = StockGoodsItem(
            id = json.optLong("id"),
            goodsName = json.str("goodsName"),
            category = json.str("category"),
            spec = json.str("spec"),
            unit = json.str("unit"),
            stock = json.optInt("stock"),
            warnThreshold = json.optInt("warnThreshold"),
            status = json.optInt("status", 1)
        )
    }
}

/** 库存流水（recordType：1入库 / 2出库 / 3盘点调整） */
data class StockRecordItem(
    val id: Long,
    val goodsName: String,
    val spec: String,
    val unit: String,
    val recordType: Int,
    val changeQuantity: Int,
    val stockAfter: Int,
    val applyNo: String,
    val operatorName: String,
    val remark: String,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = StockRecordItem(
            id = json.optLong("id"),
            goodsName = json.str("goodsName"),
            spec = json.str("spec"),
            unit = json.str("unit"),
            recordType = json.optInt("recordType", 1),
            changeQuantity = json.optInt("changeQuantity"),
            stockAfter = json.optInt("stockAfter"),
            applyNo = json.str("applyNo"),
            operatorName = json.str("operatorName"),
            remark = json.str("remark"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}

/** 供应商档案 */
data class SupplierItem(
    val id: Long,
    val supplierNo: String,
    val supplierName: String,
    val contactName: String,
    val phone: String,
    val category: String,
    val address: String,
    val status: Int
) {
    companion object {
        fun from(json: JSONObject) = SupplierItem(
            id = json.optLong("id"),
            supplierNo = json.str("supplierNo"),
            supplierName = json.str("supplierName"),
            contactName = json.str("contactName"),
            phone = json.str("phone"),
            category = json.str("category"),
            address = json.str("address"),
            status = json.optInt("status", 1)
        )
    }
}

/** 采购建议（status：0待采购 / 1已入库 / 2已忽略） */
data class PurchaseItem(
    val id: Long,
    val goodsName: String,
    val category: String,
    val spec: String,
    val unit: String,
    val currentStock: Int,
    val warnThreshold: Int,
    val suggestQuantity: Int,
    val status: Int,
    val remark: String,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = PurchaseItem(
            id = json.optLong("id"),
            goodsName = json.str("goodsName"),
            category = json.str("category"),
            spec = json.str("spec"),
            unit = json.str("unit"),
            currentStock = json.optInt("currentStock"),
            warnThreshold = json.optInt("warnThreshold"),
            suggestQuantity = json.optInt("suggestQuantity"),
            status = json.optInt("status"),
            remark = json.str("remark"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}

/** 库存盘点单（status：0盘点中 / 1已完成） */
data class StockCheckRow(
    val id: Long,
    val checkNo: String,
    val category: String,
    val status: Int,
    val itemCount: Int,
    val diffCount: Int,
    val profitTotal: Int,
    val lossTotal: Int,
    val operatorName: String,
    val remark: String,
    val createTime: String,
    val finishTime: String
) {
    companion object {
        fun from(json: JSONObject) = StockCheckRow(
            id = json.optLong("id"),
            checkNo = json.str("checkNo"),
            category = json.str("category"),
            status = json.optInt("status"),
            itemCount = json.optInt("itemCount"),
            diffCount = json.optInt("diffCount"),
            profitTotal = json.optInt("profitTotal"),
            lossTotal = json.optInt("lossTotal"),
            operatorName = json.str("operatorName"),
            remark = json.str("remark"),
            createTime = json.str("createTime").replace("T", " "),
            finishTime = json.str("finishTime").replace("T", " ")
        )
    }
}

/** 固定资产（status：1在用 / 2闲置 / 3维修 / 4报废） */
data class AssetItem(
    val id: Long,
    val assetNo: String,
    val assetName: String,
    val category: String,
    val spec: String,
    val status: Int,
    val deptName: String,
    val keeperName: String,
    val purchaseDate: String,
    val purchasePrice: Double,
    val location: String
) {
    companion object {
        fun from(json: JSONObject) = AssetItem(
            id = json.optLong("id"),
            assetNo = json.str("assetNo"),
            assetName = json.str("assetName"),
            category = json.str("category"),
            spec = json.str("spec"),
            status = json.optInt("status", 2),
            deptName = json.str("deptName"),
            keeperName = json.str("keeperName"),
            purchaseDate = json.str("purchaseDate").replace("T", " "),
            purchasePrice = json.optDouble("purchasePrice", 0.0),
            location = json.str("location")
        )
    }
}

/** 资产领用/归还记录（recordType：1领用 / 2归还） */
data class AssetRecordItem(
    val id: Long,
    val assetNo: String,
    val assetName: String,
    val recordType: Int,
    val keeperName: String,
    val deptName: String,
    val operatorName: String,
    val remark: String,
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = AssetRecordItem(
            id = json.optLong("id"),
            assetNo = json.str("assetNo"),
            assetName = json.str("assetName"),
            recordType = json.optInt("recordType", 1),
            keeperName = json.str("keeperName"),
            deptName = json.str("deptName"),
            operatorName = json.str("operatorName"),
            remark = json.str("remark"),
            createTime = json.str("createTime").replace("T", " ")
        )
    }
}

/** 考勤统计行（某员工某月汇总） */
data class AttendanceStatItem(
    val userName: String,
    val totalDays: Int,
    val attendDays: Int,
    val lateCount: Int,
    val earlyCount: Int,
    val missCount: Int
) {
    companion object {
        fun from(json: JSONObject) = AttendanceStatItem(
            userName = json.str("userName"),
            totalDays = json.optInt("totalDays"),
            attendDays = json.optInt("attendDays"),
            lateCount = json.optInt("lateCount"),
            earlyCount = json.optInt("earlyCount"),
            missCount = json.optInt("missCount")
        )
    }
}
/** 后端 null 经 JSONObject 会变成字符串 "null"，统一收敛为默认值 */
fun JSONObject.str(key: String, fallback: String = ""): String {
    val v = optString(key, fallback)
    return if (v == "null") fallback else v
}
