package com.lucher.launcher.`data`.local.dao

import androidx.room.EntityInsertAdapter
import androidx.room.RoomDatabase
import androidx.room.coroutines.createFlow
import androidx.room.util.getColumnIndexOrThrow
import androidx.room.util.performSuspending
import androidx.sqlite.SQLiteStatement
import com.lucher.launcher.`data`.local.entity.AppCustomizationEntity
import javax.`annotation`.processing.Generated
import kotlin.Boolean
import kotlin.Int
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
public class AppCustomizationDao_Impl(
  __db: RoomDatabase,
) : AppCustomizationDao {
  private val __db: RoomDatabase

  private val __insertAdapterOfAppCustomizationEntity: EntityInsertAdapter<AppCustomizationEntity>
  init {
    this.__db = __db
    this.__insertAdapterOfAppCustomizationEntity = object : EntityInsertAdapter<AppCustomizationEntity>() {
      protected override fun createQuery(): String = "INSERT OR REPLACE INTO `app_customizations` (`packageName`,`customName`,`isHidden`) VALUES (?,?,?)"

      protected override fun bind(statement: SQLiteStatement, entity: AppCustomizationEntity) {
        statement.bindText(1, entity.packageName)
        val _tmpCustomName: String? = entity.customName
        if (_tmpCustomName == null) {
          statement.bindNull(2)
        } else {
          statement.bindText(2, _tmpCustomName)
        }
        val _tmp: Int = if (entity.isHidden) 1 else 0
        statement.bindLong(3, _tmp.toLong())
      }
    }
  }

  public override suspend fun upsert(customization: AppCustomizationEntity): Unit = performSuspending(__db, false, true) { _connection ->
    __insertAdapterOfAppCustomizationEntity.insert(_connection, customization)
  }

  public override fun observeAll(): Flow<List<AppCustomizationEntity>> {
    val _sql: String = "SELECT * FROM app_customizations"
    return createFlow(__db, false, arrayOf("app_customizations")) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfCustomName: Int = getColumnIndexOrThrow(_stmt, "customName")
        val _columnIndexOfIsHidden: Int = getColumnIndexOrThrow(_stmt, "isHidden")
        val _result: MutableList<AppCustomizationEntity> = mutableListOf()
        while (_stmt.step()) {
          val _item: AppCustomizationEntity
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpCustomName: String?
          if (_stmt.isNull(_columnIndexOfCustomName)) {
            _tmpCustomName = null
          } else {
            _tmpCustomName = _stmt.getText(_columnIndexOfCustomName)
          }
          val _tmpIsHidden: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsHidden).toInt()
          _tmpIsHidden = _tmp != 0
          _item = AppCustomizationEntity(_tmpPackageName,_tmpCustomName,_tmpIsHidden)
          _result.add(_item)
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun getByPackage(packageName: String): AppCustomizationEntity? {
    val _sql: String = "SELECT * FROM app_customizations WHERE packageName = ? LIMIT 1"
    return performSuspending(__db, true, false) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, packageName)
        val _columnIndexOfPackageName: Int = getColumnIndexOrThrow(_stmt, "packageName")
        val _columnIndexOfCustomName: Int = getColumnIndexOrThrow(_stmt, "customName")
        val _columnIndexOfIsHidden: Int = getColumnIndexOrThrow(_stmt, "isHidden")
        val _result: AppCustomizationEntity?
        if (_stmt.step()) {
          val _tmpPackageName: String
          _tmpPackageName = _stmt.getText(_columnIndexOfPackageName)
          val _tmpCustomName: String?
          if (_stmt.isNull(_columnIndexOfCustomName)) {
            _tmpCustomName = null
          } else {
            _tmpCustomName = _stmt.getText(_columnIndexOfCustomName)
          }
          val _tmpIsHidden: Boolean
          val _tmp: Int
          _tmp = _stmt.getLong(_columnIndexOfIsHidden).toInt()
          _tmpIsHidden = _tmp != 0
          _result = AppCustomizationEntity(_tmpPackageName,_tmpCustomName,_tmpIsHidden)
        } else {
          _result = null
        }
        _result
      } finally {
        _stmt.close()
      }
    }
  }

  public override suspend fun deleteByPackage(packageName: String) {
    val _sql: String = "DELETE FROM app_customizations WHERE packageName = ?"
    return performSuspending(__db, false, true) { _connection ->
      val _stmt: SQLiteStatement = _connection.prepare(_sql)
      try {
        var _argIndex: Int = 1
        _stmt.bindText(_argIndex, packageName)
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
