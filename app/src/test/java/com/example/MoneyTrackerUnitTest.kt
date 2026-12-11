package com.example

import com.example.data.model.BackupPayload
import com.example.data.model.CustomExpenseItem
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import com.example.util.BackupExportManager
import com.example.util.BengaliFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
}
