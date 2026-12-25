package com.example.plantcare.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/** 全 App 共用的 SQLite 資料庫：植物、照護紀錄、通知紀錄三張表。 */
class PlantDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context, "plant_care.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE plant (id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, " +
                "interval_days INTEGER NOT NULL, last_reminded INTEGER NOT NULL DEFAULT 0)"
        )
        db.execSQL(
            "CREATE TABLE care (id INTEGER PRIMARY KEY AUTOINCREMENT, plant_id INTEGER NOT NULL, " +
                "type TEXT NOT NULL, note TEXT NOT NULL, time INTEGER NOT NULL)"
        )
        db.execSQL(
            "CREATE TABLE notice (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL, " +
                "message TEXT NOT NULL, time INTEGER NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    // ---- 植物 ----

    fun addPlant(name: String, intervalDays: Int): Long {
        val values = ContentValues()
        values.put("name", name)
        values.put("interval_days", intervalDays)
        return writableDatabase.insertOrThrow("plant", null, values)
    }

    fun plants(): List<Plant> =
        query("$SELECT_PLANT ORDER BY p.id", emptyArray(), ::readPlant)

    fun plant(id: Long): Plant? =
        query("$SELECT_PLANT WHERE p.id = ?", arrayOf(id.toString()), ::readPlant).firstOrNull()

    /** 連同這棵植物的照護紀錄一起刪除。 */
    fun deletePlant(id: Long) {
        val db = writableDatabase
        val args = arrayOf(id.toString())
        db.beginTransaction()
        try {
            db.delete("care", "plant_id = ?", args)
            db.delete("plant", "id = ?", args)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun lastReminded(plantId: Long): Long =
        query("SELECT last_reminded FROM plant WHERE id = ?", arrayOf(plantId.toString())) {
            it.getLong(0)
        }.firstOrNull() ?: 0L

    fun setLastReminded(plantId: Long, time: Long) {
        val values = ContentValues()
        values.put("last_reminded", time)
        writableDatabase.update("plant", values, "id = ?", arrayOf(plantId.toString()))
    }

    // ---- 照護紀錄 ----

    fun addCare(plantId: Long, type: CareType, note: String) {
        val values = ContentValues()
        values.put("plant_id", plantId)
        values.put("type", type.name)
        values.put("note", note)
        values.put("time", System.currentTimeMillis())
        writableDatabase.insertOrThrow("care", null, values)
    }

    fun cares(plantId: Long): List<CareRecord> =
        query(
            "SELECT type, note, time FROM care WHERE plant_id = ? ORDER BY id DESC",
            arrayOf(plantId.toString())
        ) { CareRecord(CareType.valueOf(it.getString(0)), it.getString(1), it.getLong(2)) }

    // ---- 通知紀錄 ----

    fun addNotice(title: String, message: String) {
        val values = ContentValues()
        values.put("title", title)
        values.put("message", message)
        values.put("time", System.currentTimeMillis())
        writableDatabase.insertOrThrow("notice", null, values)
    }

    fun notices(): List<Notice> =
        query("SELECT id, title, message, time FROM notice ORDER BY id DESC", emptyArray()) {
            Notice(it.getLong(0), it.getString(1), it.getString(2), it.getLong(3))
        }

    fun deleteNotice(id: Long) {
        writableDatabase.delete("notice", "id = ?", arrayOf(id.toString()))
    }

    fun clearNotices() {
        writableDatabase.delete("notice", null, null)
    }

    private fun readPlant(cursor: Cursor) = Plant(
        id = cursor.getLong(0),
        name = cursor.getString(1),
        intervalDays = cursor.getInt(2),
        lastWatered = if (cursor.isNull(3)) null else cursor.getLong(3)
    )

    private fun <T> query(sql: String, args: Array<String>, read: (Cursor) -> T): List<T> {
        val cursor = readableDatabase.rawQuery(sql, args)
        try {
            val result = ArrayList<T>()
            while (cursor.moveToNext()) result.add(read(cursor))
            return result
        } finally {
            cursor.close()
        }
    }

    companion object {
        private const val SELECT_PLANT =
            "SELECT p.id, p.name, p.interval_days, " +
                "(SELECT MAX(c.time) FROM care c WHERE c.plant_id = p.id AND c.type = 'WATER') " +
                "FROM plant p"

        @Volatile
        private var instance: PlantDatabase? = null

        fun get(context: Context): PlantDatabase = instance ?: synchronized(this) {
            instance ?: PlantDatabase(context.applicationContext).also { instance = it }
        }
    }
}
