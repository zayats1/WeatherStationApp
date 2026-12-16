package com.bogdandev.weatherstationapp.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy.Companion.REPLACE
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedMeasurementsDao {
    @Query(
        """SELECT datetime, temperature, pressure, humidity 
            FROM SavedMeasurements 
            WHERE datetime BETWEEN :timeFrom AND :timeTo
            ORDER BY datetime ASC 
            """
    )
    fun getMeasurementsInTime(timeFrom: Long , timeTo: Long): Flow<List<SavedMeasurements>>

    @Insert(onConflict = REPLACE)
    fun insertAll(vararg measurements: SavedMeasurements)

    @Delete
    fun delete(measurements: SavedMeasurements)
}

