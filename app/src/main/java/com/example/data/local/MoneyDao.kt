package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MoneyDao {

    @Transaction
    @Query("SELECT * FROM monthly_records ORDER BY year DESC, month DESC")
    fun observeAllRecordsWithExpenses(): Flow<List<MonthlyRecordWithExpenses>>

    @Transaction
    @Query("SELECT * FROM monthly_records ORDER BY year DESC, month DESC")
    suspend fun getAllRecordsWithExpensesOnce(): List<MonthlyRecordWithExpenses>

    @Query("SELECT * FROM monthly_records WHERE month = :month AND year = :year LIMIT 1")
    suspend fun findByMonthYear(month: Int, year: Int): MonthlyRecordEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertRecord(record: MonthlyRecordEntity): Long

    @Update
    suspend fun updateRecord(record: MonthlyRecordEntity)

    @Query("DELETE FROM monthly_records WHERE id = :id")
    suspend fun deleteRecordById(id: Long)

    @Query("DELETE FROM monthly_records")
    suspend fun deleteAllRecords()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomExpenses(expenses: List<CustomExpenseEntity>)

    @Query("DELETE FROM custom_expenses WHERE recordId = :recordId")
    suspend fun deleteCustomExpensesForRecord(recordId: Long)

    @Transaction
    suspend fun insertRecordWithExpenses(
        record: MonthlyRecordEntity,
        expenses: List<CustomExpenseEntity>
    ): Long {
        val newId = insertRecord(record)
        if (expenses.isNotEmpty()) {
            insertCustomExpenses(expenses.map { it.copy(id = 0L, recordId = newId) })
        }
        return newId
    }

    @Transaction
    suspend fun updateRecordWithExpenses(
        record: MonthlyRecordEntity,
        expenses: List<CustomExpenseEntity>
    ) {
        updateRecord(record)
        deleteCustomExpensesForRecord(record.id)
        if (expenses.isNotEmpty()) {
            insertCustomExpenses(expenses.map { it.copy(id = 0L, recordId = record.id) })
        }
    }

    @Query("SELECT * FROM plan_settings WHERE id = 1 LIMIT 1")
    fun observePlanSettings(): Flow<PlanSettingsEntity?>

    @Query("SELECT * FROM plan_settings WHERE id = 1 LIMIT 1")
    suspend fun getPlanSettingsOnce(): PlanSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlanSettings(settings: PlanSettingsEntity)

    @Transaction
    suspend fun replaceAllData(
        settings: PlanSettingsEntity,
        recordsWithExpenses: List<Pair<MonthlyRecordEntity, List<CustomExpenseEntity>>>
    ) {
        deleteAllRecords()
        upsertPlanSettings(settings.copy(id = 1, seeded = true))
        for ((record, expenses) in recordsWithExpenses) {
            val insertedId = insertRecord(record.copy(id = 0L))
            if (expenses.isNotEmpty()) {
                insertCustomExpenses(expenses.map { it.copy(id = 0L, recordId = insertedId) })
            }
        }
    }
}
