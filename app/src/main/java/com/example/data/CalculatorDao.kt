package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface CalculatorDao {
    @Query("SELECT * FROM calculation_history ORDER BY isPinned DESC, timestamp DESC LIMIT 250")
    fun observeHistory(): Flow<List<CalculationHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: CalculationHistoryEntity)

    @Query("UPDATE calculation_history SET isPinned = :pinned WHERE id = :id")
    suspend fun setPinned(id: Long, pinned: Boolean)

    @Query("DELETE FROM calculation_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM calculation_history WHERE isPinned = 0")
    suspend fun clearUnpinnedHistory()

    @Query("DELETE FROM calculation_history")
    suspend fun clearAllHistory()

    @Query("SELECT * FROM user_variables ORDER BY name ASC")
    fun observeVariables(): Flow<List<UserVariableEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVariable(variable: UserVariableEntity)

    @Query("DELETE FROM user_variables WHERE name = :name")
    suspend fun deleteVariable(name: String)
}
