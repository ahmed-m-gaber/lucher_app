package com.lucher.launcher.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.lucher.launcher.data.local.entity.HabitEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<HabitEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(habit: HabitEntity): Long

    @Update
    suspend fun update(habit: HabitEntity)

    @Delete
    suspend fun delete(habit: HabitEntity)

    @Query(
        """
        UPDATE habits
        SET streak = 0, previousStreak = 0, previousCompletedEpochDay = NULL
        WHERE lastCompletedEpochDay IS NOT NULL
          AND lastCompletedEpochDay < :yesterdayEpochDay
          AND streak > 0
        """
    )
    suspend fun resetBrokenStreaks(yesterdayEpochDay: Long)
}
