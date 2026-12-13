package com.lucher.launcher.`data`.local.dao

import androidx.room.EntityDeleteOrUpdateAdapter
import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.lucher.launcher.`data`.local.entity.TodoEntity
import javax.`annotation`.processing.Generated
import kotlin.Boolean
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
public class TodoDao_Impl(
  __db: RoomDatabase,
) : TodoDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfTodoEntity: EntityInsertAdapter<TodoEntity>

  private val __deleteAdapterOfTodoEntity: EntityDeleteOrUpdateAdapter<TodoEntity>

  private val __updateAdapterOfTodoEntity: EntityDeleteOrUpdateAdapter<TodoEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfTodoEntity = object : EntityInsertAdapter<TodoEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `todos` (`id`,`title`,`isCompleted`,`createdAt`) VALUES (nullif(?, 0),?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: TodoEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.title)
        val _tmp: Int = if (entity.isCompleted) 1 else 0
        statement.bindLong(3, _tmp.toLong())
        statement.bindLong(4, entity.createdAt)
      }
    }
    this.__deleteAdapterOfTodoEntity = object : EntityDeleteOrUpdateAdapter<TodoEntity>() {
      protected override fun createQuery(): String = "DELETE FROM `todos` WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: TodoEntity) {
        statement.bindLong(1, entity.id)
      }
    }
    this.__updateAdapterOfTodoEntity = object : EntityDeleteOrUpdateAdapter<TodoEntity>() {
      protected override fun createQuery(): String = "UPDATE OR ABORT `todos` SET `id` = ?,`title` = ?,`isCompleted` = ?,`createdAt` = ? WHERE `id` = ?"

      protected override fun bind(statement: SQLiteStatement, entity: TodoEntity) {
        statement.bindLong(1, entity.id)
        statement.bindText(2, entity.title)
        val _tmp: Int = if (entity.isCompleted) 1 else 0
        statement.bindLong(3, _tmp.toLong())
        statement.bindLong(4, entity.createdAt)
        statement.bindLong(5, entity.id)
      }
    }
  }

  public override suspend fun insert(todo: TodoEntity): Long = performSuspending(__db, false, true) { _connection ->
    val _result: Long = __insertAdapterOfTodoEntity.insertAndReturnId(_connection, todo)
    _result
  }

  public override suspend fun delete(todo: TodoEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __deleteAdapterOfTodoEntity.handle(_connection, todo)
  }

  public override suspend fun update(todo: TodoEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __updateAdapterOfTodoEntity.handle(_connection, todo)
  }

  public override fun observeAll(): Flow<List<TodoEntity>> {
    val _sql: String = "SELECT * FROM todos ORDER BY isCompleted ASC, createdAt DESC"
    return createFlow(__db, false, arrayOf("todos")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfId: Int = getColumnIndexOrThrow(_stmt, "id")
        val _columnIndexOfTitle: Int = getColumnIndexOrThrow(_stmt, "title")
        val _columnIndexOfIsCompleted: Int = getColumnIndexOrThrow(_stmt, "isCompleted")
        val _columnIndexOfCreatedAt: Int = getColumnIndexOrThrow(_stmt, "createdAt")
        val _result: MutableList<TodoEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: TodoEntity
          val _tmpId: Long
          _tmpId = _stmt.getLong(_columnIndexOfId)
          val _tmpTitle: String
          _tmpTitle = _stmt.getText(_columnIndexOfTitle)
          val _tmpIsCompleted: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsCompleted).toInt()
          _tmpIsCompleted = _tmp != 0
          val _tmpCreatedAt: Long
          _tmpCreatedAt = _stmt.getLong(_columnIndexOfCreatedAt)
          _item = TodoEntity(_tmpId,_tmpTitle,_tmpIsCompleted,_tmpCreatedAt)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public companion object {
    public fun getRequiredConverters(): List<KClass<*>> = emptyList()
  }
}
