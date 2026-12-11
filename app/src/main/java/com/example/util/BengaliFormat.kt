package com.example.util

import java.util.Locale
import kotlin.math.abs

object BengaliFormat {
    private val bengaliDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    val bengaliMonths: List<String> = listOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    val bengaliShortMonths: List<String> = listOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রি", "মে", "জুন",
        "জুলা", "আগ", "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )

    val presetExpenseCategories: List<String> = listOf(
        "যাতায়াত",
        "কেনাকাটা",
        "চিকিৎসা",
        "মোবাইল ও নেট",
        "বিনোদন",
        "উপহার",
        "ব্যক্তিগত",
        "অন্যান্য"
    )

    fun monthName(month: Int): String {
        return bengaliMonths.getOrElse(month - 1) { "অজানা" }
    }

    fun shortMonthName(month: Int): String {
        return bengaliShortMonths.getOrElse(month - 1) { "" }
    }

    fun monthYearLabel(month: Int, year: Int): String {
        return "${monthName(month)} ${toBengaliDigits(year.toString())}"
    }

    fun shortMonthYearLabel(month: Int, year: Int): String {
        val shortYear = (year % 100).toString().padStart(2, '0')
        return "${shortMonthName(month)} '${toBengaliDigits(shortYear)}"
    }

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(bengaliDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = bengaliDigits.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0'.code + idx).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Parses user numeric input supporting both Bengali (০-৯) and ASCII (0-9) digits.
     */
    fun parseAmount(input: String): Long {
        val cleaned = toAsciiDigits(input).filter { it.isDigit() }
        if (cleaned.isEmpty()) return 0L
        return cleaned.toLongOrNull() ?: 0L
    }

    fun parseYear(input: String, defaultYear: Int = 2026): Int {
        val cleaned = toAsciiDigits(input).filter { it.isDigit() }
        return cleaned.toIntOrNull()?.coerceIn(2000, 2100) ?: defaultYear
    }

    /**
     * Formats integer amount in Bangladeshi/South Asian comma format (e.g. 2000000 -> ২,০০,০০,০০০ / ২০,০০,০০০).
     */
    fun formatNumber(value: Long): String {
        val negative = value < 0
        val digits = abs(value).toString()
        val formatted = if (digits.length <= 3) {
            digits
        } else {
            val lastThree = digits.takeLast(3)
            val remaining = digits.dropLast(3)
            val grouped = StringBuilder()
            var count = 0
            for (i in remaining.length - 1 downTo 0) {
                grouped.append(remaining[i])
                count++
                if (count % 2 == 0 && i != 0) {
                    grouped.append(',')
                }
            }
            grouped.reverse().append(',').append(lastThree).toString()
        }
        val withSign = if (negative) "-$formatted" else formatted
        return toBengaliDigits(withSign)
    }

    fun formatTaka(value: Long): String {
        return if (value < 0) {
            "-৳${formatNumber(abs(value))}"
        } else {
            "৳${formatNumber(value)}"
        }
    }

    fun formatCompactTaka(value: Long): String {
        val absVal = abs(value)
        val sign = if (value < 0) "-" else ""
        return when {
            absVal >= 100_000L -> {
                val lakh = absVal / 100_000.0
                val text = if (absVal % 100_000L == 0L) {
                    "${absVal / 100_000L} লাখ"
                } else {
                    String.format(Locale.US, "%.1f লাখ", lakh)
                }
                "${sign}৳${toBengaliDigits(text)}"
            }
            absVal >= 1_000L -> {
                val k = absVal / 1_000.0
                val text = if (absVal % 1_000L == 0L) {
                    "${absVal / 1_000L} হা."
                } else {
                    String.format(Locale.US, "%.1f হা.", k)
                }
                "${sign}৳${toBengaliDigits(text)}"
            }
            else -> formatTaka(value)
        }
    }

    fun formatPercent(value: Double, decimals: Int = 1): String {
        val safe = if (value.isNaN() || value.isInfinite()) 0.0 else value
        val formatted = String.format(Locale.US, "%.${decimals}f", safe)
        return "${toBengaliDigits(formatted)}%"
    }
}
