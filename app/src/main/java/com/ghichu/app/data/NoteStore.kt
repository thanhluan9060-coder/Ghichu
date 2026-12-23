package com.ghichu.app.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** Lưu ghi chú trong SQLite trên máy. */
class NoteStore private constructor(context: Context) :
    SQLiteOpenHelper(context, "notes.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE notes (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                content TEXT NOT NULL,
                pinned INTEGER NOT NULL DEFAULT 0,
                created_at INTEGER NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    /** Khi đổi cấu trúc bảng: tăng số phiên bản ở trên và viết lệnh ALTER TABLE tại đây. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** Ghi chú đã ghim đứng trước, sau đó mới sửa đứng trước. */
    fun all(): List<Note> =
        readableDatabase.query("notes", null, null, null, null, null, "pinned DESC, updated_at DESC")
            .use { cursor ->
                buildList {
                    while (cursor.moveToNext()) add(read(cursor))
                }
            }

    fun get(id: Long): Note? =
        readableDatabase.query("notes", null, "id = ?", arrayOf(id.toString()), null, null, null)
            .use { cursor -> if (cursor.moveToFirst()) read(cursor) else null }

    /** Thêm mới nếu ghi chú chưa có id, ngược lại thì cập nhật. Trả về bản đã lưu. */
    fun save(note: Note): Note {
        val now = System.currentTimeMillis()
        val saved = note.copy(
            createdAt = if (note.id == 0L) now else note.createdAt,
            updatedAt = now,
        )
        val values = ContentValues().apply {
            put("title", saved.title)
            put("content", NoteCodec.encode(saved.blocks))
            put("pinned", if (saved.pinned) 1 else 0)
            put("created_at", saved.createdAt)
            put("updated_at", saved.updatedAt)
        }
        if (saved.id == 0L) {
            return saved.copy(id = writableDatabase.insertOrThrow("notes", null, values))
        }
        writableDatabase.update("notes", values, "id = ?", arrayOf(saved.id.toString()))
        return saved
    }

    fun setPinned(id: Long, pinned: Boolean) {
        val values = ContentValues().apply { put("pinned", if (pinned) 1 else 0) }
        writableDatabase.update("notes", values, "id = ?", arrayOf(id.toString()))
    }

    fun delete(id: Long) {
        writableDatabase.delete("notes", "id = ?", arrayOf(id.toString()))
    }

    private fun read(cursor: Cursor) = Note(
        id = cursor.getLong(cursor.getColumnIndexOrThrow("id")),
        title = cursor.getString(cursor.getColumnIndexOrThrow("title")),
        blocks = NoteCodec.decode(cursor.getString(cursor.getColumnIndexOrThrow("content"))),
        pinned = cursor.getInt(cursor.getColumnIndexOrThrow("pinned")) == 1,
        createdAt = cursor.getLong(cursor.getColumnIndexOrThrow("created_at")),
        updatedAt = cursor.getLong(cursor.getColumnIndexOrThrow("updated_at")),
    )

    companion object {
        @Volatile
        private var instance: NoteStore? = null

        fun get(context: Context): NoteStore =
            instance ?: synchronized(this) {
                instance ?: NoteStore(context.applicationContext).also { instance = it }
            }
    }
}
