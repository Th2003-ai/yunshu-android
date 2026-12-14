package com.example.yunshu.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.example.yunshu.R
import com.example.yunshu.model.BookingItem
import com.example.yunshu.net.Repo
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch
import java.time.LocalDate

/** 会议室预订：选日期 → 看各会议室占用 → 预订/取消。 */
class MeetingActivity : AppCompatActivity() {

    private var date: LocalDate = LocalDate.now()
    private lateinit var tvDate: TextView
    private lateinit var roomBox: LinearLayout
    private lateinit var bookingBox: LinearLayout
    private lateinit var tvEmpty: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_meeting)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        toolbar.setNavigationOnClickListener { finish() }

        tvDate = findViewById(R.id.tvDate)
        roomBox = findViewById(R.id.roomBox)
        bookingBox = findViewById(R.id.bookingBox)
        tvEmpty = findViewById(R.id.tvEmpty)

        tvDate.text = date.toString()
        findViewById<MaterialButton>(R.id.btnPickDate).setOnClickListener {
            DatePickerDialog(
                this,
                { _, y, m, d ->
                    date = LocalDate.of(y, m + 1, d)
                    tvDate.text = date.toString()
                    load()
                },
                date.year, date.monthValue - 1, date.dayOfMonth
            ).show()
        }
        load()
    }

    private fun load() {
        lifecycleScope.launch {
            try {
                val rooms = Repo.meetingRooms(this@MeetingActivity)
                val bookings = Repo.meetingBookings(this@MeetingActivity, date.toString())
                renderRooms(rooms, bookings)
                renderBookings(bookings)
            } catch (e: Exception) {
                Toast.makeText(this@MeetingActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun renderRooms(
        rooms: List<com.example.yunshu.model.MeetingRoomItem>,
        bookings: List<BookingItem>
    ) {
        roomBox.removeAllViews()
        rooms.forEach { room ->
            val used = bookings.count { it.roomId == room.id }
            roomBox.addView(
                lineView(
                    LineRow(
                        title = room.roomName,
                        sub = "${room.location} · ${getString(R.string.mt_capacity, room.capacity)}",
                        trailing = getString(R.string.mt_room_status, used),
                        action = getString(R.string.mt_book),
                        onAction = { book(room.id, room.roomName) }
                    )
                )
            )
        }
    }

    private fun renderBookings(bookings: List<BookingItem>) {
        bookingBox.removeAllViews()
        tvEmpty.visibility = if (bookings.isEmpty()) View.VISIBLE else View.GONE
        bookings.forEach { item ->
            bookingBox.addView(
                lineView(
                    LineRow(
                        title = item.title,
                        sub = "${item.timeRange} · ${item.roomName} · ${item.userName}",
                        trailing = item.statusName,
                        action = if (item.status == 1) getString(R.string.mt_cancel) else null,
                        onAction = { cancel(item.id) }
                    )
                )
            )
        }
    }

    private fun lineView(row: LineRow): View {
        val v = layoutInflater.inflate(R.layout.item_line, roomBox, false)
        LineAdapter.Holder(v).bind(row)
        return v
    }

    private fun book(roomId: Long, roomName: String) {
        val content = layoutInflater.inflate(R.layout.dialog_booking, null)
        val etTitle = content.findViewById<TextInputEditText>(R.id.etTitle)
        val etStart = content.findViewById<TextInputEditText>(R.id.etStart)
        val etEnd = content.findViewById<TextInputEditText>(R.id.etEnd)
        pickTime(etStart, 9)
        pickTime(etEnd, 10)

        AlertDialog.Builder(this)
            .setTitle(roomName)
            .setView(content)
            .setPositiveButton(R.string.mt_ok) { _, _ ->
                val title = etTitle.text?.toString()?.trim().orEmpty()
                val start = etStart.text?.toString().orEmpty()
                val end = etEnd.text?.toString().orEmpty()
                if (title.isEmpty()) {
                    Toast.makeText(this, R.string.mt_need_title, Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                submit(roomId, title, start, end)
            }
            .setNegativeButton(R.string.mt_cancel_dialog, null)
            .show()
    }

    private fun pickTime(edit: EditText, hour: Int) {
        edit.setOnClickListener {
            TimePickerDialog(this, { _, h, m ->
                edit.setText(String.format("%02d:%02d", h, m))
            }, hour, 0, true).show()
        }
        edit.setText(String.format("%02d:00", hour))
    }

    private fun submit(roomId: Long, title: String, start: String, end: String) {
        val body = org.json.JSONObject()
            .put("roomId", roomId)
            .put("title", title)
            .put("bookDate", date.toString())
            .put("startTime", start)
            .put("endTime", end)
        lifecycleScope.launch {
            try {
                Repo.createBooking(this@MeetingActivity, body)
                Toast.makeText(this@MeetingActivity, R.string.mt_booked, Toast.LENGTH_SHORT).show()
                load()
            } catch (e: Exception) {
                Toast.makeText(this@MeetingActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun cancel(id: Long) {
        lifecycleScope.launch {
            try {
                Repo.cancelBooking(this@MeetingActivity, id)
                Toast.makeText(this@MeetingActivity, R.string.mt_cancelled, Toast.LENGTH_SHORT).show()
                load()
            } catch (e: Exception) {
                Toast.makeText(this@MeetingActivity, e.message, Toast.LENGTH_LONG).show()
            }
        }
    }
}
