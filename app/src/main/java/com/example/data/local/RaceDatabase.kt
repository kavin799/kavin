package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RaceScoreEntity::class,
        GarageCarEntity::class,
        PlayerWalletEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RaceDatabase : RoomDatabase() {
    abstract fun raceDao(): RaceDao

    companion object {
        @Volatile
        private var instance: RaceDatabase? = null

        fun getInstance(context: Context): RaceDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RaceDatabase::class.java,
                    "apex_rush_db",
                ).build().also { instance = it }
            }
        }
    }
}
