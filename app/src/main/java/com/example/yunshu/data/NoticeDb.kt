package com.example.yunshu.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.yunshu.model.NoticeItem

/**
 * 公告离线缓存。对应课程「数据存储与访问」中的 SQLiteOpenHelper。
 * 断网时公告列表直接从本表读，保证飞机上/没网也能看已下载的公告。
 */
class NoticeDb(context: Context) : SQLiteOpenHelper(context, NAME, null, VERSION) {

    companion object {
        private const val NAME = "yunshu.db"
        private const val VERSION = 1
        private const val TABLE = "notice_cache"
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE (
                id INTEGER PRIMARY KEY,
                title TEXT NOT NULL,
                content TEXT,
                category_name TEXT,
                publisher_name TEXT,
                top_flag INTEGER DEFAULT 0,
                create_time TEXT
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    fun replaceAll(items: List<NoticeItem>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE, null, null)
            items.forEach { item ->
                val values = ContentValues().apply {
                    put("id", item.id)
                    put("title", item.title)
                    put("content", item.content)
                    put("category_name", item.categoryName)
                    put("publisher_name", item.publisherName)
                    put("top_flag", item.topFlag)
                    put("create_time", item.createTime)
                }
                db.insertWithOnConflict(TABLE, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
            db.close()
        }
    }

    fun queryAll(): List<NoticeItem> {
        val result = mutableListOf<NoticeItem>()
        readableDatabase.use { db ->
            db.query(
                TABLE, null, null, null, null, null,
                "top_flag DESC, create_time DESC"
            ).use { cursor ->
                while (cursor.moveToNext()) {
                    result.add(
                        NoticeItem(
                            id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
                            title = cursor.getString(cursor.getColumnIndexOrThrow("title")) ?: "",
                            content = cursor.getString(cursor.getColumnIndexOrThrow("content")) ?: "",
                            categoryName = cursor.getString(cursor.getColumnIndexOrThrow("category_name")) ?: "",
                            publisherName = cursor.getString(cursor.getColumnIndexOrThrow("publisher_name")) ?: "",
                            topFlag = cursor.getInt(cursor.getColumnIndexOrThrow("top_flag")),
                            createTime = cursor.getString(cursor.getColumnIndexOrThrow("create_time")) ?: ""
                        )
                    )
                }
            }
        }
        return result
    }

    fun clear() {
        writableDatabase.use { it.delete(TABLE, null, null) }
    }
}