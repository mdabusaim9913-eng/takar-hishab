package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.BackupPayload
import com.example.data.model.CustomExpenseItem
import com.example.data.model.DashboardSummary
import com.example.data.model.GoalMilestone
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import com.example.data.repository.DuplicateMonthException
import com.example.data.repository.LocalMoneyTrackerRepository
import com.example.data.repository.MoneyTrackerRepository
import com.example.util.BackupExportManager
import com.example.util.BengaliFormat
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class AppTab {
    DASHBOARD,
    RECORDS,
    ANALYTICS,
    AI_COACH,
    SETTINGS
}

data class MoneyTrackerUiState(
    val isLoading: Boolean = true,
    val records: List<MonthlyRecord> = emptyList(),
    val planSettings: PlanSettings = PlanSettings(),
    val summary: DashboardSummary = DashboardSummary(),
    val selectedTab: AppTab = AppTab.DASHBOARD
)

class MoneyTrackerViewModel(application: Application) : AndroidViewModel(application) {

    // Repository abstraction ready to swap in Firebase Auth + Firestore implementation later
    private val repository: MoneyTrackerRepository = LocalMoneyTrackerRepository(
        AppDatabase.getInstance(application).moneyDao()
    )

    private val selectedTabFlow = MutableStateFlow(AppTab.DASHBOARD)
    private val initializedFlow = MutableStateFlow(false)

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    val uiState: StateFlow<MoneyTrackerUiState> = combine(
        repository.monthlyRecords,
        repository.planSettings,
        selectedTabFlow,
        initializedFlow
    ) { records, settings, tab, initialized ->
        val sortedDesc = records.sortedByDescending { it.sortKey }
        MoneyTrackerUiState(
            isLoading = !initialized,
            records = sortedDesc,
            planSettings = settings,
            summary = computeSummary(sortedDesc, settings),
            selectedTab = tab
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = MoneyTrackerUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureInitialized()
            initializedFlow.value = true
        }
    }

    fun selectTab(tab: AppTab) {
        selectedTabFlow.value = tab
    }

    fun suggestNextMonthYear(): Pair<Int, Int> {
        val latest = uiState.value.records.maxByOrNull { it.sortKey }
        return if (latest == null) {
            1 to 2027
        } else if (latest.month == 12) {
            1 to (latest.year + 1)
        } else {
            (latest.month + 1) to latest.year
        }
    }

    fun createPrefilledRecord(): MonthlyRecord {
        val (month, year) = suggestNextMonthYear()
        val plan = uiState.value.planSettings
        return MonthlyRecord(
            id = 0L,
            month = month,
            year = year,
            salary = plan.monthlySalary,
            rent = plan.roomRent,
            messFood = plan.messFood,
            sentHome = plan.sentHome,
            savings = plan.savings,
            investment = plan.investment,
            leftoverToSavings = 0L,
            otherExpenses = 0L,
            note = "",
            customExpenses = emptyList()
        )
    }

