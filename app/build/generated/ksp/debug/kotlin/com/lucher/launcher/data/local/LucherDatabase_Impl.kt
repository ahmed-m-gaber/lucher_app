package com.lucher.launcher.`data`.local

import androidx.room.InvalidationTracker
import androidx.room.RoomOpenDelegate
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.room.util.TableInfo
import androidx.room.util.TableInfo.Companion.read
import androidx.room.util.dropFtsSyncTriggers
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import com.lucher.launcher.`data`.local.dao.AppCustomizationDao
import com.lucher.launcher.`data`.local.dao.AppCustomizationDao_Impl
import com.lucher.launcher.`data`.local.dao.HabitDao
import com.lucher.launcher.`data`.local.dao.HabitDao_Impl
import com.lucher.launcher.`data`.local.dao.NoteDao
import com.lucher.launcher.`data`.local.dao.NoteDao_Impl
import com.lucher.launcher.`data`.local.dao.TodoDao
import com.lucher.launcher.`data`.local.dao.TodoDao_Impl
import javax.`annotation`.processing.Generated
import kotlin.Lazy
import kotlin.String
import kotlin.Suppress
import kotlin.collections.List
import kotlin.collections.Map
import kotlin.collections.MutableList
import kotlin.collections.MutableMap
import kotlin.collections.MutableSet
import kotlin.collections.Set
import kotlin.collections.mutableListOf
import kotlin.collections.mutableMapOf
import kotlin.collections.mutableSetOf
import kotlin.reflect.KClass

@Generated(value = ["androidx.room.RoomProcessor"])
@Suppress(names = ["UNCHECKED_CAST", "DEPRECATION", "REDUNDANT_PROJECTION", "REMOVAL"])
public class LucherDatabase_Impl : LucherDatabase() {
  private val _todoDao: Lazy<TodoDao> = lazy {
    TodoDao_Impl(this)
  }

  private val _habitDao: Lazy<HabitDao> = lazy {
    HabitDao_Impl(this)
  }

  private val _noteDao: Lazy<NoteDao> = lazy {
    NoteDao_Impl(this)
  }

  private val _appCustomizationDao: Lazy<AppCustomizationDao> = lazy {
    AppCustomizationDao_Impl(this)
  }

