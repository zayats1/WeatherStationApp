package com.bogdandev.weatherstationapp.data

import android.content.Context
import androidx.room.Room
import kotlin.concurrent.Volatile

object DBBuilder {
    @Volatile
    private var INSTANCE: WeatherStationDB? = null

    fun getInstance(context: Context): WeatherStationDB {
        if (INSTANCE == null) {
            synchronized(WeatherStationDB::class) {
                INSTANCE = buildRoomDB(context)
            }
        }
        return INSTANCE!!
    }

    private fun buildRoomDB(context: Context) =
        Room.databaseBuilder(
            context.applicationContext,
            WeatherStationDB::class.java,
            "WeatherStationIPDB" // backwards compat
        ).build()
}
