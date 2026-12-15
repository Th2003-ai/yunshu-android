package com.example.yunshu.net

import android.content.Context
import android.net.Uri
import com.example.yunshu.data.Prefs
import com.example.yunshu.model.ApplyItem
import com.example.yunshu.model.ApplyTypeOption
import com.example.yunshu.model.AttendanceItem
import com.example.yunshu.model.AttendanceToday
import com.example.yunshu.model.BookingItem
import com.example.yunshu.model.CollabDocItem
import com.example.yunshu.model.CollabMailItem
import com.example.yunshu.model.CollabReportItem
import com.example.yunshu.model.CollabTaskItem
import com.example.yunshu.model.ContactItem
import com.example.yunshu.model.HrApplyItem
import com.example.yunshu.model.ScheduleItem
import com.example.yunshu.model.MeetingRoomItem
import com.example.yunshu.model.SalaryItem
import com.example.yunshu.model.TrainingItem
import com.example.yunshu.model.GoodsItem
import com.example.yunshu.model.MenuNode
import com.example.yunshu.model.MessageItem
import com.example.yunshu.model.NoticeItem
import com.example.yunshu.model.TodoItem
import com.example.yunshu.model.TodoSummary
import com.example.yunshu.model.UserInfo
import com.example.yunshu.model.ApprovalTaskItem
import com.example.yunshu.model.AssetItem
import com.example.yunshu.model.AssetRecordItem
import com.example.yunshu.model.AttendanceStatItem
import com.example.yunshu.model.PurchaseItem
import com.example.yunshu.model.StockCheckRow
import com.example.yunshu.model.StockGoodsItem
import com.example.yunshu.model.StockRecordItem
import com.example.yunshu.model.SupplierItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * 业务接口封装。全部在 IO 线程执行，UI 层用协程 await 即可。
 * 接口来自云枢工作台后端（Spring Boot，统一返回 {code,message,data}）。
 */
object Repo {

    data class LoginResult(val token: String, val user: UserInfo, val menus: List<MenuNode>)

