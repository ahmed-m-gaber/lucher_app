package com.lucher.launcher.data.repository

import com.lucher.launcher.data.local.dao.HabitDao
import com.lucher.launcher.data.local.dao.NoteDao
import com.lucher.launcher.data.local.dao.TodoDao
import com.lucher.launcher.data.local.entity.HabitEntity
import com.lucher.launcher.data.local.entity.NoteEntity
import com.lucher.launcher.data.local.entity.TodoEntity
import kotlinx.coroutines.flow.Flow

class ProductivityRepository(
    private val todoDao: TodoDao,
    private val habitDao: HabitDao,
    private val noteDao: NoteDao
) {
    val todosFlow: Flow<List<TodoEntity>> = todoDao.observeAll()
    val habitsFlow: Flow<List<HabitEntity>> = habitDao.observeAll()
    val notesFlow: Flow<List<NoteEntity>> = noteDao.observeAll()

    suspend fun addTodo(title: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        todoDao.insert(TodoEntity(title = trimmed))
    }

    suspend fun toggleTodo(todo: TodoEntity) {
        todoDao.update(todo.copy(isCompleted = !todo.isCompleted))
    }

    suspend fun deleteTodo(todo: TodoEntity) {
        todoDao.delete(todo)
    }

    suspend fun addHabit(name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        habitDao.insert(HabitEntity(name = trimmed))
    }

    suspend fun toggleHabitForDay(habit: HabitEntity, todayEpochDay: Long) {
        val updated = if (habit.lastCompletedEpochDay == todayEpochDay) {
            val restoredStreak = if (habit.previousCompletedEpochDay == todayEpochDay - 1L) {
                habit.previousStreak
            } else {
                0
            }
            habit.copy(
                streak = restoredStreak,
                lastCompletedEpochDay = habit.previousCompletedEpochDay,
                previousStreak = 0,
                previousCompletedEpochDay = null
            )
        } else {
            val baseStreak = if (habit.lastCompletedEpochDay == todayEpochDay - 1L) {
                habit.streak
            } else {
                0
            }
            habit.copy(
                streak = baseStreak + 1,
                lastCompletedEpochDay = todayEpochDay,
                previousStreak = baseStreak,
                previousCompletedEpochDay = habit.lastCompletedEpochDay
            )
        }
        habitDao.update(updated)
    }

    suspend fun deleteHabit(habit: HabitEntity) {
        habitDao.delete(habit)
    }

    suspend fun syncHabitsForNewDay(todayEpochDay: Long) {
        habitDao.resetBrokenStreaks(yesterdayEpochDay = todayEpochDay - 1L)
    }

    suspend fun createNote(title: String = "", content: String = ""): Long {
        return noteDao.insert(
            NoteEntity(
                title = title,
                content = content,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveNote(noteId: Long, title: String, content: String) {
        val existing = noteDao.getById(noteId) ?: return
        if (existing.title == title && existing.content == content) return
        noteDao.update(
            existing.copy(
                title = title,
                content = content,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteNote(note: NoteEntity) {
        noteDao.delete(note)
    }

    suspend fun deleteNoteById(noteId: Long) {
        noteDao.deleteById(noteId)
    }
}
