package com.bogdandev.weatherstationapp.data

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [SavedProviders::class, SavedMeasurements::class],
    version = 1
)
abstract class WeatherStationDB : RoomDatabase() {
    abstract val savedProvidersDao: SavedProvidersDao
    abstract val savedMeasurementsDao: SavedMeasurementsDao
}