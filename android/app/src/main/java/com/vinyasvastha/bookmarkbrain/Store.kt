package com.vinyasvastha.bookmarkbrain

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The bookmarks, in Android's built-in SQLite in app storage. The page holds the logic. */
class Store(context: Context) : SQLiteOpenHelper(context, "bookmarks.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE bookmarks (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                url_key TEXT UNIQUE NOT NULL,
                url TEXT NOT NULL,
                title TEXT, category TEXT, tags TEXT, summary TEXT, folders TEXT, browsers TEXT,
                date_added TEXT, comment TEXT, comment_updated_at TEXT, ai_msg TEXT,
                hidden INTEGER DEFAULT 0)"""
        )
        db.execSQL("CREATE TABLE meta (k TEXT PRIMARY KEY, v TEXT)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}

    fun all(): JSONObject {
        val arr = JSONArray()
        readableDatabase.rawQuery("SELECT * FROM bookmarks ORDER BY LOWER(COALESCE(title,url))", null).use { c ->
            while (c.moveToNext()) arr.put(JSONObject().apply {
                put("id", c.getLong(c.getColumnIndexOrThrow("id")))
                put("hidden", c.getInt(c.getColumnIndexOrThrow("hidden")) == 1)
                for (k in TEXT_FIELDS) put(k, c.getString(c.getColumnIndexOrThrow(k)) ?: "")
            })
        }
        return JSONObject().put("bookmarks", arr).put("categories", JSONArray(meta("categories").ifEmpty { "[]" }))
    }

    private fun meta(k: String): String = readableDatabase.rawQuery("SELECT v FROM meta WHERE k=?", arrayOf(k))
        .use { if (it.moveToFirst()) it.getString(0) ?: "" else "" }

    fun setCategories(json: String) {
        writableDatabase.insertWithOnConflict("meta", null,
            ContentValues().apply { put("k", "categories"); put("v", JSONArray(json).toString()) },
            SQLiteDatabase.CONFLICT_REPLACE)
    }

    /** Returns the new id, or -(existing id) if the link is already in the list. */
    fun add(item: JSONObject): Long {
        val url = item.optString("url").trim()
        val db = writableDatabase
        db.rawQuery("SELECT id FROM bookmarks WHERE url_key=?", arrayOf(urlKey(url))).use {
            if (it.moveToFirst()) return -it.getLong(0)
        }
        val note = item.optString("comment").trim()
        return db.insertOrThrow("bookmarks", null, ContentValues().apply {
            put("url_key", urlKey(url)); put("url", url)
            put("title", item.optString("title").trim().ifEmpty { url })
            put("folders", item.optString("folders")); put("browsers", item.optString("browsers"))
            put("date_added", item.optString("date_added").ifEmpty { today() })
            put("comment", note); put("comment_updated_at", if (note.isEmpty()) "" else isoNow())
        })
    }

    /** Adds many links in one transaction; links already present are left alone. */
    fun addMany(items: JSONArray): Int {
        var added = 0
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (i in 0 until items.length()) if (add(items.getJSONObject(i)) > 0) added++
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return added
    }

    /** Each patch is {id, and only the fields that change}. */
    fun update(patches: JSONArray) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (i in 0 until patches.length()) {
                val p = patches.getJSONObject(i)
                val v = ContentValues()
                for (k in EDITABLE) if (p.has(k)) v.put(k, p.getString(k))
                if (p.has("comment")) v.put("comment_updated_at", isoNow())
                if (p.has("hidden")) v.put("hidden", if (p.getBoolean("hidden")) 1 else 0)
                if (v.size() > 0) db.update("bookmarks", v, "id=?", arrayOf(p.getLong("id").toString()))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    companion object {
        private val EDITABLE = listOf("title", "category", "tags", "summary", "comment", "ai_msg")
        private val TEXT_FIELDS = EDITABLE + listOf("url", "folders", "browsers", "date_added")

        /** Same as url_key() in the Windows program, so both agree which links are the same. */
        fun urlKey(url: String): String {
            var u = url.trim()
            val i = u.indexOf("://")
            if (i >= 0) {
                val rest = u.substring(i + 3)
                val slash = rest.indexOf('/')
                val host = if (slash < 0) rest else rest.substring(0, slash)
                val path = if (slash < 0) "" else rest.substring(slash)
                u = u.substring(0, i).lowercase() + "://" + host.lowercase() + path
            }
            return u.trimEnd('/')
        }

        private fun isoNow(): String = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", Locale.US).format(Date())
        private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
