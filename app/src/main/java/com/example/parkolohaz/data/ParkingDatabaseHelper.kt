package com.example.parkolohaz.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ParkingDatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "parking.db"
        private const val DATABASE_VERSION = 1

        const val TABLE_PARKING = "parking"
        const val COLUMN_ID = "id"
        const val COLUMN_PLATE = "plate"
        const val COLUMN_ARRIVAL_TIME = "arrival_time"
        const val COLUMN_DEPARTURE_TIME = "departure_time"
        const val COLUMN_FEE = "fee"
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTableQuery = """
            CREATE TABLE $TABLE_PARKING (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_PLATE TEXT NOT NULL,
                $COLUMN_ARRIVAL_TIME INTEGER NOT NULL,
                $COLUMN_DEPARTURE_TIME INTEGER,
                $COLUMN_FEE INTEGER
            )
        """.trimIndent()
        db.execSQL(createTableQuery)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_PARKING")
        onCreate(db)
    }

    fun isCarParked(plate: String): Boolean {
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PARKING,
            arrayOf(COLUMN_ID),
            "$COLUMN_PLATE = ? AND $COLUMN_DEPARTURE_TIME IS NULL",
            arrayOf(plate.trim().uppercase()),
            null, null, null
        )
        val exists = cursor.count > 0
        cursor.close()
        return exists
    }

    fun insertParking(plate: String, arrivalTime: Long): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_PLATE, plate.trim().uppercase())
            put(COLUMN_ARRIVAL_TIME, arrivalTime)
        }
        return db.insert(TABLE_PARKING, null, values)
    }

    fun getParkedCars(): List<ParkingItem> {
        val list = mutableListOf<ParkingItem>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PARKING,
            null,
            "$COLUMN_DEPARTURE_TIME IS NULL",
            null, null, null,
            "$COLUMN_ARRIVAL_TIME DESC"
        )
        while (cursor.moveToNext()) {
            val id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID))
            val plate = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PLATE))
            val arrivalTime = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ARRIVAL_TIME))
            val departureTime = if (cursor.isNull(cursor.getColumnIndexOrThrow(COLUMN_DEPARTURE_TIME))) null else cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DEPARTURE_TIME))
            val fee = if (cursor.isNull(cursor.getColumnIndexOrThrow(COLUMN_FEE))) null else cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FEE))
            list.add(ParkingItem(id, plate, arrivalTime, departureTime, fee))
        }
        cursor.close()
        return list
    }

    fun getHistoryCars(): List<ParkingItem> {
        val list = mutableListOf<ParkingItem>()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_PARKING,
            null,
            "$COLUMN_DEPARTURE_TIME IS NOT NULL",
            null, null, null,
            "$COLUMN_DEPARTURE_TIME DESC"
        )
        while (cursor.moveToNext()) {
            val id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID))
            val plate = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_PLATE))
            val arrivalTime = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ARRIVAL_TIME))
            val departureTime = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DEPARTURE_TIME))
            val fee = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FEE))
            list.add(ParkingItem(id, plate, arrivalTime, departureTime, fee))
        }
        cursor.close()
        return list
    }

    fun updateDepartureAndFee(id: Long, departureTime: Long, fee: Int): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_DEPARTURE_TIME, departureTime)
            put(COLUMN_FEE, fee)
        }
        return db.update(TABLE_PARKING, values, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    fun deleteHistoryItem(id: Long): Int {
        val db = writableDatabase
        return db.delete(TABLE_PARKING, "$COLUMN_ID = ? AND $COLUMN_DEPARTURE_TIME IS NOT NULL", arrayOf(id.toString()))
    }
}
