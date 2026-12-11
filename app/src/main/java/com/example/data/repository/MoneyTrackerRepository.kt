package com.example.data.repository

import com.example.data.local.CustomExpenseEntity
import com.example.data.local.MoneyDao
import com.example.data.local.MonthlyRecordEntity
import com.example.data.local.MonthlyRecordWithExpenses
import com.example.data.local.PlanSettingsEntity
import com.example.data.model.BackupPayload
import com.example.data.model.CustomExpenseItem
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Abstract repository contract for টাকার হিসাব.
 *
 * Designed cleanly so Firebase Authentication and Cloud Firestore sync
 * (e.g., `FirebaseMoneyTrackerRepository`) can be plugged in later without
 * modifying the ViewModel or Compose UI layers.
 */
interface MoneyTrackerRepository {
    val monthlyRecords: Flow<List<MonthlyRecord>>
    val planSettings: Flow<PlanSettings>

    suspend fun ensureInitialized(): Result<Unit>
    suspend fun addMonthlyRecord(record: MonthlyRecord): Result<Long>
    suspend fun updateMonthlyRecord(record: MonthlyRecord): Result<Unit>
    suspend fun deleteMonthlyRecord(record: MonthlyRecord): Result<Unit>
    suspend fun savePlanSettings(settings: PlanSettings): Result<Unit>
    suspend fun exportBackupPayload(): BackupPayload
    suspend fun restoreBackupPayload(payload: BackupPayload): Result<Unit>
}

class DuplicateMonthException(val month: Int, val year: Int) : Exception(
    "Duplicate record for month=$month, year=$year"
)

