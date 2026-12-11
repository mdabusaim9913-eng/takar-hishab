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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import com.example.ui.theme.ChampagneGoldAccent
import com.example.ui.theme.ChartInvestmentColor
import com.example.ui.theme.ChartMessColor
import com.example.ui.theme.ChartOtherColor
import com.example.ui.theme.ChartRentColor
import com.example.ui.theme.ChartSavingsColor
import com.example.ui.theme.ChartSentHomeColor
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.HeroGradientMid
import com.example.ui.theme.HeroGradientStart
import com.example.ui.theme.OnlineStatusGreen
import com.example.util.BengaliFormat

@Composable
fun DashboardScreen(
    uiState: MoneyTrackerUiState,
    userDisplayName: String?,
    isOnlineCloudSession: Boolean = true,
    onAddNewMonth: () -> Unit,
    onOpenRecords: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onOpenAiCoach: () -> Unit,
    onEditRecord: (MonthlyRecord) -> Unit,
    onExportPdf: (MonthlyRecord) -> Unit,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val summary = uiState.summary
    val latestRecord = summary.latestMonthRecord
    val currentMonthRemaining = latestRecord?.remainingBalance ?: 0L
    val latestMonthSubtitle = latestRecord?.let {
        BengaliFormat.monthYearLabel(it.month, it.year)
    } ?: "কোনো মাস নেই"

    val savingsRatePercent = if (summary.totalSalary > 0L) {
        (summary.totalKept.toDouble() / summary.totalSalary.toDouble()) * 100.0
    } else {
        0.0
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Executive Top Identity & Live Online Sync Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(HeroGradientStart, HeroGradientEnd)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (userDisplayName?.firstOrNull()?.uppercaseChar() ?: 'S').toString(),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ChampagneGoldAccent
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "টাকার হিসাব",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Owner: Md Abu Saim",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Live Cloud Sync / Offline Status Pill
                val showSyncedOnline = isOnlineCloudSession && uiState.isCloudSynced
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (showSyncedOnline) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                    } else if (!isOnlineCloudSession) {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    },
                    border = BorderStroke(
                        1.dp,
                        if (showSyncedOnline) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                        } else if (!isOnlineCloudSession) {
                            MaterialTheme.colorScheme.outlineVariant
                        } else {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                        }
                    ),
                    modifier = Modifier
                        .clickable(enabled = isOnlineCloudSession && !uiState.isCloudSynced, onClick = onRetrySync)
                        .testTag("cloud_sync_status_pill")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        showSyncedOnline -> OnlineStatusGreen
                                        !isOnlineCloudSession -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.error
                                    }
                                )
                        )
                        Icon(
                            imageVector = if (showSyncedOnline) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                            contentDescription = null,
                            tint = when {
                                showSyncedOnline -> MaterialTheme.colorScheme.primary
                                !isOnlineCloudSession -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.error
                            },
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = when {
                                showSyncedOnline -> "অনলাইন সিঙ্ক"
                                !isOnlineCloudSession -> "অফলাইন মোড"
                                else -> "পুনরায় চেষ্টা"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = when {
                                showSyncedOnline -> MaterialTheme.colorScheme.onPrimaryContainer
                                !isOnlineCloudSession -> MaterialTheme.colorScheme.onSurfaceVariant
                                else -> MaterialTheme.colorScheme.onErrorContainer
                            }
                        )
                    }
                }
            }
        }

        // Optional Sync Error Retry Banner
        if (!uiState.syncError.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_sync_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uiState.syncError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onRetrySync) {
                            Icon(
                                imageVector = Icons.Filled.Refresh,
                                contentDescription = "পুনরায় সিঙ্ক করুন",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }

        // 2. Private-Banking Executive Wealth Vault Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(1.dp, ChampagneGoldAccent.copy(alpha = 0.45f)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(HeroGradientStart, HeroGradientMid, HeroGradientEnd)
                            )
                        )
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_wealth_1796993060016),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        alpha = 0.16f,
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
                            Text(
                                text = "মোট জমানো সম্পদ (সঞ্চয় + বিনিয়োগ)",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFA7F3D0)
                            )
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color.White.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, ChampagneGoldAccent.copy(alpha = 0.35f))
                            ) {
                                Text(
                                    text = "${BengaliFormat.formatNumber(uiState.records.size.toLong())} মাস",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ChampagneGoldAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = BengaliFormat.formatTaka(summary.totalKept),
                            style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Frosted 3-Stat Executive Strip inside Hero Card
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Black.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                HeroStatChip(
                                    label = "সঞ্চয় হার",
                                    value = BengaliFormat.formatPercent(savingsRatePercent, 1),
                                    valueColor = ChampagneGoldAccent,
                                    modifier = Modifier.weight(1f)
                                )
                                HeroStatChip(
                                    label = "জরুরি তহবিল",
                                    value = BengaliFormat.formatPercent(summary.emergencyPercent, 1),
                                    valueColor = Color(0xFF86EFAC),
                                    modifier = Modifier.weight(1f)
                                )
                                HeroStatChip(
                                    label = "মোট বেতন",
                                    value = BengaliFormat.formatTaka(summary.totalSalary),
                                    valueColor = Color.White,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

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
                                    containerColor = ChampagneGoldAccent,
                                    contentColor = Color(0xFF1F1402)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "নতুন মাস যোগ",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                            Button(
                                onClick = onOpenAiCoach,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("dashboard_ai_coach_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "AI পরামর্শ",
                                    tint = ChampagneGoldAccent,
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
        }

        // 3. Six Executive KPI Bento Cards
        item {
            val cards = listOf(
                SummaryCardData(
                    title = "মোট বেতন",
                    amount = BengaliFormat.formatTaka(summary.totalSalary),
                    subtitle = "${BengaliFormat.formatNumber(uiState.records.size.toLong())} মাসের আয়",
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
                    title = "বাড়িতে পাঠানো",
                    amount = BengaliFormat.formatTaka(summary.totalSentHome),
                    subtitle = "পরিবারের জন্য মোট",
                    icon = Icons.Filled.Home,
                    accentColor = ChartSentHomeColor,
                    tag = "card_total_sent_home"
                ),
                SummaryCardData(
                    title = "এই মাসের বাকি",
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

        // 4. Living Expense Distribution Strip with Segmented Visual Bar
        item {
            val totalLiving = (summary.totalRent + summary.totalMessFood + summary.totalOtherExpenses)
                .coerceAtLeast(1L)
            val rentFrac = (summary.totalRent.toFloat() / totalLiving.toFloat()).coerceIn(0f, 1f)
            val messFrac = (summary.totalMessFood.toFloat() / totalLiving.toFloat()).coerceIn(0f, 1f)
            val otherFrac = (summary.totalOtherExpenses.toFloat() / totalLiving.toFloat()).coerceIn(0f, 1f)

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "মোট জীবনযাত্রার খরচ",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = BengaliFormat.formatTaka(
                                summary.totalRent + summary.totalMessFood + summary.totalOtherExpenses
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Segmented Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (rentFrac > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(rentFrac)
                                    .fillMaxHeight()
                                    .background(ChartRentColor)
                            )
                        }
                        if (messFrac > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(messFrac)
                                    .fillMaxHeight()
                                    .background(ChartMessColor)
                            )
                        }
                        if (otherFrac > 0f) {
                            Box(
                                modifier = Modifier
                                    .weight(otherFrac)
                                    .fillMaxHeight()
                                    .background(ChartOtherColor)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CompactTotalPill(
                            label = "রুম ভাড়া",
                            amount = BengaliFormat.formatTaka(summary.totalRent),
                            dotColor = ChartRentColor,
                            modifier = Modifier.weight(1f)
                        )
                        CompactTotalPill(
                            label = "মেস ও খাবার",
                            amount = BengaliFormat.formatTaka(summary.totalMessFood),
                            dotColor = ChartMessColor,
                            modifier = Modifier.weight(1f)
                        )
                        CompactTotalPill(
                            label = "অন্যান্য খরচ",
                            amount = BengaliFormat.formatTaka(summary.totalOtherExpenses),
                            dotColor = ChartOtherColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // 5. Goals Overview Section
        item {
            SectionHeaderRow(
                title = "আর্থিক লক্ষ্যসমূহ",
                actionLabel = "চার্ট ও বিস্তারিত",
                actionTag = "dashboard_view_charts_button",
                onAction = onOpenAnalytics
            )
        }

        item { EmergencyFundGoalCard(summary = summary) }
        item { LongTermGoalCard(summary = summary, showMilestones = true) }

        // 6. Recent Months Ledger Preview
        item {
            SectionHeaderRow(
                title = "সাম্প্রতিক মাসের হিসাব",
                actionLabel = "সব দেখুন",
                actionTag = "dashboard_view_all_records_button",
                onAction = onOpenRecords
            )
        }

        if (uiState.records.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "কোনো মাসের হিসাব নেই",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "নতুন মাস যোগ করে আপনার অনলাইন সঞ্চয়ের যাত্রা শুরু করুন।",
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

@Composable
private fun HeroStatChip(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB6E3D3),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SectionHeaderRow(
    title: String,
    actionLabel: String,
    actionTag: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
        TextButton(
            onClick = onAction,
            modifier = Modifier.testTag(actionTag)
        ) {
            Text(actionLabel)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
        }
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
        shape = RoundedCornerShape(20.dp),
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
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(data.accentColor.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = data.icon,
                        contentDescription = data.title,
                        tint = data.accentColor,
                        modifier = Modifier.size(18.dp)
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
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = data.amount,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = if (data.isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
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
            Spacer(modifier = Modifier.width(5.dp))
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
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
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
        shape = RoundedCornerShape(18.dp),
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = BengaliFormat.shortMonthName(record.month),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = BengaliFormat.toBengaliDigits((record.year % 100).toString().padStart(2, '0')),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = BengaliFormat.monthYearLabel(record.month, record.year),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "বেতন ${BengaliFormat.formatTaka(record.salary)} • জমানো ${BengaliFormat.formatTaka(record.totalKept)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (record.remainingBalance < 0L) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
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
