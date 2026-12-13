package com.lucher.launcher.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val streak: Int = 0,
    val lastCompletedEpochDay: Long? = null,
    val previousStreak: Int = 0,
    val previousCompletedEpochDay: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
) {
    fun isCompletedOn(epochDay: Long): Boolean = lastCompletedEpochDay == epochDay

    fun activeStreakOn(epochDay: Long): Int = when (lastCompletedEpochDay) {
        epochDay, epochDay - 1L -> streak
        else -> 0
    }
}
