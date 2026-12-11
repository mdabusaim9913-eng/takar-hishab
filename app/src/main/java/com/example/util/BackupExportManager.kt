package com.example.util

import com.example.data.model.BackupPayload
import com.example.data.model.CustomExpenseItem
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import org.json.JSONArray
import org.json.JSONObject

object BackupExportManager {

    fun serializeBackupJson(payload: BackupPayload): String {
        val root = JSONObject()
        root.put("app", "টাকার হিসাব")
        root.put("version", payload.version)
        root.put("exportedAt", payload.exportedAt)

        val planObj = JSONObject().apply {
            put("monthlySalary", payload.planSettings.monthlySalary)
            put("roomRent", payload.planSettings.roomRent)
            put("messFood", payload.planSettings.messFood)
            put("sentHome", payload.planSettings.sentHome)
            put("savings", payload.planSettings.savings)
            put("investment", payload.planSettings.investment)
            put("emergencyFundGoal", payload.planSettings.emergencyFundGoal)
            put("longTermGoal", payload.planSettings.longTermGoal)
        }
        root.put("planSettings", planObj)

        val recordsArr = JSONArray()
        for (record in payload.records.sortedBy { it.sortKey }) {
            val expensesArr = JSONArray()
            for (expense in record.customExpenses) {
                expensesArr.put(
                    JSONObject().apply {
                        put("category", expense.category)
                        put("amount", expense.amount)
                        put("note", expense.note)
                    }
                )
            }
            val recObj = JSONObject().apply {
                put("month", record.month)
                put("year", record.year)
                put("salary", record.salary)
                put("rent", record.rent)
                put("messFood", record.messFood)
                put("sentHome", record.sentHome)
                put("savings", record.savings)
                put("investment", record.investment)
                put("leftoverToSavings", record.leftoverToSavings)
                put("otherExpenses", record.effectiveOtherExpenses)
                put("note", record.note)
                put("updatedAt", record.updatedAt)
                put("customExpenses", expensesArr)
            }
            recordsArr.put(recObj)
        }
        root.put("records", recordsArr)
        return root.toString(2)
    }

    fun parseBackupJson(rawJson: String): Result<BackupPayload> {
        return runCatching {
            val root = JSONObject(rawJson)
            val planObj = root.optJSONObject("planSettings")
                ?: throw IllegalArgumentException("পরিকল্পনার তথ্য পাওয়া যায়নি")

            val planSettings = PlanSettings(
                monthlySalary = planObj.optLong("monthlySalary", 20_000L).coerceAtLeast(0L),
                roomRent = planObj.optLong("roomRent", 3_000L).coerceAtLeast(0L),
                messFood = planObj.optLong("messFood", 4_000L).coerceAtLeast(0L),
                sentHome = planObj.optLong("sentHome", 10_000L).coerceAtLeast(0L),
                savings = planObj.optLong("savings", 2_000L).coerceAtLeast(0L),
                investment = planObj.optLong("investment", 1_000L).coerceAtLeast(0L),
                emergencyFundGoal = planObj.optLong("emergencyFundGoal", 21_000L).coerceAtLeast(1L),
                longTermGoal = planObj.optLong("longTermGoal", 2_000_000L).coerceAtLeast(1L)
            )

            val recordsArr = root.optJSONArray("records")
                ?: throw IllegalArgumentException("মাসিক হিসাবের তালিকা পাওয়া যায়নি")

            val records = mutableListOf<MonthlyRecord>()
            for (i in 0 until recordsArr.length()) {
                val obj = recordsArr.getJSONObject(i)
                val month = obj.optInt("month", 1).coerceIn(1, 12)
                val year = obj.optInt("year", 2026).coerceIn(2000, 2100)
                val customArr = obj.optJSONArray("customExpenses")
                val customItems = mutableListOf<CustomExpenseItem>()
                if (customArr != null) {
                    for (j in 0 until customArr.length()) {
                        val expObj = customArr.getJSONObject(j)
                        val category = expObj.optString("category", "অন্যান্য").ifBlank { "অন্যান্য" }
                        val amount = expObj.optLong("amount", 0L).coerceAtLeast(0L)
                        val note = expObj.optString("note", "")
                        if (amount > 0L) {
                            customItems.add(
                                CustomExpenseItem(
                                    category = category,
                                    amount = amount,
                                    note = note
                                )
                            )
                        }
                    }
                }
                val otherExp = obj.optLong("otherExpenses", 0L).coerceAtLeast(0L)
                records.add(
                    MonthlyRecord(
                        month = month,
                        year = year,
                        salary = obj.optLong("salary", 0L).coerceAtLeast(0L),
                        rent = obj.optLong("rent", 0L).coerceAtLeast(0L),
                        messFood = obj.optLong("messFood", 0L).coerceAtLeast(0L),
                        sentHome = obj.optLong("sentHome", 0L).coerceAtLeast(0L),
                        savings = obj.optLong("savings", 0L).coerceAtLeast(0L),
                        investment = obj.optLong("investment", 0L).coerceAtLeast(0L),
                        leftoverToSavings = obj.optLong("leftoverToSavings", 0L).coerceAtLeast(0L),
                        otherExpenses = if (customItems.isNotEmpty()) {
                            customItems.sumOf { it.amount }
                        } else {
                            otherExp
                        },
                        note = obj.optString("note", ""),
                        customExpenses = customItems,
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis())
                    )
                )
            }

            BackupPayload(
                version = root.optInt("version", 1),
                exportedAt = root.optLong("exportedAt", System.currentTimeMillis()),
                planSettings = planSettings,
                records = records
            )
        }
    }

    fun generateCsv(records: List<MonthlyRecord>): String {
        val sb = StringBuilder()
        // UTF-8 BOM so Microsoft Excel & Google Sheets render Bengali cleanly
        sb.append('\uFEFF')
        sb.appendLine(
            listOf(
                "মাস",
                "বছর",
                "বেতন (৳)",
                "রুম ভাড়া (৳)",
                "মেস ও খাবার (৳)",
                "বাড়িতে পাঠানো (৳)",
                "নিয়মিত সঞ্চয় (৳)",
                "বিনিয়োগ (৳)",
                "বেঁচে যাওয়া → সঞ্চয়ে (৳)",
                "অন্যান্য খরচ (৳)",
                "অন্যান্য খরচের বিবরণ",
                "বাকি টাকা (৳)",
                "মোট জমানো (৳)",
                "নোট"
            ).joinToString(",") { escapeCsv(it) }
        )

        for (record in records.sortedBy { it.sortKey }) {
            val breakdownText = record.customExpenses.joinToString("; ") { item ->
                val notePart = if (item.note.isNotBlank()) " (${item.note})" else ""
                "${item.category}: ${item.amount}$notePart"
            }
            val row = listOf(
                BengaliFormat.monthName(record.month),
                record.year.toString(),
                record.salary.toString(),
                record.rent.toString(),
                record.messFood.toString(),
                record.sentHome.toString(),
                record.savings.toString(),
                record.investment.toString(),
                record.leftoverToSavings.toString(),
                record.effectiveOtherExpenses.toString(),
                breakdownText,
                record.remainingBalance.toString(),
                record.totalKept.toString(),
                record.note
            )
            sb.appendLine(row.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }
}
