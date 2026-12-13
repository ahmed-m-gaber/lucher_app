package com.lucher.launcher.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.lucher.launcher.data.local.entity.AppCustomizationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AppCustomizationDao {
    @Query("SELECT * FROM app_customizations")
    fun observeAll(): Flow<List<AppCustomizationEntity>>

    @Query("SELECT * FROM app_customizations WHERE packageName = :packageName LIMIT 1")
    suspend fun getByPackage(packageName: String): AppCustomizationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(customization: AppCustomizationEntity)

    @Query("DELETE FROM app_customizations WHERE packageName = :packageName")
    suspend fun deleteByPackage(packageName: String)
}
