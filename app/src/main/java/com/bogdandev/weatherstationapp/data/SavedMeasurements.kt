package com.bogdandev.weatherstationapp.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class SavedMeasurements(
    @PrimaryKey @ColumnInfo(name = "timestamp") val timestamp: Long,
    @ColumnInfo(name = "temperature") val temperature: Double,
    @ColumnInfo(name = "pressure") val pressure: Double,
    @ColumnInfo(name = "humidity") val humidity: Double,
)