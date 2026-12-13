package com.lucher.launcher.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.lucher.launcher.`data`.local.entity.HabitEntity
import javax.`annotation`.processing.Generated
import kotlin.Int
import kotlin.Long
import kotlin.String
import kotlin.Suppress
import kotlin.Unit
import kotlin.collections.List
import kotlin.collections.MutableList
import kotlin.collections.mutableListOf
import kotlin.reflect.KClass
import kotlinx.coroutines.flow.Flow

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class HabitDao_Impl(
  __db: RoomDatabase,
) : HabitDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfHabitEntity: EntityInsertAdapter<HabitEntity>

  private val __deleteAdapterOfHabitEntity: EntityDeleteOrUpdateAdapter<HabitEntity>

  private val __updateAdapterOfHabitEntity: EntityDeleteOrUpdateAdapter<HabitEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfHabitEntity = object : EntityInsertAdapter<HabitEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `habits` (`id`,`name`,`streak`,`lastCompletedEpochDay`,`previousStreak`,`previousCompletedEpochDay`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: HabitEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindLong(3, entity.streak.toLong())
        val _tmpLastCompletedEpochDay: Long? = entity.lastCompletedEpochDay
        if (_tmpLastCompletedEpochDay == null) {
          statement.bindNull(4)
        } else {
          statement.bindLong(4, _tmpLastCompletedEpochDay)
        }
        statement.bindLong(5, entity.previousStreak.toLong())
        val _tmpPreviousCompletedEpochDay: Long? = entity.previousCompletedEpochDay
        if (_tmpPreviousCompletedEpochDay == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpPreviousCompletedEpochDay)
        }
        statement.bindLong(7, entity.createdAt)
      }
    }
    this.__deleteAdapterOfHabitEntity = object : EntityDeleteOrUpdateAdapter<HabitEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `habits` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: HabitEntity) {
        statement.bindLong(1, entity.id)
      }
    }
    this.__updateAdapterOfHabitEntity = object : EntityDeleteOrUpdateAdapter<HabitEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `habits` SET `id` = ?,`name` = ?,`streak` = ?,`lastCompletedEpochDay` = ?,`previousStreak` = ?,`previousCompletedEpochDay` = ?,`createdAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: HabitEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.name)
        statement.bindLong(3, entity.streak.toLong())
        val _tmpLastCompletedEpochDay: Long? = entity.lastCompletedEpochDay
        if (_tmpLastCompletedEpochDay == null) {
          statement.bindNull(4)
        } else {
          statement.bindLong(4, _tmpLastCompletedEpochDay)
        }
        statement.bindLong(5, entity.previousStreak.toLong())
        val _tmpPreviousCompletedEpochDay: Long? = entity.previousCompletedEpochDay
        if (_tmpPreviousCompletedEpochDay == null) {
          statement.bindNull(6)
        } else {
          statement.bindLong(6, _tmpPreviousCompletedEpochDay)
        }
        statement.bindLong(7, entity.createdAt)
        statement.bindLong(8, entity.id)
      }
    }
  }

  public override suspend fun insert(habit: HabitEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfHabitEntity.insertAndReturnId(_connection, habit)
    _result
  }

  public override suspend fun delete(habit: HabitEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfHabitEntity.handle(_connection, habit)
  }

  public override suspend fun update(habit: HabitEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfHabitEntity.handle(_connection, habit)
  }

  public override fun observeAll(): Flow<List<HabitEntity>> {
    val _sql: String = "SELECT * FROM habits ORDER BY createdAt ASC"
    return createFlow(__db, false, arrayOf("habits")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfName: Int = getColumnIndexOrThrow(_stmt, "name")
        val _columnIndexOfStreak: Int = getColumnIndexOrThrow(_stmt, "streak")
        val _columnIndexOfLastCompletedEpochDay: Int = getColumnIndexOrThrow(_stmt, "lastCompletedEpochDay")
        val _columnIndexOfPreviousStreak: Int = getColumnIndexOrThrow(_stmt, "previousStreak")
        val _columnIndexOfPreviousCompletedEpochDay: Int = getColumnIndexOrThrow(_stmt, "previousCompletedEpochDay")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<HabitEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: HabitEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpName: String
          _tmpName = _stmt.getText(_columnIndexOfName)
          val _tmpStreak: Int
          _tmpStreak = _stmt.getLong(_columnIndexOfStreak).toInt()
          val _tmpLastCompletedEpochDay: Long?
          if (_stmt.isNull(_columnIndexOfLastCompletedEpochDay)) {
            _tmpLastCompletedEpochDay = null
          } else {
            _tmpLastCompletedEpochDay = _stmt.getLong(_columnIndexOfLastCompletedEpochDay)
          }
          val _tmpPreviousStreak: Int
          _tmpPreviousStreak = _stmt.getLong(_columnIndexOfPreviousStreak).toInt()
          val _tmpPreviousCompletedEpochDay: Long?
          if (_stmt.isNull(_columnIndexOfPreviousCompletedEpochDay)) {
            _tmpPreviousCompletedEpochDay = null
          } else {
            _tmpPreviousCompletedEpochDay = _stmt.getLong(_columnIndexOfPreviousCompletedEpochDay)
          }
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = HabitEntity(_tmpId,_tmpName,_tmpStreak,_tmpLastCompletedEpochDay,_tmpPreviousStreak,_tmpPreviousCompletedEpochDay,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun resetBrokenStreaks(yesterdayEpochDay: Long) {
    val _sql: String = """
        |
        |        UPDATE habits
        |        SET streak = 0, previousStreak = 0, previousCompletedEpochDay = NULL
        |        WHERE lastCompletedEpochDay IS NOT NULL
        |          AND lastCompletedEpochDay < ?
        |          AND streak > 0
        |        
        """.trimMargin()
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindLong(_argIndex, yesterdayEpochDay)
        _stmt.step()
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
