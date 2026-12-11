package com.example.data.model

data class CustomExpenseItem(
    val id: Long = 0L,
    val recordId: Long = 0L,
    val category: String,
    val amount: Long,
    val note: String = ""
)

data class MonthlyRecord(
    val id: Long = 0L,
    val docId: String = "",
    val month: Int,
    val year: Int,
    val salary: Long,
    val rent: Long,
    val messFood: Long,
    val sentHome: Long,
    val savings: Long,
    val investment: Long,
    val leftoverToSavings: Long = 0L,
    val otherExpenses: Long = 0L,
    val note: String = "",
    val customExpenses: List<CustomExpenseItem> = emptyList(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    /**
     * Effective other expenses: sum of itemized custom expenses when present, or the numeric field.
     */
    val effectiveOtherExpenses: Long
        get() = if (customExpenses.isNotEmpty()) {
            customExpenses.sumOf { it.amount }
        } else {
            otherExpenses
        }

    /**
     * Remaining balance before moving leftover into savings:
     * Salary - Rent - Mess - Sent Home - Savings - Investment - Other Expenses.
     */
    val remainingBeforeLeftover: Long
        get() = salary - rent - messFood - sentHome - savings - investment - effectiveOtherExpenses

    /**
     * Final unallocated remaining balance after moving leftover money into savings.
     */
    val remainingBalance: Long
        get() = remainingBeforeLeftover - leftoverToSavings

    /**
     * Total expenses excluding savings and investments.
     */
    val totalLivingExpenses: Long
        get() = rent + messFood + sentHome + effectiveOtherExpenses

    /**
     * Total savings for this month (planned savings + leftover moved to savings).
     */
    val totalSavings: Long
        get() = savings + leftoverToSavings

    /**
     * Total kept wealth for this month (total savings + investment).
     */
    val totalKept: Long
        get() = totalSavings + investment

    val hasDeficitWarning: Boolean
        get() = remainingBalance < 0L || remainingBeforeLeftover < 0L

    val sortKey: Int
        get() = year * 100 + month
}

data class PlanSettings(
    val monthlySalary: Long = 20_000L,
    val roomRent: Long = 3_000L,
    val messFood: Long = 4_000L,
    val sentHome: Long = 10_000L,
    val savings: Long = 2_000L,
    val investment: Long = 1_000L,
    val emergencyFundGoal: Long = 21_000L,
    val longTermGoal: Long = 2_000_000L
) {
    val plannedRemaining: Long
        get() = monthlySalary - roomRent - messFood - sentHome - savings - investment
}

data class GoalMilestone(
    val label: String,
    val targetAmount: Long,
    val isReached: Boolean
)

data class DashboardSummary(
    val totalSalary: Long = 0L,
    val totalRent: Long = 0L,
    val totalMessFood: Long = 0L,
    val totalSentHome: Long = 0L,
    val totalSavings: Long = 0L,
    val totalInvestment: Long = 0L,
    val totalOtherExpenses: Long = 0L,
    val totalKept: Long = 0L,
    val latestMonthRecord: MonthlyRecord? = null,
    val emergencyCurrent: Long = 0L,
    val emergencyGoal: Long = 21_000L,
    val emergencyRemaining: Long = 21_000L,
    val emergencyPercent: Double = 0.0,
    val longTermCurrent: Long = 0L,
    val longTermGoal: Long = 2_000_000L,
    val longTermPercent: Double = 0.0,
    val milestones: List<GoalMilestone> = emptyList()
)

data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val planSettings: PlanSettings,
    val records: List<MonthlyRecord>
)
