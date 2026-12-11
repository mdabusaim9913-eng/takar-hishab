package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.MonthlyRecord
import com.example.ui.MoneyTrackerUiState
import com.example.ui.components.EmergencyFundGoalCard
import com.example.ui.components.LongTermGoalCard
import com.example.ui.theme.ChartInvestmentColor
import com.example.ui.theme.ChartMessColor
import com.example.ui.theme.ChartRentColor
import com.example.ui.theme.ChartSavingsColor
import com.example.ui.theme.ChartSentHomeColor
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.HeroGradientStart
import com.example.util.BengaliFormat

@Composable
fun DashboardScreen(
    uiState: MoneyTrackerUiState,
    onAddNewMonth: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onEditRecord: (MonthlyRecord) -> Unit,
    onExportPdf: (MonthlyRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = uiState.summary
    val latestRecord = summary.latestMonthRecord
    val currentMonthRemaining = latestRecord?.remainingBalance ?: 0L
    val latestMonthSubtitle = latestRecord?.let {
        BengaliFormat.monthYearLabel(it.month, it.year)
    } ?: "কোনো মাস নেই"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Emerald Hero Banner Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(HeroGradientStart, HeroGradientEnd)
                        )
                    )
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_wealth_1796993060016),
                    contentDescription = stringResource(R.string.cd_hero_banner),
                    contentScale = ContentScale.Crop,
                    alpha = 0.24f,
                    modifier = Modifier.matchParentSize()
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "আসসালামু আলাইকুম, সাইম",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color(0xFFD1FAE5)
                            )
                            Text(
                                text = "টাকার হিসাব",
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${BengaliFormat.formatNumber(uiState.records.size.toLong())} মাস",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "মোট জমানো টাকা (সঞ্চয় + বিনিয়োগ)",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFA7F3D0)
                    )
                    Text(
                        text = BengaliFormat.formatTaka(summary.totalKept),
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onAddNewMonth,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_add_month_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = HeroGradientStart
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "নতুন মাস যোগ",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        Button(
                            onClick = onOpenAiCoach,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("dashboard_ai_coach_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White.copy(alpha = 0.18f),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "AI পরামর্শ",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "AI পরামর্শ",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }

        // 2. Six Required Summary Cards (Responsive 2-col phone / 3-col tablet)
        item {
            val cards = listOf(
                SummaryCardData(
                    title = "মোট বেতন",
                    amount = BengaliFormat.formatTaka(summary.totalSalary),
                    subtitle = "${BengaliFormat.formatNumber(uiState.records.size.toLong())} মাসের মোট",
                    icon = Icons.Filled.AccountBalanceWallet,
                    accentColor = MaterialTheme.colorScheme.primary,
                    tag = "card_total_salary"
                ),
                SummaryCardData(
                    title = "মোট সঞ্চয়",
                    amount = BengaliFormat.formatTaka(summary.totalSavings),
                    subtitle = "জরুরি তহবিলে যুক্ত",
                    icon = Icons.Filled.Savings,
                    accentColor = ChartSavingsColor,
                    tag = "card_total_savings"
                ),
                SummaryCardData(
                    title = "মোট বিনিয়োগ",
                    amount = BengaliFormat.formatTaka(summary.totalInvestment),
                    subtitle = "দীর্ঘমেয়াদী বৃদ্ধি",
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    accentColor = ChartInvestmentColor,
                    tag = "card_total_investment"
                ),
                SummaryCardData(
                    title = "মোট জমানো টাকা",
                    amount = BengaliFormat.formatTaka(summary.totalKept),
                    subtitle = "সঞ্চয় + বিনিয়োগ",
                    icon = Icons.Filled.AccountBalance,
                    accentColor = MaterialTheme.colorScheme.secondary,
                    tag = "card_total_kept"
                ),
                SummaryCardData(
                    title = "বাড়িতে পাঠানো মোট টাকা",
                    amount = BengaliFormat.formatTaka(summary.totalSentHome),
                    subtitle = "পরিবারের জন্য",
                    icon = Icons.Filled.Home,
                    accentColor = ChartSentHomeColor,
                    tag = "card_total_sent_home"
                ),
                SummaryCardData(
                    title = "এই মাসের বাকি টাকা",
                    amount = BengaliFormat.formatTaka(currentMonthRemaining),
                    subtitle = latestMonthSubtitle,
                    icon = Icons.Filled.Wallet,
                    accentColor = if (currentMonthRemaining < 0L) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.tertiary
                    },
                    isError = currentMonthRemaining < 0L,
                    tag = "card_current_remaining"
                )
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val columns = if (maxWidth >= 600.dp) 3 else 2
                val rows = cards.chunked(columns)
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { item ->
                                SummaryMetricCard(
                                    data = item,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            repeat(columns - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // 3. Secondary Cumulative Expense Strip (Rent, Mess, Other)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    CompactTotalPill(
                        label = "মোট রুম ভাড়া",
                        amount = BengaliFormat.formatTaka(summary.totalRent),
                        dotColor = ChartRentColor,
                        modifier = Modifier.weight(1f)
                    )
                    CompactTotalPill(
                        label = "মোট মেস ও খাবার",
                        amount = BengaliFormat.formatTaka(summary.totalMessFood),
                        dotColor = ChartMessColor,
                        modifier = Modifier.weight(1f)
                    )
                    CompactTotalPill(
                        label = "মোট অন্যান্য",
                        amount = BengaliFormat.formatTaka(summary.totalOtherExpenses),
                        dotColor = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. Goals Overview Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "আর্থিক লক্ষ্যসমূহ",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onOpenAnalytics,
                    modifier = Modifier.testTag("dashboard_view_charts_button")
                ) {
                    Text("চার্ট ও বিস্তারিত")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        item {
            EmergencyFundGoalCard(summary = summary)
        }

        item {
            LongTermGoalCard(summary = summary, showMilestones = true)
        }

        // 5. Recent Months Quick Preview
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "সাম্প্রতিক মাসের হিসাব",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                TextButton(
                    onClick = onOpenRecords,
                    modifier = Modifier.testTag("dashboard_view_all_records_button")
                ) {
                    Text("সব দেখুন")
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (uiState.records.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "কোনো মাসের হিসাব নেই",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "নতুন মাস যোগ করে আপনার সঞ্চয়ের যাত্রা শুরু করুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            val previewRecords = uiState.records.take(3)
            items(previewRecords.size, key = { previewRecords[it].id }) { idx ->
                val rec = previewRecords[idx]
                DashboardMiniRecordRow(
                    record = rec,
                    onClick = { onEditRecord(rec) },
                    onExportPdf = { onExportPdf(rec) }
                )
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

private data class SummaryCardData(
    val title: String,
    val amount: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
    val isError: Boolean = false,
    val tag: String
)

@Composable
private fun SummaryMetricCard(
    data: SummaryCardData,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.testTag(data.tag),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (data.isError) {
                MaterialTheme.colorScheme.errorContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerLowest
            }
        ),
        border = BorderStroke(
            1.dp,
            if (data.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(data.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = data.icon,
                        contentDescription = data.title,
                        tint = data.accentColor,
                        modifier = Modifier.size(19.dp)
                    )
                }
                Text(
                    text = data.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = data.amount,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = if (data.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = data.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactTotalPill(
    label: String,
    amount: String,
    dotColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = amount,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun DashboardMiniRecordRow(
    record: MonthlyRecord,
    onClick: () -> Unit,
    onExportPdf: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = BengaliFormat.monthYearLabel(record.month, record.year),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "বেতন ${BengaliFormat.formatTaka(record.salary)} • জমানো ${BengaliFormat.formatTaka(record.totalKept)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "বাকি",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = BengaliFormat.formatTaka(record.remainingBalance),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (record.remainingBalance < 0L) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                IconButton(
                    onClick = onExportPdf,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = "PDF রিপোর্ট ডাউনলোড",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}
