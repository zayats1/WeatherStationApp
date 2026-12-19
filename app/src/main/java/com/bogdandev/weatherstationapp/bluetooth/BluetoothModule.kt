package com.bogdandev.weatherstationapp.bluetooth

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class) // will be created automatically
object BluetoothModule {
   @Provides
   @Singleton
   fun provideBluetoothController(@ApplicationContext context: Context) : BluetoothController {
       return AndroidBluetoothController(context)
   }
}
