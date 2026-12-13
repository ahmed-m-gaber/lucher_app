package com.lucher.launcher.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.lucher.launcher.data.local.dao.AppCustomizationDao
import com.lucher.launcher.data.local.dao.HabitDao
import com.lucher.launcher.data.local.dao.NoteDao
import com.lucher.launcher.data.local.dao.TodoDao
import com.lucher.launcher.data.local.entity.AppCustomizationEntity
import com.lucher.launcher.data.local.entity.HabitEntity
import com.lucher.launcher.data.local.entity.NoteEntity
import com.lucher.launcher.data.local.entity.TodoEntity

@Database(
    entities = [
        TodoEntity::class,
        HabitEntity::class,
        NoteEntity::class,
        AppCustomizationEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class LucherDatabase : RoomDatabase() {
    abstract fun todoDao(): TodoDao
    abstract fun habitDao(): HabitDao
    abstract fun noteDao(): NoteDao
    abstract fun appCustomizationDao(): AppCustomizationDao

    companion object {
        @Volatile
        private var INSTANCE: LucherDatabase? = null

        fun getInstance(context: Context): LucherDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LucherDatabase::class.java,
                    "lucher_launcher.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
