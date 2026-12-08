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