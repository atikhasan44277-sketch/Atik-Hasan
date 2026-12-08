package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [FlooringEstimateEntity::class, RequestBagItemEntity::class],
  version = 2,
  exportSchema = false,
)
abstract class TtsDatabase : RoomDatabase() {
  abstract fun flooringEstimateDao(): FlooringEstimateDao

  abstract fun requestBagDao(): RequestBagDao

  companion object {
    @Volatile private var instance: TtsDatabase? = null

    fun getInstance(context: Context): TtsDatabase {
      return instance
        ?: synchronized(this) {
          instance
            ?: Room.databaseBuilder(
                context.applicationContext,
                TtsDatabase::class.java,
                "tts_ksa.db",
              )
              .fallbackToDestructiveMigration(dropAllTables = true)
              .build()
              .also { instance = it }
        }
    }
  }
}
