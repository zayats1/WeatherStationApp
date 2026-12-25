package com.bogdandev.weatherstationapp.data

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class) // will be created automatically
object DatabaseModule {
    @Provides
    @Singleton
    fun provideDB(
        @ApplicationContext context: Context
    ): WeatherStationDB = DBBuilder.getInstance(context)

    @Provides
    @Singleton
    fun provideSavedProvidersDao(db: WeatherStationDB): SavedProvidersDao = db.savedProvidersDao

    @Provides
    @Singleton
    fun provideSavedMeasurementsDao(db: WeatherStationDB): SavedMeasurementsDao = db.savedMeasurementsDao
}