    fun saveMonthlyRecord(
        record: MonthlyRecord,
        isEditing: Boolean,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            val result = if (isEditing) {
                repository.updateMonthlyRecord(record)
            } else {
                repository.addMonthlyRecord(record).map { Unit }
            }
            result.onSuccess {
                val label = BengaliFormat.monthYearLabel(record.month, record.year)
                val msg = if (isEditing) {
                    "$label মাসের হিসাব হালনাগাদ করা হয়েছে।"
                } else {
                    "$label মাসের নতুন হিসাব যোগ করা হয়েছে।"
                }
                _snackbarMessage.tryEmit(msg)
                onSuccess()
            }.onFailure { err ->
                val errorText = if (err is DuplicateMonthException) {
                    "${BengaliFormat.monthYearLabel(err.month, err.year)} মাসের হিসাব ইতিমধ্যেই আছে! একই মাস ও বছরের ডুপ্লিকেট হিসাব যোগ করা যাবে না।"
                } else {
                    "হিসাব সংরক্ষণ করতে সমস্যা হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।"
                }
                onError(errorText)
            }
        }
    }

    fun quickAddCustomExpense(record: MonthlyRecord, item: CustomExpenseItem) {
        viewModelScope.launch {
            val updatedList = record.customExpenses + item
            val updated = record.copy(
                customExpenses = updatedList,
                otherExpenses = updatedList.sumOf { it.amount }
            )
            repository.updateMonthlyRecord(updated).onSuccess {
                _snackbarMessage.tryEmit(
                    "${BengaliFormat.monthYearLabel(record.month, record.year)} মাসে '${item.category}' খরচ (${BengaliFormat.formatTaka(item.amount)}) যোগ করা হয়েছে।"
                )
            }
        }
    }

    fun deleteMonthlyRecord(record: MonthlyRecord) {
        viewModelScope.launch {
            repository.deleteMonthlyRecord(record.id)
            _snackbarMessage.tryEmit(
                "${BengaliFormat.monthYearLabel(record.month, record.year)} মাসের হিসাব মুছে ফেলা হয়েছে।"
            )
        }
    }

    fun savePlanSettings(settings: PlanSettings) {
        viewModelScope.launch {
            repository.savePlanSettings(settings)
            _snackbarMessage.tryEmit("মাসিক পরিকল্পনা সফলভাবে সংরক্ষণ করা হয়েছে।")
        }
    }

    suspend fun buildBackupJson(): String {
        val payload = repository.exportBackupPayload()
        return BackupExportManager.serializeBackupJson(payload)
    }

    fun buildCsvContent(): String {
        return BackupExportManager.generateCsv(uiState.value.records)
    }

    fun restoreFromBackupJson(rawJson: String) {
        viewModelScope.launch {
            val parsed = BackupExportManager.parseBackupJson(rawJson)
            parsed.onSuccess { payload: BackupPayload ->
                repository.restoreBackupPayload(payload)
                _snackbarMessage.tryEmit(
                    "ব্যাকআপ সফলভাবে রিস্টোর হয়েছে (${BengaliFormat.formatNumber(payload.records.size.toLong())}টি মাসের হিসাব)।"
                )
            }.onFailure {
                _snackbarMessage.tryEmit("ভুল ব্যাকআপ ফাইল! সঠিক JSON ব্যাকআপ ফাইল নির্বাচন করুন।")
            }
        }
    }

    fun emitMessage(message: String) {
        _snackbarMessage.tryEmit(message)
    }

    private fun computeSummary(
        records: List<MonthlyRecord>,
        settings: PlanSettings
    ): DashboardSummary {
        val totalSalary = records.sumOf { it.salary }
        val totalRent = records.sumOf { it.rent }
        val totalMess = records.sumOf { it.messFood }
        val totalSentHome = records.sumOf { it.sentHome }
        val totalSavings = records.sumOf { it.totalSavings } // includes leftoverToSavings
        val totalInvestment = records.sumOf { it.investment }
        val totalOther = records.sumOf { it.effectiveOtherExpenses }
        val totalKept = totalSavings + totalInvestment

        val emergencyGoal = settings.emergencyFundGoal.coerceAtLeast(1L)
        val emergencyRemaining = (emergencyGoal - totalSavings).coerceAtLeast(0L)
        val emergencyPercent = ((totalSavings.toDouble() / emergencyGoal.toDouble()) * 100.0)
            .coerceIn(0.0, 100.0)

        val longTermGoal = settings.longTermGoal.coerceAtLeast(1L)
        val longTermPercent = ((totalKept.toDouble() / longTermGoal.toDouble()) * 100.0)
            .coerceIn(0.0, 100.0)

        val milestoneTargets = listOf(
            "১ লাখ" to 100_000L,
            "২ লাখ" to 200_000L,
            "৫ লাখ" to 500_000L,
            "১০ লাখ" to 1_000_000L,
            "১৫ লাখ" to 1_500_000L,
            "২০ লাখ" to 2_000_000L
        )
        val milestones = milestoneTargets.map { (label, target) ->
            GoalMilestone(
                label = label,
                targetAmount = target,
                isReached = totalKept >= target
            )
        }

        return DashboardSummary(
            totalSalary = totalSalary,
            totalRent = totalRent,
            totalMessFood = totalMess,
            totalSentHome = totalSentHome,
            totalSavings = totalSavings,
            totalInvestment = totalInvestment,
            totalOtherExpenses = totalOther,
            totalKept = totalKept,
            latestMonthRecord = records.firstOrNull(),
            emergencyCurrent = totalSavings,
            emergencyGoal = emergencyGoal,
            emergencyRemaining = emergencyRemaining,
            emergencyPercent = emergencyPercent,
            longTermCurrent = totalKept,
            longTermGoal = longTermGoal,
            longTermPercent = longTermPercent,
            milestones = milestones
        )
    }
}
