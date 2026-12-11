package com.example.data.local

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(
    tableName = "monthly_records",
    indices = [Index(value = ["month", "year"], unique = true)]
)
data class MonthlyRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val month: Int,
    val year: Int,
    val salary: Long,
    val rent: Long,
    val messFood: Long,
    val sentHome: Long,
    val savings: Long,
    val investment: Long,
    val leftoverToSavings: Long,
    val otherExpenses: Long,
    val note: String,
    val updatedAt: Long
)

@Entity(
    tableName = "custom_expenses",
    foreignKeys = [
        ForeignKey(
            entity = MonthlyRecordEntity::class,
            parentColumns = ["id"],
            childColumns = ["recordId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["recordId"])]
)
data class CustomExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recordId: Long,
    val category: String,
    val amount: Long,
    val note: String
)

data class MonthlyRecordWithExpenses(
    @Embedded val record: MonthlyRecordEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "recordId"
    )
    val expenses: List<CustomExpenseEntity>
)

@Entity(tableName = "plan_settings")
data class PlanSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val monthlySalary: Long = 20_000L,
    val roomRent: Long = 3_000L,
    val messFood: Long = 4_000L,
    val sentHome: Long = 10_000L,
    val savings: Long = 2_000L,
    val investment: Long = 1_000L,
    val emergencyFundGoal: Long = 21_000L,
    val longTermGoal: Long = 2_000_000L,
    val seeded: Boolean = false
)
