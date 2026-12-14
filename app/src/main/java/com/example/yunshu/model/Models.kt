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
                    arr.optJSONObject(i)?.optString("roleName")?.let { if (it.isNotEmpty()) roles.add(it) }
                }
            }
            return UserInfo(
                id = json.optLong("id"),
                username = json.optString("username"),
                nickname = json.optString("nickname").ifEmpty { json.optString("username") },
                deptName = json.optString("deptName"),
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
            title = json.optString("title"),
            content = json.optString("content"),
            categoryName = json.optString("categoryName"),
            publisherName = json.optString("publisherName"),
            topFlag = json.optInt("topFlag"),
            createTime = json.optString("createTime").replace("T", " ")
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
    val createTime: String
) {
    companion object {
        fun from(json: JSONObject) = ApplyItem(
            id = json.optLong("id"),
            applyNo = json.optString("applyNo"),
            goodsSummary = json.optString("goodsSummary"),
            applyReason = json.optString("applyReason"),
            totalQuantity = json.optInt("totalQuantity"),
            status = json.optInt("status"),
            statusName = json.optString("statusName"),
            approverName = json.optString("approverName"),
            rejectReason = json.optString("rejectReason", ""),
            createTime = json.optString("createTime").replace("T", " ")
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
            name = json.optString("goodsName"),
            spec = json.optString("spec"),
            unit = json.optString("unit"),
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
            title = json.optString("title"),
            content = json.optString("content"),
            readFlag = json.optInt("readFlag"),
            createTime = json.optString("createTime").replace("T", " ")
        )
    }
}

/** 通用申请的 15 种类型（/api/hr/apply/types） */
data class ApplyTypeOption(val value: Int, val label: String) {
    companion object {
        fun from(json: JSONObject) =
            ApplyTypeOption(json.optInt("value"), json.optString("label"))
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
            applyNo = json.optString("applyNo"),
            applyType = json.optInt("applyType"),
            typeName = json.optString("typeName"),
            title = json.optString("title"),
            reason = json.optString("reason"),
            statusName = json.optString("statusName"),
            approverName = json.optString("approverName"),
            approveRemark = json.optString("approveRemark"),
            createTime = json.optString("createTime").replace("T", " ")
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
            date = json.optString("attendDate"),
            checkIn = json.optString("checkIn").replace("T", " ").takeLast(8).let {
                if (it.length == 8) it.substring(0, 5) else ""
            },
            checkOut = json.optString("checkOut").replace("T", " ").takeLast(8).let {
                if (it.length == 8) it.substring(0, 5) else ""
            },
            status = json.optInt("status"),
            statusName = json.optString("statusName")
        )
    }
}

/** 今日考勤：record 可能为 null */
data class AttendanceToday(val today: String, val workStart: String, val workEnd: String, val record: AttendanceItem?) {
    companion object {
        fun from(json: JSONObject) = AttendanceToday(
            today = json.optString("today"),
            workStart = json.optString("workStart"),
            workEnd = json.optString("workEnd"),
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
            roomName = json.optString("roomName"),
            location = json.optString("location"),
            capacity = json.optInt("capacity"),
            facility = json.optString("facility")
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
            roomName = json.optString("roomName"),
            title = json.optString("title"),
            userName = json.optString("userName"),
            date = json.optString("bookDate"),
            startTime = json.optString("startTime"),
            endTime = json.optString("endTime"),
            timeRange = json.optString("timeRange").ifEmpty {
                "${json.optString("startTime")}-${json.optString("endTime")}"
            },
            status = json.optInt("status", 1),
            statusName = json.optString("statusName")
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
            month = json.optString("salaryMonth"),
            baseSalary = json.optDouble("baseSalary", 0.0),
            bonus = json.optDouble("bonus", 0.0),
            deduction = json.optDouble("deduction", 0.0),
            socialSecurity = json.optDouble("socialSecurity", 0.0),
            netSalary = json.optDouble("netSalary", 0.0),
            remark = json.optString("remark")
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
            title = json.optString("title"),
            lecturer = json.optString("lecturer"),
            startTime = json.optString("startTime").replace("T", " "),
            place = json.optString("place"),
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
            bizType = json.optString("bizType"),
            id = json.optLong("id"),
            applyNo = json.optString("applyNo"),
            bizName = json.optString("bizName"),
            title = json.optString("title"),
            summary = json.optString("summary"),
            applicantName = json.optString("applicantName"),
            deptName = json.optString("deptName"),
            statusName = json.optString("statusName"),
            createTime = json.optString("createTime").replace("T", " ")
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
            title = json.optString("title"),
            content = json.optString("content"),
            startTime = json.optString("startTime").replace("T", " "),
            endTime = json.optString("endTime").replace("T", " "),
            place = json.optString("place"),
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
            title = json.optString("title"),
            content = json.optString("content"),
            priority = json.optInt("priority", 2),
            status = json.optInt("status", 1),
            assignerName = json.optString("assignerName"),
            assigneeId = json.optLong("assigneeId"),
            assigneeName = json.optString("assigneeName"),
            dueDate = json.optString("dueDate")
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
            senderName = json.optString("senderName"),
            receiverId = json.optLong("receiverId"),
            receiverName = json.optString("receiverName"),
            subject = json.optString("subject"),
            content = json.optString("content"),
            readFlag = json.optInt("readFlag"),
            createTime = json.optString("createTime").replace("T", " ")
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
            docName = json.optString("docName"),
            category = json.optString("category"),
            fileName = json.optString("fileName"),
            fileSize = json.optLong("fileSize"),
            remark = json.optString("remark"),
            uploaderName = json.optString("uploaderName"),
            downloadCount = json.optInt("downloadCount"),
            createTime = json.optString("createTime").replace("T", " ")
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
            reportDate = json.optString("reportDate"),
            title = json.optString("title"),
            content = json.optString("content"),
            nextPlan = json.optString("nextPlan"),
            userName = json.optString("userName"),
            deptName = json.optString("deptName")
        )
    }
}

/** 通讯录（选收件人/负责人用） */
data class ContactItem(val id: Long, val nickname: String, val deptName: String) {
    companion object {
        fun from(json: JSONObject) = ContactItem(
            id = json.optLong("id"),
            nickname = json.optString("nickname"),
            deptName = json.optString("deptName")
        )
    }

    val label: String get() = if (deptName.isEmpty()) nickname else "$nickname · $deptName"
}