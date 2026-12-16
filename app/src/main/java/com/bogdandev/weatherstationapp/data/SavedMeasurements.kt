package com.bogdandev.weatherstationapp.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity
data class SavedMeasurements(
    @PrimaryKey @ColumnInfo(name = "datetime") val datetime: Long,
    @ColumnInfo(name = "temperature") val temperature: Float,
    @ColumnInfo(name = "pressure") val pressure: Float,
    @ColumnInfo(name = "humidity") val humidity: Float,
)