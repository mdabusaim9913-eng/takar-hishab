package com.example

import com.example.data.model.BackupPayload
import com.example.data.model.CustomExpenseItem
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import com.example.data.remote.FirestoreMoneyTrackerRepository
import com.example.util.BackupExportManager
import com.example.util.BengaliFormat
import com.example.util.CrashDiagnostics
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MoneyTrackerUnitTest {

    @Test
    fun bengaliFormattingAndParsing_handlesSouthAsianGroupingAndBothDigitSets() {
        assertEquals("৳৮০,০০০", BengaliFormat.formatTaka(80_000L))
        assertEquals("৳২০,০০,০০০", BengaliFormat.formatTaka(2_000_000L))
        assertEquals("৳১,০০,০০০", BengaliFormat.formatTaka(100_000L))
        assertEquals("৳২১,০০০", BengaliFormat.formatTaka(21_000L))
        assertEquals("-৳৫০০", BengaliFormat.formatTaka(-500L))
        assertEquals(20_000L, BengaliFormat.parseAmount("২০,০০০"))
        assertEquals(15_500L, BengaliFormat.parseAmount("15500"))
    }

    @Test
    fun seedMonthsCalculations_matchExactExpectedTotals() {
        val records = listOf(
            MonthlyRecord(
                month = 9, year = 2026, salary = 20_000, rent = 3_000, messFood = 4_000,
                sentHome = 10_000, savings = 2_000, investment = 0,
                note = "বিনিয়োগ করা হয়নি, শুধু সঞ্চয়"
            ),
            MonthlyRecord(
                month = 10, year = 2026, salary = 20_000, rent = 3_000, messFood = 4_000,
                sentHome = 10_000, savings = 2_000, investment = 1_000
            ),
            MonthlyRecord(
                month = 11, year = 2026, salary = 20_000, rent = 3_000, messFood = 4_000,
                sentHome = 10_000, savings = 2_000, investment = 1_000
            ),
            MonthlyRecord(
                month = 12, year = 2026, salary = 20_000, rent = 3_000, messFood = 4_000,
                sentHome = 10_000, savings = 2_000, investment = 1_000
            )
        )

        assertEquals(80_000L, records.sumOf { it.salary })
        assertEquals(12_000L, records.sumOf { it.rent })
        assertEquals(16_000L, records.sumOf { it.messFood })
        assertEquals(40_000L, records.sumOf { it.sentHome })
        assertEquals(8_000L, records.sumOf { it.totalSavings })
        assertEquals(3_000L, records.sumOf { it.investment })
        assertEquals(11_000L, records.sumOf { it.totalKept })
        assertEquals(1_000L, records[0].remainingBalance)
        assertEquals(0L, records[3].remainingBalance)
    }

    @Test
    fun leftoverToSavingsAndCustomExpenses_updateTotalsAndDeficitWarningAccurately() {
        val withLeftover = MonthlyRecord(
            month = 9,
            year = 2026,
            salary = 20_000,
            rent = 3_000,
            messFood = 4_000,
            sentHome = 10_000,
            savings = 2_000,
            investment = 0,
            leftoverToSavings = 1_000
        )
        assertEquals(1_000L, withLeftover.remainingBeforeLeftover)
        assertEquals(0L, withLeftover.remainingBalance)
        assertEquals(3_000L, withLeftover.totalSavings)
        assertEquals(3_000L, withLeftover.totalKept)
        assertFalse(withLeftover.hasDeficitWarning)

        val withCustomExpenses = withLeftover.copy(
            leftoverToSavings = 0L,
            customExpenses = listOf(
                CustomExpenseItem(category = "যাতায়াত", amount = 700L, note = "অফিস ভাড়া"),
                CustomExpenseItem(category = "চিকিৎসা", amount = 800L, note = "ওষুধ")
            )
        )
        assertEquals(1_500L, withCustomExpenses.effectiveOtherExpenses)
        assertEquals(-500L, withCustomExpenses.remainingBalance)
        assertTrue(withCustomExpenses.hasDeficitWarning)
    }

    @Test
    fun csvExport_includesUtf8BomAndBengaliHeaders() {
        val rec = MonthlyRecord(
            month = 12,
            year = 2026,
            salary = 20_000,
            rent = 3_000,
            messFood = 4_000,
            sentHome = 10_000,
            savings = 2_000,
            investment = 1_000,
            customExpenses = listOf(CustomExpenseItem(category = "যাতায়াত", amount = 450L))
        )
        val csv = BackupExportManager.generateCsv(listOf(rec))
        assertTrue(csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("ডিসেম্বর"))
        assertTrue(csv.contains("যাতায়াত: 450"))
    }

    @Test
    fun firestoreManualParser_safelyParsesNumbersCustomExpensesAndMalformedEntries() {
        assertNull(FirestoreMoneyTrackerRepository.parseMonthlyRecord("2026_12", null))

        val rawMap: Map<String, Any?> = mapOf(
            "month" to 12L,
            "year" to 2026,
            "salary" to 20_000L,
            "rent" to 3_000.0,
            "messFood" to 4_000L,
            "sentHome" to 10_000L,
            "savings" to 2_000L,
            "investment" to 1_000L,
            "leftoverToSavings" to 0L,
            "otherExpenses" to 750L,
            "note" to "ডিসেম্বর ক্লোজিং",
            "updatedAt" to Timestamp(1_760_000_000L, 0),
            "customExpenses" to listOf(
                mapOf("category" to "যাতায়াত", "amount" to 500L, "note" to "বাস"),
                mapOf("category" to "  ", "amount" to 250, "note" to null),
                "unexpected-garbage-entry"
            )
        )

        val parsed = FirestoreMoneyTrackerRepository.parseMonthlyRecord("2026_12", rawMap)
        assertNotNull(parsed)
        assertEquals("2026_12", parsed!!.docId)
        assertEquals(202612L, parsed.id)
        assertEquals(12, parsed.month)
        assertEquals(2026, parsed.year)
        assertEquals(3_000L, parsed.rent)
        assertEquals(2, parsed.customExpenses.size)
        assertEquals("যাতায়াত", parsed.customExpenses[0].category)
        assertEquals(500L, parsed.customExpenses[0].amount)
        assertEquals("অন্যান্য", parsed.customExpenses[1].category)
        assertEquals(250L, parsed.customExpenses[1].amount)

        val plan = FirestoreMoneyTrackerRepository.parsePlanSettings(
            mapOf("monthlySalary" to 25_000L, "emergencyFundGoal" to 0L)
        )
        assertEquals(25_000L, plan.monthlySalary)
        assertEquals(1L, plan.emergencyFundGoal)
        assertEquals(PlanSettings().roomRent, plan.roomRent)
    }

    @Test
    fun crashDiagnostics_formatsNestedCauseCleanly() {
        val root = IllegalStateException("Firestore init failed")
        val wrapped = RuntimeException("Composition error", root)
        val formatted = CrashDiagnostics.formatThrowable("main", wrapped)
        assertTrue(formatted.contains("[main]"))
        assertTrue(formatted.contains("IllegalStateException"))
        assertTrue(formatted.contains("Firestore init failed"))
    }
}
