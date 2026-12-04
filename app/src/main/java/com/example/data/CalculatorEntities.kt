package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "calculation_history")
data class CalculationHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val mode: String,
    val expression: String,
    val result: String,
    val numericValue: Double? = null,
    val isPinned: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "user_variables")
data class UserVariableEntity(
    @PrimaryKey val name: String,
    val value: Double,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis(),
)