class LocalMoneyTrackerRepository(
    private val dao: MoneyDao
) : MoneyTrackerRepository {

    override val monthlyRecords: Flow<List<MonthlyRecord>> =
        dao.observeAllRecordsWithExpenses().map { list ->
            list.map { it.toDomain() }
        }

    override val planSettings: Flow<PlanSettings> =
        dao.observePlanSettings().map { entity ->
            entity?.toDomain() ?: PlanSettings()
        }

    override suspend fun ensureInitialized(): Result<Unit> {
        val existingSettings = dao.getPlanSettingsOnce()
        if (existingSettings != null && existingSettings.seeded) {
            return Result.success(Unit)
        }
        val initialSettings = PlanSettingsEntity(
            id = 1,
            monthlySalary = 20_000L,
            roomRent = 3_000L,
            messFood = 4_000L,
            sentHome = 10_000L,
            savings = 2_000L,
            investment = 1_000L,
            emergencyFundGoal = 21_000L,
            longTermGoal = 2_000_000L,
            seeded = true
        )
        val now = System.currentTimeMillis()
        val seedRecords = listOf(
            MonthlyRecordEntity(
                month = 9,
                year = 2026,
                salary = 20_000L,
                rent = 3_000L,
                messFood = 4_000L,
                sentHome = 10_000L,
                savings = 2_000L,
                investment = 0L,
                leftoverToSavings = 0L,
                otherExpenses = 0L,
                note = "বিনিয়োগ করা হয়নি, শুধু সঞ্চয়",
                updatedAt = now - 3000L
            ) to emptyList<CustomExpenseEntity>(),
            MonthlyRecordEntity(
                month = 10,
                year = 2026,
                salary = 20_000L,
                rent = 3_000L,
                messFood = 4_000L,
                sentHome = 10_000L,
                savings = 2_000L,
                investment = 1_000L,
                leftoverToSavings = 0L,
                otherExpenses = 0L,
                note = "",
                updatedAt = now - 2000L
            ) to emptyList(),
            MonthlyRecordEntity(
                month = 11,
                year = 2026,
                salary = 20_000L,
                rent = 3_000L,
                messFood = 4_000L,
                sentHome = 10_000L,
                savings = 2_000L,
                investment = 1_000L,
                leftoverToSavings = 0L,
                otherExpenses = 0L,
                note = "",
                updatedAt = now - 1000L
            ) to emptyList(),
            MonthlyRecordEntity(
                month = 12,
                year = 2026,
                salary = 20_000L,
                rent = 3_000L,
                messFood = 4_000L,
                sentHome = 10_000L,
                savings = 2_000L,
                investment = 1_000L,
                leftoverToSavings = 0L,
                otherExpenses = 0L,
                note = "",
                updatedAt = now
            ) to emptyList()
        )
        dao.replaceAllData(initialSettings, seedRecords)
        return Result.success(Unit)
    }

    override suspend fun addMonthlyRecord(record: MonthlyRecord): Result<Long> {
        val existing = dao.findByMonthYear(record.month, record.year)
        if (existing != null) {
            return Result.failure(DuplicateMonthException(record.month, record.year))
        }
        val normalizedOther = if (record.customExpenses.isNotEmpty()) {
            record.customExpenses.sumOf { it.amount }
        } else {
            record.otherExpenses
        }
        val entity = record.copy(
            otherExpenses = normalizedOther,
            updatedAt = System.currentTimeMillis()
        ).toEntity()
        val expenseEntities = record.customExpenses.map { it.toEntity(0L) }
        return Result.success(dao.insertRecordWithExpenses(entity, expenseEntities))
    }

    override suspend fun updateMonthlyRecord(record: MonthlyRecord): Result<Unit> {
        val conflict = dao.findByMonthYear(record.month, record.year)
        if (conflict != null && conflict.id != record.id) {
            return Result.failure(DuplicateMonthException(record.month, record.year))
        }
        val normalizedOther = if (record.customExpenses.isNotEmpty()) {
            record.customExpenses.sumOf { it.amount }
        } else {
            record.otherExpenses
        }
        val entity = record.copy(
            otherExpenses = normalizedOther,
            updatedAt = System.currentTimeMillis()
        ).toEntity()
        val expenseEntities = record.customExpenses.map { it.toEntity(record.id) }
        dao.updateRecordWithExpenses(entity, expenseEntities)
        return Result.success(Unit)
    }

    override suspend fun deleteMonthlyRecord(record: MonthlyRecord): Result<Unit> {
        dao.deleteRecordById(record.id)
        return Result.success(Unit)
    }

    override suspend fun savePlanSettings(settings: PlanSettings): Result<Unit> {
        dao.upsertPlanSettings(
            PlanSettingsEntity(
                id = 1,
                monthlySalary = settings.monthlySalary,
                roomRent = settings.roomRent,
                messFood = settings.messFood,
                sentHome = settings.sentHome,
                savings = settings.savings,
                investment = settings.investment,
                emergencyFundGoal = settings.emergencyFundGoal,
                longTermGoal = settings.longTermGoal,
                seeded = true
            )
        )
        return Result.success(Unit)
    }

    override suspend fun exportBackupPayload(): BackupPayload {
        val settings = dao.getPlanSettingsOnce()?.toDomain() ?: PlanSettings()
        val records = dao.getAllRecordsWithExpensesOnce().map { it.toDomain() }
        return BackupPayload(
            version = 1,
            exportedAt = System.currentTimeMillis(),
            planSettings = settings,
            records = records
        )
    }

    override suspend fun restoreBackupPayload(payload: BackupPayload): Result<Unit> {
        val settingsEntity = PlanSettingsEntity(
            id = 1,
            monthlySalary = payload.planSettings.monthlySalary,
            roomRent = payload.planSettings.roomRent,
            messFood = payload.planSettings.messFood,
            sentHome = payload.planSettings.sentHome,
            savings = payload.planSettings.savings,
            investment = payload.planSettings.investment,
            emergencyFundGoal = payload.planSettings.emergencyFundGoal,
            longTermGoal = payload.planSettings.longTermGoal,
            seeded = true
        )
        // Deduplicate by (month, year) safely if backup contains duplicates
        val uniqueRecords = linkedMapOf<Pair<Int, Int>, MonthlyRecord>()
        for (record in payload.records) {
            uniqueRecords[record.month to record.year] = record
        }
        val pairs = uniqueRecords.values.map { record ->
            val expenses = if (record.customExpenses.isNotEmpty()) {
                record.customExpenses
            } else if (record.otherExpenses > 0L) {
                listOf(
                    CustomExpenseItem(
                        category = "অন্যান্য",
                        amount = record.otherExpenses,
                        note = ""
                    )
                )
            } else {
                emptyList()
            }
            val effectiveOther = expenses.sumOf { it.amount }
            record.copy(otherExpenses = effectiveOther).toEntity() to
                expenses.map { it.toEntity(0L) }
        }
        dao.replaceAllData(settingsEntity, pairs)
        return Result.success(Unit)
    }

    private fun MonthlyRecordWithExpenses.toDomain(): MonthlyRecord = MonthlyRecord(
        id = record.id,
        month = record.month,
        year = record.year,
        salary = record.salary,
        rent = record.rent,
        messFood = record.messFood,
        sentHome = record.sentHome,
        savings = record.savings,
        investment = record.investment,
        leftoverToSavings = record.leftoverToSavings,
        otherExpenses = record.otherExpenses,
        note = record.note,
        customExpenses = expenses.map {
            CustomExpenseItem(
                id = it.id,
                recordId = it.recordId,
                category = it.category,
                amount = it.amount,
                note = it.note
            )
        },
        updatedAt = record.updatedAt
    )

    private fun MonthlyRecord.toEntity(): MonthlyRecordEntity = MonthlyRecordEntity(
        id = id,
        month = month,
        year = year,
        salary = salary,
        rent = rent,
        messFood = messFood,
        sentHome = sentHome,
        savings = savings,
        investment = investment,
        leftoverToSavings = leftoverToSavings,
        otherExpenses = otherExpenses,
        note = note,
        updatedAt = updatedAt
    )

    private fun CustomExpenseItem.toEntity(parentId: Long): CustomExpenseEntity =
        CustomExpenseEntity(
            id = 0L,
            recordId = parentId,
            category = category,
            amount = amount,
            note = note
        )

    private fun PlanSettingsEntity.toDomain(): PlanSettings = PlanSettings(
        monthlySalary = monthlySalary,
        roomRent = roomRent,
        messFood = messFood,
        sentHome = sentHome,
        savings = savings,
        investment = investment,
        emergencyFundGoal = emergencyFundGoal,
        longTermGoal = longTermGoal
    )
}
