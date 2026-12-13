package com.lucher.launcher.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "app_customizations")
data class AppCustomizationEntity(
    @PrimaryKey val packageName: String,
    val customName: String? = null,
    val isHidden: Boolean = false
)
