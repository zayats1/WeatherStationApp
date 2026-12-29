package com.bogdandev.weatherstationapp.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy.Companion.REPLACE
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SavedMeasurementsDao {
    @Query(
        """SELECT timestamp, temperature, pressure, humidity 
            FROM SavedMeasurements 
            WHERE timestamp BETWEEN :timeFrom AND :timeTo
            ORDER BY timestamp ASC 
        """
    )
    fun getMeasurementsInTime(timeFrom: Long, timeTo: Long): Flow<List<SavedMeasurements>>

    @Insert(onConflict = REPLACE)
    fun insertAll(vararg measurements: SavedMeasurements)

    @Query(
        """DELETE FROM SavedMeasurements
           WHERE timestamp BETWEEN :timeFrom AND :timeTo
        """
    )
    fun deleteMeasurements( timeFrom: Long, timeTo: Long)

    @Query("""
        SELECT * FROM SavedMeasurements
        ORDER BY timestamp DESC
        LIMIT :amount
    """)
    suspend fun getLatestMeasurements(amount:Int): List<SavedMeasurements>
}

