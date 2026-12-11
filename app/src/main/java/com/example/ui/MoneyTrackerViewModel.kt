package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BackupPayload
import com.example.data.model.CustomExpenseItem
import com.example.data.model.DashboardSummary
import com.example.data.model.GoalMilestone
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import com.example.data.remote.OperationType
import com.example.data.remote.logFirestoreError
import com.example.data.repository.DuplicateMonthException
import com.example.data.repository.MoneyTrackerRepository
import com.example.util.BackupExportManager
import com.example.util.BengaliFormat
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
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
    val isCloudSynced: Boolean = true,
    val syncError: String? = null,
    val records: List<MonthlyRecord> = emptyList(),
    val planSettings: PlanSettings = PlanSettings(),
    val summary: DashboardSummary = DashboardSummary(),
    val selectedTab: AppTab = AppTab.DASHBOARD
)

class MoneyTrackerViewModel(
    private val repository: MoneyTrackerRepository,
    val userId: String
) : ViewModel() {

    private val selectedTabFlow = MutableStateFlow(AppTab.DASHBOARD)
    private val initializedFlow = MutableStateFlow(false)
    private val syncErrorFlow = MutableStateFlow<String?>(null)

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private val safeRecordsFlow = repository.monthlyRecords.catch { error ->
        val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (error is CancellationException && firestoreErr == null) throw error
        logFirestoreError(firestoreErr ?: error, OperationType.LIST, "users/$userId/records")
        syncErrorFlow.value = "ক্লাউড সিঙ্ক লোড করতে সমস্যা হয়েছে। ইন্টারনেট সংযোগ যাচাই করে আবার চেষ্টা করুন।"
        initializedFlow.value = true
        emit(emptyList())
    }

    private val safePlanFlow = repository.planSettings.catch { error ->
        val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (error is CancellationException && firestoreErr == null) throw error
        logFirestoreError(firestoreErr ?: error, OperationType.GET, "users/$userId/settings/plan")
        syncErrorFlow.value = "পরিকল্পনার তথ্য সিঙ্ক করতে সমস্যা হয়েছে।"
        initializedFlow.value = true
        emit(PlanSettings())
    }

    val uiState: StateFlow<MoneyTrackerUiState> = combine(
        safeRecordsFlow,
        safePlanFlow,
        selectedTabFlow,
        initializedFlow,
        syncErrorFlow
    ) { records, settings, tab, initialized, syncError ->
        val sortedDesc = records.sortedByDescending { it.sortKey }
        MoneyTrackerUiState(
            isLoading = !initialized && sortedDesc.isEmpty(),
            isCloudSynced = syncError == null,
            syncError = syncError,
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
        initializeCloudData()
    }

    fun retryCloudSync() {
        syncErrorFlow.value = null
        initializeCloudData()
    }

    private fun initializeCloudData() {
        viewModelScope.launch {
            try {
                val result = kotlinx.coroutines.withTimeoutOrNull(8_000L) {
                    repository.ensureInitialized()
                }
                if (result == null) {
                    syncErrorFlow.value = "অনলাইন সিঙ্ক সময় নিচ্ছে। ইন্টারনেট চালু থাকলে স্বয়ংক্রিয়ভাবে সিঙ্ক হয়ে যাবে।"
                } else {
                    result.onSuccess {
                        syncErrorFlow.value = null
                    }.onFailure { err ->
                        syncErrorFlow.value = "অনলাইন সিঙ্ক শুরু করতে সমস্যা হয়েছে: ${err.localizedMessage ?: "আবার চেষ্টা করুন"}"
                    }
                }
            } finally {
                initializedFlow.value = true
            }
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
            docId = "",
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
                    "$label মাসের হিসাব ক্লাউডে হালনাগাদ করা হয়েছে।"
                } else {
                    "$label মাসের নতুন হিসাব ক্লাউডে যোগ করা হয়েছে।"
                }
                _snackbarMessage.tryEmit(msg)
                onSuccess()
            }.onFailure { err ->
                val errorText = if (err is DuplicateMonthException) {
                    "${BengaliFormat.monthYearLabel(err.month, err.year)} মাসের হিসাব ইতিমধ্যেই আছে! একই মাস ও বছরের ডুপ্লিকেট হিসাব যোগ করা যাবে না।"
                } else {
                    "হিসাব সংরক্ষণ করতে সমস্যা হয়েছে। ইন্টারনেট সংযোগ যাচাই করে আবার চেষ্টা করুন।"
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
            repository.updateMonthlyRecord(updated)
                .onSuccess {
                    _snackbarMessage.tryEmit(
                        "${BengaliFormat.monthYearLabel(record.month, record.year)} মাসে '${item.category}' খরচ (${BengaliFormat.formatTaka(item.amount)}) যোগ করা হয়েছে।"
                    )
                }
                .onFailure {
                    _snackbarMessage.tryEmit("খরচ যোগ করতে সমস্যা হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।")
                }
        }
    }

    fun deleteMonthlyRecord(record: MonthlyRecord) {
        viewModelScope.launch {
            repository.deleteMonthlyRecord(record)
                .onSuccess {
                    _snackbarMessage.tryEmit(
                        "${BengaliFormat.monthYearLabel(record.month, record.year)} মাসের হিসাব মুছে ফেলা হয়েছে।"
                    )
                }
                .onFailure {
                    _snackbarMessage.tryEmit("হিসাব মুছতে সমস্যা হয়েছে। অনুগ্রহ করে আবার চেষ্টা করুন।")
                }
        }
    }

    fun savePlanSettings(settings: PlanSettings) {
        viewModelScope.launch {
            repository.savePlanSettings(settings)
                .onSuccess {
                    _snackbarMessage.tryEmit("মাসিক পরিকল্পনা সফলভাবে ক্লাউডে সংরক্ষণ করা হয়েছে।")
                }
                .onFailure {
                    _snackbarMessage.tryEmit("পরিকল্পনা সংরক্ষণ করতে সমস্যা হয়েছে। আবার চেষ্টা করুন।")
                }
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
                    .onSuccess {
                        _snackbarMessage.tryEmit(
                            "ব্যাকআপ সফলভাবে ক্লাউডে রিস্টোর হয়েছে (${BengaliFormat.formatNumber(payload.records.size.toLong())}টি মাসের হিসাব)।"
                        )
                    }
                    .onFailure {
                        _snackbarMessage.tryEmit("ব্যাকআপ রিস্টোর করতে সমস্যা হয়েছে। ইন্টারনেট যাচাই করে আবার চেষ্টা করুন।")
                    }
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
