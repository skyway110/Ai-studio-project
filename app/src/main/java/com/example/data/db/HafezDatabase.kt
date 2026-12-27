package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [SavedFortuneEntity::class, FavoritePoemEntity::class],
    version = 1,
    exportSchema = false
)
abstract class HafezDatabase : RoomDatabase() {
    abstract fun hafezDao(): HafezDao

    companion object {
        @Volatile
        private var INSTANCE: HafezDatabase? = null

        fun getInstance(context: Context): HafezDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HafezDatabase::class.java,
                    "fal_e_hafez.db"
                ).build().also { INSTANCE = it }
            }
    }
}
