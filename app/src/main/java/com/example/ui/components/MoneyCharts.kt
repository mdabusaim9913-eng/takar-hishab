package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.MonthlyRecord
import com.example.ui.theme.ChartInvestmentColor
import com.example.ui.theme.ChartMessColor
import com.example.ui.theme.ChartOtherColor
import com.example.ui.theme.ChartRemainingColor
import com.example.ui.theme.ChartRentColor
import com.example.ui.theme.ChartSavingsColor
import com.example.ui.theme.ChartSentHomeColor
import com.example.util.BengaliFormat

@Composable
fun SavingsInvestmentGrowthChart(
    records: List<MonthlyRecord>,
    modifier: Modifier = Modifier
) {
    val chronological = remember(records) { records.sortedBy { it.sortKey } }
    var selectedIndex by remember(chronological.size) {
        mutableIntStateOf((chronological.size - 1).coerceAtLeast(0))
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("growth_chart_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "মাসভিত্তিক সঞ্চয় ও বিনিয়োগ বৃদ্ধি",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "প্রতি মাসে সঞ্চয়, বিনিয়োগ এবং ক্রমবর্ধমান মোট জমানো টাকা",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendItem(color = ChartSavingsColor, label = "সঞ্চয়")
                ChartLegendItem(color = ChartInvestmentColor, label = "বিনিয়োগ")
                ChartLegendItem(color = MaterialTheme.colorScheme.primary, label = "মোট জমানো (ক্রম)")
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (chronological.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "চার্ট দেখার জন্য অন্তত একটি মাসের হিসাব যোগ করুন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Compute cumulative total kept per month
                val cumulativePoints = remember(chronological) {
                    var running = 0L
                    chronological.map { rec ->
                        running += rec.totalKept
                        running
                    }
                }
                val maxBarValue = remember(chronological) {
                    chronological.maxOf { maxOf(it.totalSavings, it.investment, 1L) }.coerceAtLeast(1_000L)
                }
                val maxCumulative = remember(cumulativePoints) {
                    cumulativePoints.maxOrNull()?.coerceAtLeast(1_000L) ?: 1_000L
                }

                val safeIdx = selectedIndex.coerceIn(0, chronological.lastIndex)
                val selectedRecord = chronological[safeIdx]
                val selectedCumulative = cumulativePoints[safeIdx]

                // Selected month detail pill
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = BengaliFormat.monthYearLabel(selectedRecord.month, selectedRecord.year),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "মোট জমানো: ${BengaliFormat.formatTaka(selectedCumulative)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "সঞ্চয়",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = BengaliFormat.formatTaka(selectedRecord.totalSavings),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChartSavingsColor
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "বিনিয়োগ",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = BengaliFormat.formatTaka(selectedRecord.investment),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChartInvestmentColor
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Scrollable bar + trend chart so it always stays readable on small Android screens
                val gridLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                val trendColor = MaterialTheme.colorScheme.primary
                val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                val count = chronological.size
                val slotWidthDp = if (count <= 5) 66.dp else 62.dp

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .width(slotWidthDp * count)
                                .height(164.dp)
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .matchParentSize()
                                    .padding(top = 12.dp, bottom = 6.dp)
                            ) {
                                val chartH = size.height
                                val slotW = size.width / count.toFloat()

                                // Horizontal dashed/subtle grid lines
                                for (step in 0..3) {
                                    val y = chartH * (step / 3f)
                                    drawLine(
                                        color = gridLineColor,
                                        start = Offset(0f, y),
                                        end = Offset(size.width, y),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                }

                                val linePath = Path()
                                val dotOffsets = mutableListOf<Offset>()

                                chronological.forEachIndexed { idx, rec ->
                                    val centerX = slotW * idx + slotW / 2f

                                    if (idx == safeIdx) {
                                        drawRoundRect(
                                            color = highlightBg,
                                            topLeft = Offset(slotW * idx + 4.dp.toPx(), 0f),
                                            size = Size(slotW - 8.dp.toPx(), chartH),
                                            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx())
                                        )
                                    }

                                    // Savings bar
                                    val barW = (slotW * 0.24f).coerceIn(10.dp.toPx(), 18.dp.toPx())
                                    val gap = 4.dp.toPx()
                                    val savingsRatio = (rec.totalSavings.toFloat() / maxBarValue.toFloat()).coerceIn(0f, 1f)
                                    val savingsH = (chartH * 0.72f) * savingsRatio
                                    if (savingsH > 0f) {
                                        drawRoundRect(
                                            color = ChartSavingsColor,
                                            topLeft = Offset(centerX - barW - gap / 2f, chartH - savingsH),
                                            size = Size(barW, savingsH),
                                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                        )
                                    }

                                    // Investment bar
                                    val invRatio = (rec.investment.toFloat() / maxBarValue.toFloat()).coerceIn(0f, 1f)
                                    val invH = (chartH * 0.72f) * invRatio
                                    if (invH > 0f) {
                                        drawRoundRect(
                                            color = ChartInvestmentColor,
                                            topLeft = Offset(centerX + gap / 2f, chartH - invH),
                                            size = Size(barW, invH),
                                            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
                                        )
                                    }

                                    // Cumulative trend point
                                    val cumRatio = (cumulativePoints[idx].toFloat() / maxCumulative.toFloat()).coerceIn(0f, 1f)
                                    val dotY = chartH - (chartH * 0.88f * cumRatio) - 6.dp.toPx()
                                    val pt = Offset(centerX, dotY.coerceIn(6.dp.toPx(), chartH - 6.dp.toPx()))
                                    dotOffsets.add(pt)
                                    if (idx == 0) linePath.moveTo(pt.x, pt.y) else linePath.lineTo(pt.x, pt.y)
                                }

                                if (dotOffsets.size >= 2) {
                                    drawPath(
                                        path = linePath,
                                        color = trendColor,
                                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                                    )
                                }
                                dotOffsets.forEachIndexed { idx, pt ->
                                    drawCircle(
                                        color = Color.White,
                                        radius = if (idx == safeIdx) 6.dp.toPx() else 4.5.dp.toPx(),
                                        center = pt
                                    )
                                    drawCircle(
                                        color = trendColor,
                                        radius = if (idx == safeIdx) 4.dp.toPx() else 3.dp.toPx(),
                                        center = pt
                                    )
                                }
                            }
                        }

                        // Tappable month labels below bars
                        Row(modifier = Modifier.width(slotWidthDp * count)) {
                            chronological.forEachIndexed { idx, rec ->
                                val isSelected = idx == safeIdx
                                Box(
                                    modifier = Modifier
                                        .width(slotWidthDp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { selectedIndex = idx }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = BengaliFormat.shortMonthYearLabel(rec.month, rec.year),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        ),
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class BreakdownSlice(
    val label: String,
    val amount: Long,
    val color: Color
)

@Composable
fun SalaryBreakdownDonutChart(
    records: List<MonthlyRecord>,
    modifier: Modifier = Modifier
) {
    // 0 = latest month, or index into records, or -1 for all months combined
    var selectedRecordId by remember(records) {
        mutableIntStateOf(if (records.isNotEmpty()) 0 else -1)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("salary_breakdown_chart_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = "মাসিক বেতন কোথায় যাচ্ছে?",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "রুম ভাড়া, মেস, বাড়ি, সঞ্চয়, বিনিয়োগ, অন্যান্য ও বাকি টাকার বিভাজন",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (records.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "বেতনের বিভাজন দেখতে অন্তত একটি মাসের হিসাব যোগ করুন।",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                // Month selector chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedRecordId == -1,
                        onClick = { selectedRecordId = -1 },
                        label = { Text("সব মাস একসাথে") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    )
                    records.forEachIndexed { idx, rec ->
                        FilterChip(
                            selected = selectedRecordId == idx,
                            onClick = { selectedRecordId = idx },
                            label = { Text(BengaliFormat.shortMonthYearLabel(rec.month, rec.year)) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val activeRecord = if (selectedRecordId in records.indices) records[selectedRecordId] else null

                val totalSalary = activeRecord?.salary ?: records.sumOf { it.salary }
                val rent = activeRecord?.rent ?: records.sumOf { it.rent }
                val mess = activeRecord?.messFood ?: records.sumOf { it.messFood }
                val sentHome = activeRecord?.sentHome ?: records.sumOf { it.sentHome }
                val savings = activeRecord?.totalSavings ?: records.sumOf { it.totalSavings }
                val investment = activeRecord?.investment ?: records.sumOf { it.investment }
                val other = activeRecord?.effectiveOtherExpenses ?: records.sumOf { it.effectiveOtherExpenses }
                val remaining = (activeRecord?.remainingBalance ?: records.sumOf { it.remainingBalance }).coerceAtLeast(0L)

                val slices = listOf(
                    BreakdownSlice("বাড়িতে পাঠানো", sentHome, ChartSentHomeColor),
                    BreakdownSlice("মেস ও খাবার", mess, ChartMessColor),
                    BreakdownSlice("রুম ভাড়া", rent, ChartRentColor),
                    BreakdownSlice("সঞ্চয়", savings, ChartSavingsColor),
                    BreakdownSlice("বিনিয়োগ", investment, ChartInvestmentColor),
                    BreakdownSlice("অন্যান্য খরচ", other, ChartOtherColor),
                    BreakdownSlice("বাকি টাকা", remaining, ChartRemainingColor)
                ).filter { it.amount > 0L }

                val totalSliceSum = slices.sumOf { it.amount }.coerceAtLeast(1L)
                val salaryBase = totalSalary.coerceAtLeast(1L).toDouble()

                // Donut visual
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(190.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val emptyTrack = MaterialTheme.colorScheme.surfaceVariant
                    Canvas(modifier = Modifier.size(176.dp)) {
                        val strokePx = 28.dp.toPx()
                        val inset = strokePx / 2f
                        val arcSize = Size(size.width - strokePx, size.height - strokePx)
                        val topLeft = Offset(inset, inset)

                        if (slices.isEmpty()) {
                            drawArc(
                                color = emptyTrack,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx)
                            )
                        } else {
                            var startAngle = -90f
                            slices.forEach { slice ->
                                val sweep = (slice.amount.toFloat() / totalSliceSum.toFloat()) * 360f
                                drawArc(
                                    color = slice.color,
                                    startAngle = startAngle,
                                    sweepAngle = (sweep - 1.5f).coerceAtLeast(1f),
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                                )
                                startAngle += sweep
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (activeRecord != null) "মাসের বেতন" else "সর্বমোট বেতন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = BengaliFormat.formatTaka(totalSalary),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.height(12.dp))

                // Detailed Breakdown Bars
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val allRows = listOf(
                        BreakdownSlice("বাড়িতে পাঠানো", sentHome, ChartSentHomeColor),
                        BreakdownSlice("মেস ও খাবার", mess, ChartMessColor),
                        BreakdownSlice("রুম ভাড়া", rent, ChartRentColor),
                        BreakdownSlice("সঞ্চয় (উদ্বৃত্তসহ)", savings, ChartSavingsColor),
                        BreakdownSlice("বিনিয়োগ", investment, ChartInvestmentColor),
                        BreakdownSlice("অন্যান্য খরচ", other, ChartOtherColor),
                        BreakdownSlice("বাকি টাকা", remaining, ChartRemainingColor)
                    )
                    allRows.forEach { item ->
                        val pct = (item.amount.toDouble() / salaryBase) * 100.0
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(item.color)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = BengaliFormat.formatTaka(item.amount),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "(${BengaliFormat.formatPercent(pct, 1)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                if (item.amount > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth((pct / 100.0).toFloat().coerceIn(0.02f, 1f))
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(999.dp))
                                            .background(item.color)
                                    )
                                }
                            }
                        }
                    }
                }

                // Show custom variable expense categories breakdown when any exist
                val categoryTotals = remember(records, selectedRecordId) {
                    val source = if (activeRecord != null) listOf(activeRecord) else records
                    source.flatMap { it.customExpenses }
                        .groupBy { it.category }
                        .mapValues { (_, list) -> list.sumOf { it.amount } }
                        .entries
                        .sortedByDescending { it.value }
                }

                if (categoryTotals.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "অতিরিক্ত খরচের খাতভিত্তিক বিশ্লেষণ",
                        style = MaterialTheme.typography.labelLarge,
                        color = ChartOtherColor
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    categoryTotals.forEach { (cat, amt) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "• $cat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = BengaliFormat.formatTaka(amt),
                                style = MaterialTheme.typography.labelMedium,
                                color = ChartOtherColor
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
