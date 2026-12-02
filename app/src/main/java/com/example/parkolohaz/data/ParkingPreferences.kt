package com.example.parkolohaz.data

import android.content.Context

object ParkingPreferences {
    private const val PREFS_NAME = "parking_prefs"
    private const val KEY_HOURLY_RATE = "hourly_rate"
    const val DEFAULT_RATE = 600

    fun getHourlyRate(context: Context): Int {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_HOURLY_RATE, DEFAULT_RATE)
    }

    fun setHourlyRate(context: Context, rate: Int) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putInt(KEY_HOURLY_RATE, rate).apply()
    }
}
