package com.example.data

import kotlinx.coroutines.flow.Flow

class CalculatorRepository(private val dao: CalculatorDao) {
    val history: Flow<List<CalculationHistoryEntity>> = dao.observeHistory()
    val variables: Flow<List<UserVariableEntity>> = dao.observeVariables()

    suspend fun saveCalculation(
        mode: String,
        expression: String,
        result: String,
        numericValue: Double? = null,
    ) {
        dao.insertHistory(
            CalculationHistoryEntity(
                mode = mode,
                expression = expression,
                result = result,
                numericValue = numericValue,
            )
        )
    }

    suspend fun togglePin(id: Long, currentlyPinned: Boolean) {
        dao.setPinned(id, !currentlyPinned)
    }

    suspend fun deleteHistoryItem(id: Long) {
        dao.deleteHistoryById(id)
    }

    suspend fun clearUnpinnedHistory() {
        dao.clearUnpinnedHistory()
    }

    suspend fun clearAllHistory() {
        dao.clearAllHistory()
    }

    suspend fun saveVariable(name: String, value: Double, note: String = "") {
        dao.upsertVariable(
            UserVariableEntity(
                name = name.trim(),
                value = value,
                note = note.trim(),
            )
        )
    }

    suspend fun deleteVariable(name: String) {
        dao.deleteVariable(name)
    }
}