  protected override fun createOpenDelegate(): RoomOpenDelegate {
    val _openDelegate: RoomOpenDelegate = object : RoomOpenDelegate(1, "81c9a9f5ece5079aaf62da83c08aa5eb", "5078b4fa07848df4be4d144d16f10f84") {
      public override fun createAllTables(connection: SQLiteConnection) {
        connection.execSQL("CREATE TABLE IF NOT EXISTS `todos` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `streak` INTEGER NOT NULL, `lastCompletedEpochDay` INTEGER, `previousStreak` INTEGER NOT NULL, `previousCompletedEpochDay` INTEGER, `createdAt` INTEGER NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `content` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)")
        connection.execSQL("CREATE TABLE IF NOT EXISTS `app_customizations` (`packageName` TEXT NOT NULL, `customName` TEXT, `isHidden` INTEGER NOT NULL, PRIMARY KEY(`packageName`))")
        connection.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        connection.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '81c9a9f5ece5079aaf62da83c08aa5eb')")
      }

      public override fun dropAllTables(connection: SQLiteConnection) {
        connection.execSQL("DROP TABLE IF EXISTS `todos`")
        connection.execSQL("DROP TABLE IF EXISTS `habits`")
        connection.execSQL("DROP TABLE IF EXISTS `notes`")
        connection.execSQL("DROP TABLE IF EXISTS `app_customizations`")
      }

      public override fun onCreate(connection: SQLiteConnection) {
      }

      public override fun onOpen(connection: SQLiteConnection) {
        internalInitInvalidationTracker(connection)
      }

      public override fun onPreMigrate(connection: SQLiteConnection) {
        dropFtsSyncTriggers(connection)
      }

      public override fun onPostMigrate(connection: SQLiteConnection) {
      }

      public override fun onValidateSchema(connection: SQLiteConnection): RoomOpenDelegate.ValidationResult {
        val _columnsTodos: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsTodos.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTodos.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTodos.put("isCompleted", TableInfo.Column("isCompleted", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsTodos.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysTodos: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesTodos: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoTodos: TableInfo = TableInfo("todos", _columnsTodos, _foreignKeysTodos, _indicesTodos)
        val _existingTodos: TableInfo = read(connection, "todos")
        if (!_infoTodos.equals(_existingTodos)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |todos(com.lucher.launcher.data.local.entity.TodoEntity).
              | Expected:
              |""".trimMargin() + _infoTodos + """
              |
              | Found:
              |""".trimMargin() + _existingTodos)
        }
        val _columnsHabits: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsHabits.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHabits.put("name", TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHabits.put("streak", TableInfo.Column("streak", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHabits.put("lastCompletedEpochDay", TableInfo.Column("lastCompletedEpochDay", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHabits.put("previousStreak", TableInfo.Column("previousStreak", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHabits.put("previousCompletedEpochDay", TableInfo.Column("previousCompletedEpochDay", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsHabits.put("createdAt", TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysHabits: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesHabits: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoHabits: TableInfo = TableInfo("habits", _columnsHabits, _foreignKeysHabits, _indicesHabits)
        val _existingHabits: TableInfo = read(connection, "habits")
        if (!_infoHabits.equals(_existingHabits)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |habits(com.lucher.launcher.data.local.entity.HabitEntity).
              | Expected:
              |""".trimMargin() + _infoHabits + """
              |
              | Found:
              |""".trimMargin() + _existingHabits)
        }
        val _columnsNotes: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsNotes.put("id", TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotes.put("title", TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotes.put("content", TableInfo.Column("content", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsNotes.put("updatedAt", TableInfo.Column("updatedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysNotes: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesNotes: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoNotes: TableInfo = TableInfo("notes", _columnsNotes, _foreignKeysNotes, _indicesNotes)
        val _existingNotes: TableInfo = read(connection, "notes")
        if (!_infoNotes.equals(_existingNotes)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |notes(com.lucher.launcher.data.local.entity.NoteEntity).
              | Expected:
              |""".trimMargin() + _infoNotes + """
              |
              | Found:
              |""".trimMargin() + _existingNotes)
        }
        val _columnsAppCustomizations: MutableMap<String, TableInfo.Column> = mutableMapOf()
        _columnsAppCustomizations.put("packageName", TableInfo.Column("packageName", "TEXT", true, 1, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppCustomizations.put("customName", TableInfo.Column("customName", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY))
        _columnsAppCustomizations.put("isHidden", TableInfo.Column("isHidden", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY))
        val _foreignKeysAppCustomizations: MutableSet<TableInfo.ForeignKey> = mutableSetOf()
        val _indicesAppCustomizations: MutableSet<TableInfo.Index> = mutableSetOf()
        val _infoAppCustomizations: TableInfo = TableInfo("app_customizations", _columnsAppCustomizations, _foreignKeysAppCustomizations, _indicesAppCustomizations)
        val _existingAppCustomizations: TableInfo = read(connection, "app_customizations")
        if (!_infoAppCustomizations.equals(_existingAppCustomizations)) {
          return RoomOpenDelegate.ValidationResult(false, """
              |app_customizations(com.lucher.launcher.data.local.entity.AppCustomizationEntity).
              | Expected:
              |""".trimMargin() + _infoAppCustomizations + """
              |
              | Found:
              |""".trimMargin() + _existingAppCustomizations)
        }
        return RoomOpenDelegate.ValidationResult(true, null)
      }
    }
    return _openDelegate
  }

  protected override fun createInvalidationTracker(): InvalidationTracker {
    val _shadowTablesMap: MutableMap<String, String> = mutableMapOf()
    val _viewTables: MutableMap<String, Set<String>> = mutableMapOf()
    return InvalidationTracker(this, _shadowTablesMap, _viewTables, "todos", "habits", "notes", "app_customizations")
  }

  public override fun clearAllTables() {
    super.performClear(false, "todos", "habits", "notes", "app_customizations")
  }

  protected override fun getRequiredTypeConverterClasses(): Map<KClass<*>, List<KClass<*>>> {
    val _typeConvertersMap: MutableMap<KClass<*>, List<KClass<*>>> = mutableMapOf()
    _typeConvertersMap.put(TodoDao::class, TodoDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(HabitDao::class, HabitDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(NoteDao::class, NoteDao_Impl.getRequiredConverters())
    _typeConvertersMap.put(AppCustomizationDao::class, AppCustomizationDao_Impl.getRequiredConverters())
    return _typeConvertersMap
  }

  public override fun getRequiredAutoMigrationSpecClasses(): Set<KClass<out AutoMigrationSpec>> {
    val _autoMigrationSpecsSet: MutableSet<KClass<out AutoMigrationSpec>> = mutableSetOf()
    return _autoMigrationSpecsSet
  }

  public override fun createAutoMigrations(autoMigrationSpecs: Map<KClass<out AutoMigrationSpec>, AutoMigrationSpec>): List<Migration> {
    val _autoMigrations: MutableList<Migration> = mutableListOf()
    return _autoMigrations
  }

  public override fun todoDao(): TodoDao = _todoDao.value

  public override fun habitDao(): HabitDao = _habitDao.value

  public override fun noteDao(): NoteDao = _noteDao.value

  public override fun appCustomizationDao(): AppCustomizationDao = _appCustomizationDao.value
}