    suspend fun login(context: Context, username: String, password: String): LoginResult =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("username", username).put("password", password)
            val data = Http.post(context, "/api/auth/login", body)
                ?: throw ApiException("登录返回为空")
            val token = data.optString("token")
            val json = data.optJSONObject("user") ?: JSONObject()
            val user = UserInfo.from(json)
            Prefs.saveSession(
                context,
                token = token,
                username = user.username,
                nickname = user.nickname,
                dept = user.deptName,
                roles = user.roleNames.joinToString("、")
            )
            LoginResult(token, user, parseMenus(data.optJSONArray("menus")))
        }

    suspend fun me(context: Context): LoginResult =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/auth/me") ?: throw ApiException("获取用户信息失败")
            val user = UserInfo.from(data.optJSONObject("user") ?: JSONObject())
            LoginResult(Prefs.token(context).orEmpty(), user, parseMenus(data.optJSONArray("menus")))
        }

    suspend fun notices(context: Context, page: Int = 1, size: Int = 20): Pair<List<NoticeItem>, Int> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/notice/list?page=$page&size=$size") ?: JSONObject()
            val records = data.optJSONArray("records")
            val list = mutableListOf<NoticeItem>()
            if (records != null) {
                for (i in 0 until records.length()) {
                    list.add(NoticeItem.from(records.getJSONObject(i)))
                }
            }
            list to data.optInt("total")
        }

    suspend fun goodsOptions(context: Context): List<GoodsItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/apply/form/goods-options") ?: JSONObject()
            val array = data.optJSONArray("__array") ?: JSONArray()
            val list = mutableListOf<GoodsItem>()
            for (i in 0 until array.length()) {
                list.add(GoodsItem.from(array.getJSONObject(i)))
            }
            list
        }

    suspend fun submitApply(context: Context, items: List<GoodsItem>, reason: String): Long =
        withContext(Dispatchers.IO) {
            val jsonItems = JSONArray()
            items.filter { it.quantity > 0 }.forEach {
                jsonItems.put(JSONObject().put("goodsId", it.id).put("quantity", it.quantity))
            }
            val body = JSONObject().put("items", jsonItems).put("applyReason", reason)
            val data = Http.post(context, "/api/apply/form/submit", body) ?: JSONObject()
            data.optLong("id")
        }

    suspend fun myApplies(context: Context, page: Int = 1, size: Int = 20): Pair<List<ApplyItem>, Int> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/apply/form/my?page=$page&size=$size") ?: JSONObject()
            val records = data.optJSONArray("records")
            val list = mutableListOf<ApplyItem>()
            if (records != null) {
                for (i in 0 until records.length()) {
                    list.add(ApplyItem.from(records.getJSONObject(i)))
                }
            }
            list to data.optInt("total")
        }

    suspend fun todoSummary(context: Context): TodoSummary =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/todo/summary") ?: JSONObject()
            TodoSummary(
                approval = data.optInt("approval"),
                outbound = data.optInt("outbound"),
                mine = data.optInt("mine")
            )
        }

    suspend fun todoList(context: Context, type: String = "approval"): List<TodoItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/todo/list?type=$type&page=1&size=50") ?: JSONObject()
            val records = data.optJSONArray("records")
            val list = mutableListOf<TodoItem>()
            if (records != null) {
                for (i in 0 until records.length()) {
                    list.add(TodoItem.from(records.getJSONObject(i)))
                }
            }
            list
        }

    suspend fun messages(context: Context, page: Int = 1, size: Int = 20): Pair<List<MessageItem>, Int> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/message/list?page=$page&size=$size") ?: JSONObject()
            val records = data.optJSONArray("records")
            val list = mutableListOf<MessageItem>()
            if (records != null) {
                for (i in 0 until records.length()) {
                    list.add(MessageItem.from(records.getJSONObject(i)))
                }
            }
            list to data.optInt("total")
        }

    suspend fun unreadCount(context: Context): Int =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/message/unread-count") ?: JSONObject()
            // Result<Long> 的 data 是数字，被 Http 包成 {"__array"?} 不会出现；这里兼容两种形态
            data.optInt("value", 0)
        }

    suspend fun markAllRead(context: Context) = withContext(Dispatchers.IO) {
        Http.put(context, "/api/message/read-all", null)
    }

    suspend fun markRead(context: Context, id: Long) = withContext(Dispatchers.IO) {
        Http.put(context, "/api/message/$id/read", null)
    }

    // ===== 通用申请（15 类：请假/加班/调休/外出/出差/用章/采购/报销/借款/发票/报修/账号/设备/证明/内推）=====

    suspend fun applyTypes(context: Context): List<ApplyTypeOption> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/hr/apply/types") ?: JSONObject()
            val array = data.optJSONArray("__array") ?: JSONArray()
            (0 until array.length()).map { ApplyTypeOption.from(array.getJSONObject(it)) }
        }

    suspend fun submitHrApply(context: Context, body: JSONObject): Long =
        withContext(Dispatchers.IO) {
            val data = Http.post(context, "/api/hr/apply/submit", body) ?: JSONObject()
            data.optLong("id")
        }

    suspend fun myHrApplies(context: Context, page: Int = 1, size: Int = 20): Pair<List<HrApplyItem>, Int> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/hr/apply/my?page=$page&size=$size") ?: JSONObject()
            val records = data.optJSONArray("records")
            val list = mutableListOf<HrApplyItem>()
            if (records != null) for (i in 0 until records.length()) list.add(HrApplyItem.from(records.getJSONObject(i)))
            list to data.optInt("total")
        }

    // ===== 考勤打卡 =====

    suspend fun attendanceToday(context: Context): AttendanceToday =
        withContext(Dispatchers.IO) {
            AttendanceToday.from(Http.get(context, "/api/hr/attendance/today") ?: JSONObject())
        }

    suspend fun checkIn(context: Context) = withContext(Dispatchers.IO) {
        Http.post(context, "/api/hr/attendance/check-in", null)
    }

    suspend fun checkOut(context: Context) = withContext(Dispatchers.IO) {
        Http.post(context, "/api/hr/attendance/check-out", null)
    }

    suspend fun attendanceList(context: Context, month: String): List<AttendanceItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/hr/attendance/list?month=$month&page=1&size=31") ?: JSONObject()
            val records = data.optJSONArray("records") ?: JSONArray()
            (0 until records.length()).map { AttendanceItem.from(records.getJSONObject(it)) }
        }

    // ===== 会议室预订 =====

    suspend fun meetingRooms(context: Context): List<MeetingRoomItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/meeting/rooms") ?: JSONObject()
            val array = data.optJSONArray("__array") ?: JSONArray()
            (0 until array.length()).map { MeetingRoomItem.from(array.getJSONObject(it)) }
        }

    suspend fun meetingBookings(context: Context, date: String): List<BookingItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/meeting/bookings?date=$date&page=1&size=50") ?: JSONObject()
            val records = data.optJSONArray("records") ?: JSONArray()
            (0 until records.length()).map { BookingItem.from(records.getJSONObject(it)) }
        }

    suspend fun createBooking(context: Context, body: JSONObject): Long =
        withContext(Dispatchers.IO) {
            val data = Http.post(context, "/api/meeting/bookings", body) ?: JSONObject()
            data.optLong("id")
        }

    suspend fun cancelBooking(context: Context, id: Long) = withContext(Dispatchers.IO) {
        Http.delete(context, "/api/meeting/bookings/$id")
    }

    // ===== 工资条 / 培训 =====

    suspend fun mySalaries(context: Context): List<SalaryItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/hr/salary/my") ?: JSONObject()
            val array = data.optJSONArray("__array") ?: JSONArray()
            (0 until array.length()).map { SalaryItem.from(array.getJSONObject(it)) }
        }

    suspend fun trainings(context: Context): List<TrainingItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/hr/training/list?page=1&size=50") ?: JSONObject()
            val records = data.optJSONArray("records") ?: JSONArray()
            (0 until records.length()).map { TrainingItem.from(records.getJSONObject(it)) }
        }

    suspend fun signupTraining(context: Context, id: Long) = withContext(Dispatchers.IO) {
        Http.post(context, "/api/hr/training/$id/signup", null)
    }

    suspend fun cancelTraining(context: Context, id: Long) = withContext(Dispatchers.IO) {
        Http.delete(context, "/api/hr/training/$id/signup")
    }

    // ===== 协同办公：日程安排 =====

    suspend fun schedules(context: Context, status: Int?): List<ScheduleItem> =
        withContext(Dispatchers.IO) {
            val q = if (status == null) "" else "&status=$status"
            val data = Http.get(context, "/api/collab/schedule?page=1&size=50$q") ?: JSONObject()
            val records = data.optJSONArray("records") ?: JSONArray()
            (0 until records.length()).map { ScheduleItem.from(records.getJSONObject(it)) }
        }

    suspend fun createSchedule(context: Context, body: JSONObject): Long =
        withContext(Dispatchers.IO) {
            (Http.post(context, "/api/collab/schedule", body) ?: JSONObject()).optLong("value")
        }

    suspend fun setScheduleStatus(context: Context, id: Long, status: Int) =
        withContext(Dispatchers.IO) { Http.put(context, "/api/collab/schedule/$id/status?status=$status", null) }

    // ===== 协同办公：任务协作 =====

    suspend fun collabTasks(context: Context, scope: String, status: Int?): List<CollabTaskItem> =
        withContext(Dispatchers.IO) {
            val q = if (status == null) "" else "&status=$status"
            val data = Http.get(context, "/api/collab/task?scope=$scope&page=1&size=50$q") ?: JSONObject()
            val records = data.optJSONArray("records") ?: JSONArray()
            (0 until records.length()).map { CollabTaskItem.from(records.getJSONObject(it)) }
        }

    suspend fun createTask(context: Context, body: JSONObject): Long =
        withContext(Dispatchers.IO) {
            (Http.post(context, "/api/collab/task", body) ?: JSONObject()).optLong("value")
        }

    suspend fun setTaskStatus(context: Context, id: Long, status: Int) =
        withContext(Dispatchers.IO) { Http.put(context, "/api/collab/task/$id/status?status=$status", null) }

    // ===== 协同办公：企业邮箱 =====

    suspend fun mails(context: Context, box: String): List<CollabMailItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/collab/mail?box=$box&page=1&size=50") ?: JSONObject()
            val records = data.optJSONArray("records") ?: JSONArray()
            (0 until records.length()).map { CollabMailItem.from(records.getJSONObject(it)) }
        }

    suspend fun mailUnread(context: Context): Int = withContext(Dispatchers.IO) {
        (Http.get(context, "/api/collab/mail/unread") ?: JSONObject()).optInt("value")
    }

    suspend fun mailDetail(context: Context, id: Long): CollabMailItem =
        withContext(Dispatchers.IO) { CollabMailItem.from(Http.get(context, "/api/collab/mail/$id") ?: JSONObject()) }

    suspend fun sendMail(context: Context, body: JSONObject): Long =
        withContext(Dispatchers.IO) {
            (Http.post(context, "/api/collab/mail", body) ?: JSONObject()).optLong("value")
        }

    suspend fun contacts(context: Context): List<ContactItem> = withContext(Dispatchers.IO) {
        val data = Http.get(context, "/api/collab/mail/contacts") ?: JSONObject()
        val array = data.optJSONArray("__array") ?: JSONArray()
        (0 until array.length()).map { ContactItem.from(array.getJSONObject(it)) }
    }

    // ===== 协同办公：文档空间 =====

    suspend fun docs(context: Context, category: String?): List<CollabDocItem> =
        withContext(Dispatchers.IO) {
            val q = if (category.isNullOrEmpty()) "" else "&category=${java.net.URLEncoder.encode(category, "UTF-8")}"
            val data = Http.get(context, "/api/collab/doc?page=1&size=50$q") ?: JSONObject()
            val records = data.optJSONArray("records") ?: JSONArray()
            (0 until records.length()).map { CollabDocItem.from(records.getJSONObject(it)) }
        }

    suspend fun docCategories(context: Context): List<String> = withContext(Dispatchers.IO) {
        val data = Http.get(context, "/api/collab/doc/categories") ?: JSONObject()
        val array = data.optJSONArray("__array") ?: JSONArray()
        (0 until array.length()).map { array.optString(it) }.filter { it.isNotEmpty() }
    }

    suspend fun uploadDoc(context: Context, uri: Uri, docName: String, category: String): Long =
        withContext(Dispatchers.IO) {
            val resolver = context.contentResolver
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            val name = resolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { c -> if (c.moveToFirst()) c.getString(0) else null } ?: "file.bin"
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val data = Http.upload(
                context, "/api/collab/doc/upload",
                mapOf("docName" to docName, "category" to category, "remark" to ""),
                "file", name, mime, bytes
            ) ?: JSONObject()
            data.optLong("value")
        }

    suspend fun deleteDoc(context: Context, id: Long) =
        withContext(Dispatchers.IO) { Http.delete(context, "/api/collab/doc/$id") }

    // ===== 协同办公：日报周报 =====

    suspend fun reports(context: Context, scope: String, reportType: Int?): List<CollabReportItem> =
        withContext(Dispatchers.IO) {
            val type = reportType?.let { "&reportType=$it" } ?: ""
            val data = Http.get(context, "/api/collab/report?scope=$scope$type&page=1&size=50") ?: JSONObject()
            val records = data.optJSONArray("records") ?: JSONArray()
            (0 until records.length()).map { CollabReportItem.from(records.getJSONObject(it)) }
        }

    suspend fun createReport(context: Context, body: JSONObject): Long =
        withContext(Dispatchers.IO) {
            (Http.post(context, "/api/collab/report", body) ?: JSONObject()).optLong("value")
        }
    // ---------------- 审批中心（申领单 + 通用申请） ----------------

    suspend fun approvalTasks(context: Context, pending: Boolean, bizType: String?): List<ApprovalTaskItem> =
        withContext(Dispatchers.IO) {
            val type = bizType?.let { "&bizType=$it" } ?: ""
            val action = if (pending) "pending" else "done"
            val data = Http.get(context, "/api/approval/center/$action?page=1&size=100$type") ?: JSONObject()
            rows(data).map { ApprovalTaskItem.from(it) }
        }

    /** APPLY_FORM 返回 {form, items}；HR_APPLY 返回单个申请对象 */
    suspend fun approvalDetail(context: Context, task: ApprovalTaskItem): JSONObject =
        withContext(Dispatchers.IO) {
            val path = if (task.bizType == "HR_APPLY") "/api/hr/apply/${task.id}" else "/api/apply/form/${task.id}"
            Http.get(context, path) ?: JSONObject()
        }

    suspend fun approveTask(context: Context, task: ApprovalTaskItem, approved: Boolean, reason: String) =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("approved", approved).put("rejectReason", reason)
            Http.post(context, "/api/approval/center/${task.bizType}/${task.id}/approve", body)
            Unit
        }

    // ---------------- 库存管理 ----------------

    suspend fun stockGoods(context: Context, warnOnly: Boolean = false): List<StockGoodsItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/stock/goods?page=1&size=100&warnOnly=$warnOnly") ?: JSONObject()
            rows(data).map { StockGoodsItem.from(it) }
        }

    suspend fun saveGoods(context: Context, id: Long?, body: JSONObject): Long =
        withContext(Dispatchers.IO) {
            if (id == null) {
                (Http.post(context, "/api/stock/goods", body) ?: JSONObject()).optLong("value")
            } else {
                Http.put(context, "/api/stock/goods/$id", body)
                id
            }
        }

    suspend fun deleteGoods(context: Context, id: Long) = withContext(Dispatchers.IO) {
        Http.delete(context, "/api/stock/goods/$id")
        Unit
    }

    suspend fun goodsInbound(context: Context, id: Long, quantity: Int, remark: String) =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("quantity", quantity).put("remark", remark)
            Http.post(context, "/api/stock/goods/$id/inbound", body)
            Unit
        }

    suspend fun outboundList(context: Context): List<ApplyItem> = withContext(Dispatchers.IO) {
        val data = Http.get(context, "/api/stock/outbound?page=1&size=100") ?: JSONObject()
        rows(data).map { ApplyItem.from(it) }
    }

    /** {ok, shortages, items:[{goodsId,goodsName,spec,unit,quantity,stock,enough}]} */
    suspend fun outboundCheck(context: Context, id: Long): JSONObject = withContext(Dispatchers.IO) {
        Http.get(context, "/api/stock/outbound/$id/check") ?: JSONObject()
    }

    /** {success, message, shortages?} */
    suspend fun outbound(context: Context, id: Long): JSONObject = withContext(Dispatchers.IO) {
        Http.post(context, "/api/stock/outbound/$id", JSONObject()) ?: JSONObject()
    }

    suspend fun stockRecords(context: Context, recordType: Int?): List<StockRecordItem> =
        withContext(Dispatchers.IO) {
            val type = recordType?.let { "&recordType=$it" } ?: ""
            val data = Http.get(context, "/api/stock/record?page=1&size=100$type") ?: JSONObject()
            rows(data).map { StockRecordItem.from(it) }
        }

    suspend fun stockDashboard(context: Context): JSONObject = withContext(Dispatchers.IO) {
        Http.get(context, "/api/stock/dashboard") ?: JSONObject()
    }

    suspend fun suppliers(context: Context): List<SupplierItem> = withContext(Dispatchers.IO) {
        val data = Http.get(context, "/api/stock/supplier?page=1&size=100") ?: JSONObject()
        rows(data).map { SupplierItem.from(it) }
    }

    suspend fun saveSupplier(context: Context, id: Long?, body: JSONObject): Long =
        withContext(Dispatchers.IO) {
            if (id == null) {
                (Http.post(context, "/api/stock/supplier", body) ?: JSONObject()).optLong("value")
            } else {
                Http.put(context, "/api/stock/supplier/$id", body)
                id
            }
        }

    suspend fun deleteSupplier(context: Context, id: Long) = withContext(Dispatchers.IO) {
        Http.delete(context, "/api/stock/supplier/$id")
        Unit
    }

    suspend fun purchases(context: Context, status: Int?): List<PurchaseItem> =
        withContext(Dispatchers.IO) {
            val st = status?.let { "&status=$it" } ?: ""
            val data = Http.get(context, "/api/stock/purchase?page=1&size=100$st") ?: JSONObject()
            rows(data).map { PurchaseItem.from(it) }
        }

    /** 扫描低库存补建建议，返回新建条数 */
    suspend fun purchaseScan(context: Context): Int = withContext(Dispatchers.IO) {
        (Http.post(context, "/api/stock/purchase/scan", JSONObject()) ?: JSONObject()).optInt("value")
    }

    suspend fun purchaseInbound(context: Context, id: Long, quantity: Int, remark: String) =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("quantity", quantity).put("remark", remark)
            Http.post(context, "/api/stock/purchase/$id/inbound", body)
            Unit
        }

    suspend fun purchaseIgnore(context: Context, id: Long) = withContext(Dispatchers.IO) {
        Http.post(context, "/api/stock/purchase/$id/ignore", JSONObject())
        Unit
    }

    suspend fun stockChecks(context: Context, status: Int?): List<StockCheckRow> =
        withContext(Dispatchers.IO) {
            val st = status?.let { "&status=$it" } ?: ""
            val data = Http.get(context, "/api/stock/check?page=1&size=100$st") ?: JSONObject()
            rows(data).map { StockCheckRow.from(it) }
        }

    suspend fun createStockCheck(context: Context, category: String, remark: String): Long =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("category", category).put("remark", remark)
            (Http.post(context, "/api/stock/check", body) ?: JSONObject()).optLong("value")
        }

    /** {check, items:[{id,goodsName,spec,unit,bookStock,actualStock,diffQuantity,remark}]} */
    suspend fun stockCheckDetail(context: Context, id: Long): JSONObject = withContext(Dispatchers.IO) {
        Http.get(context, "/api/stock/check/$id") ?: JSONObject()
    }

    suspend fun saveCheckItems(context: Context, id: Long, items: JSONArray) = withContext(Dispatchers.IO) {
        Http.put(context, "/api/stock/check/$id/items", items)
        Unit
    }

    /** {diffCount, profitTotal, lossTotal} */
    suspend fun finishCheck(context: Context, id: Long): JSONObject = withContext(Dispatchers.IO) {
        Http.post(context, "/api/stock/check/$id/finish", JSONObject()) ?: JSONObject()
    }

    // ---------------- 固定资产 ----------------

    suspend fun assets(context: Context, status: Int?): List<AssetItem> = withContext(Dispatchers.IO) {
        val st = status?.let { "&status=$it" } ?: ""
        val data = Http.get(context, "/api/asset/list?page=1&size=100$st") ?: JSONObject()
        rows(data).map { AssetItem.from(it) }
    }

    suspend fun assetAssign(context: Context, id: Long, keeper: String, dept: String, remark: String) =
        withContext(Dispatchers.IO) {
            val body = JSONObject().put("keeperName", keeper).put("deptName", dept).put("remark", remark)
            Http.post(context, "/api/asset/$id/assign", body)
            Unit
        }

    suspend fun assetRelease(context: Context, id: Long) = withContext(Dispatchers.IO) {
        Http.post(context, "/api/asset/$id/release", JSONObject())
        Unit
    }

    suspend fun assetRecords(context: Context, recordType: Int?): List<AssetRecordItem> =
        withContext(Dispatchers.IO) {
            val type = recordType?.let { "&recordType=$it" } ?: ""
            val data = Http.get(context, "/api/asset/records?page=1&size=100$type") ?: JSONObject()
            rows(data).map { AssetRecordItem.from(it) }
        }

    // ---------------- 数据看板 / 考勤统计 ----------------

    suspend fun boardOverview(context: Context): JSONObject = withContext(Dispatchers.IO) {
        Http.get(context, "/api/board/overview") ?: JSONObject()
    }

    suspend fun attendanceStats(context: Context, month: String): List<AttendanceStatItem> =
        withContext(Dispatchers.IO) {
            val data = Http.get(context, "/api/hr/attendance/stat?month=$month") ?: JSONObject()
            rows(data).map { AttendanceStatItem.from(it) }
        }

    /** 分页信封里的 records，非分页数组被 Http 包成 __array */
    private fun rows(data: JSONObject): List<JSONObject> {
        val arr = data.optJSONArray("records") ?: data.optJSONArray("__array") ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optJSONObject(it) }
    }

    private fun parseMenus(array: JSONArray?): List<MenuNode> {
        if (array == null) return emptyList()
        val list = mutableListOf<MenuNode>()
        for (i in 0 until array.length()) {
            val node = array.optJSONObject(i) ?: continue
            list.add(
                MenuNode(
                    id = node.optLong("id"),
                    name = node.optString("menuName"),
                    path = node.optString("path"),
                    icon = node.optString("icon"),
                    children = parseMenus(node.optJSONArray("children"))
                )
            )
        }
        return list
    }
}