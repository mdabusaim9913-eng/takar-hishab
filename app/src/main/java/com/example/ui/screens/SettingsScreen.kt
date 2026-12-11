package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import com.example.ui.MoneyTrackerUiState
import com.example.ui.theme.ChampagneGoldAccent
import com.example.ui.theme.HeroGradientEnd
import com.example.ui.theme.HeroGradientStart
import com.example.ui.theme.OnlineStatusGreen
import com.example.util.BengaliFormat

@Composable
fun SettingsScreen(
    uiState: MoneyTrackerUiState,
    userDisplayName: String?,
    userEmail: String?,
    isOnlineCloudSession: Boolean = true,
    onSignOut: () -> Unit,
    onSavePlanSettings: (PlanSettings) -> Unit,
    onDownloadBackupJson: () -> Unit,
    onConfirmRestoreBackup: () -> Unit,
    onDownloadCsv: () -> Unit,
    onDownloadMonthPdf: (MonthlyRecord) -> Unit,
    onPrintMonthPdf: (MonthlyRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    val plan = uiState.planSettings
    var salaryText by remember(plan) { mutableStateOf(plan.monthlySalary.toString()) }
    var rentText by remember(plan) { mutableStateOf(plan.roomRent.toString()) }
    var messText by remember(plan) { mutableStateOf(plan.messFood.toString()) }
    var sentHomeText by remember(plan) { mutableStateOf(plan.sentHome.toString()) }
    var savingsText by remember(plan) { mutableStateOf(plan.savings.toString()) }
    var investmentText by remember(plan) { mutableStateOf(plan.investment.toString()) }
    var emergencyGoalText by remember(plan) { mutableStateOf(plan.emergencyFundGoal.toString()) }
    var longTermGoalText by remember(plan) { mutableStateOf(plan.longTermGoal.toString()) }

    var showRestoreWarningDialog by remember { mutableStateOf(false) }
    var showSignOutConfirmDialog by remember { mutableStateOf(false) }
    var selectedPdfIndex by remember(uiState.records.size) { mutableIntStateOf(0) }

    LaunchedEffect(uiState.records.size) {
        if (selectedPdfIndex > uiState.records.lastIndex) {
            selectedPdfIndex = 0
        }
    }

    val draftPlan = PlanSettings(
        monthlySalary = BengaliFormat.parseAmount(salaryText),
        roomRent = BengaliFormat.parseAmount(rentText),
        messFood = BengaliFormat.parseAmount(messText),
        sentHome = BengaliFormat.parseAmount(sentHomeText),
        savings = BengaliFormat.parseAmount(savingsText),
        investment = BengaliFormat.parseAmount(investmentText),
        emergencyFundGoal = BengaliFormat.parseAmount(emergencyGoalText).coerceAtLeast(1L),
        longTermGoal = BengaliFormat.parseAmount(longTermGoalText).coerceAtLeast(1L)
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "অ্যাকাউন্ট, পরিকল্পনা ও ব্যাকআপ",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "অনলাইন ক্লাউড অ্যাকাউন্ট, মাসিক বাজেট পরিকল্পনা এবং PDF ও ব্যাকআপ নিয়ন্ত্রণ",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Online Cloud Account & Owner Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cloud_account_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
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
                                    .size(48.dp)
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
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = ChampagneGoldAccent
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = userDisplayName?.takeIf { it.isNotBlank() } ?: "Google ব্যবহারকারী",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!userEmail.isNullOrBlank()) {
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (isOnlineCloudSession) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isOnlineCloudSession) OnlineStatusGreen else MaterialTheme.colorScheme.tertiary
                                        )
                                )
                                Text(
                                    text = if (isOnlineCloudSession) "অনলাইন" else "অফলাইন",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (isOnlineCloudSession) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isOnlineCloudSession) {
                                    "অনলাইন ক্লাউড সিঙ্ক সক্রিয়"
                                } else {
                                    "স্থানীয় (অফলাইন) মোড চালু আছে"
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isOnlineCloudSession) {
                                    "আপনার প্রতিটি মাসিক হিসাব ও পরিকল্পনা তাৎক্ষণিকভাবে ক্লাউডে নিরাপদে সংরক্ষিত হচ্ছে।"
                                } else {
                                    "সব হিসাব আপনার ফোনেই নিরাপদে সংরক্ষিত হচ্ছে। অনলাইন ক্লাউড সিঙ্ক ও AI চালু করতে GitHub Secrets-এ GOOGLE_SERVICES_JSON যোগ করে নতুন APK বিল্ড করুন।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = "মালিকের তথ্য",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Owner: Md Abu Saim",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "টাকার হিসাব — ব্যক্তিগত ক্লাউড আর্থিক ট্র্যাকার",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    if (isOnlineCloudSession) {
                        OutlinedButton(
                            onClick = { showSignOutConfirmDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("সাইন আউট করুন", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // 2. Plan Settings Card ("পরিকল্পনা বদলাও")
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_settings_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "পরিকল্পনা বদলাও",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "পরিকল্পনা বদলালে পুরোনো মাসের হিসাব বদলাবে না। শুধু নতুন মাস যোগ করার সময় এই সংখ্যাগুলো আগে থেকে বসে থাকবে।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    PlanAmountField("মাসিক বেতন (৳)", salaryText) { salaryText = it }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlanAmountField("রুম ভাড়া (৳)", rentText, Modifier.weight(1f)) { rentText = it }
                        PlanAmountField("মেস ও খাবার (৳)", messText, Modifier.weight(1f)) { messText = it }
                    }

                    PlanAmountField("বাড়িতে পাঠানো (৳)", sentHomeText) { sentHomeText = it }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlanAmountField("সঞ্চয় (৳)", savingsText, Modifier.weight(1f)) { savingsText = it }
                        PlanAmountField("বিনিয়োগ (৳)", investmentText, Modifier.weight(1f)) { investmentText = it }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Text(
                        text = "সঞ্চয়ের লক্ষ্যমাত্রা",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        PlanAmountField("জরুরি তহবিল লক্ষ্য (৳)", emergencyGoalText, Modifier.weight(1f)) {
                            emergencyGoalText = it
                        }
                        PlanAmountField("দীর্ঘমেয়াদী লক্ষ্য (৳)", longTermGoalText, Modifier.weight(1f)) {
                            longTermGoalText = it
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (draftPlan.plannedRemaining < 0L) {
                            MaterialTheme.colorScheme.errorContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "পরিকল্পনা অনুযায়ী মাসিক বাকি:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = BengaliFormat.formatTaka(draftPlan.plannedRemaining),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (draftPlan.plannedRemaining < 0L) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                }
                            )
                        }
                    }

                    Button(
                        onClick = { onSavePlanSettings(draftPlan) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_plan_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("পরিকল্পনা সংরক্ষণ করুন", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        // 3. Printable Monthly PDF Report Section
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_report_section_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.PictureAsPdf,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "মাসিক প্রিন্টযোগ্য PDF রিপোর্ট",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "যেকোনো মাসের সম্পূর্ণ খরচের বিবরণ, অতিরিক্ত খাত এবং সঞ্চয় সারসংক্ষেপসহ পরিষ্কার A4 PDF তৈরি করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (uiState.records.isEmpty()) {
                        Text(
                            text = "PDF রিপোর্ট তৈরি করার জন্য অন্তত একটি মাসের হিসাব থাকতে হবে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        val safeIdx = selectedPdfIndex.coerceIn(0, uiState.records.lastIndex)
                        val selectedRecord = uiState.records[safeIdx]

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.records.forEachIndexed { idx, rec ->
                                FilterChip(
                                    selected = idx == safeIdx,
                                    onClick = { selectedPdfIndex = idx },
                                    label = { Text(BengaliFormat.monthYearLabel(rec.month, rec.year)) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { onDownloadMonthPdf(selectedRecord) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_pdf_download_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.PictureAsPdf,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("PDF ডাউনলোড")
                            }
                            FilledTonalButton(
                                onClick = { onPrintMonthPdf(selectedRecord) },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_pdf_print_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Print,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("প্রিন্ট করুন")
                            }
                        }
                    }
                }
            }
        }

        // 4. Backup & Export Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("backup_export_card"),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "ব্যাকআপ ও এক্সপোর্ট",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "ক্লাউড সিঙ্কের পাশাপাশি চাইলে আপনার সব হিসাব JSON ব্যাকআপ বা Excel/Sheets-এর জন্য CSV ডাউনলোড করুন।",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = onDownloadBackupJson,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("backup_download_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Backup ডাউনলোড (JSON)", style = MaterialTheme.typography.labelLarge)
                    }

                    OutlinedButton(
                        onClick = { showRestoreWarningDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("backup_restore_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Restore,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Backup Restore (JSON)", style = MaterialTheme.typography.labelLarge)
                    }

                    FilledTonalButton(
                        onClick = onDownloadCsv,
                        enabled = uiState.records.isNotEmpty(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("csv_download_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TableChart,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("CSV ডাউনলোড (Excel / Sheets)", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }

    // Restore Confirmation Warning Dialog
    if (showRestoreWarningDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreWarningDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Warning,
                    contentDescription = "সতর্কতা",
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("ব্যাকআপ রিস্টোর করবেন?") },
            text = {
                Text(
                    "সতর্কতা: ব্যাকআপ রিস্টোর করলে আপনার বর্তমান ক্লাউডের সব মাসিক হিসাব এবং পরিকল্পনা মুছে গিয়ে ব্যাকআপ ফাইলের তথ্য বসে যাবে। এগিয়ে যেতে চান?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRestoreWarningDialog = false
                        onConfirmRestoreBackup()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_restore_backup_button")
                ) {
                    Text("হ্যাঁ, ফাইল নির্বাচন করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreWarningDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Sign-Out Confirmation Dialog
    if (showSignOutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = "সাইন আউট",
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("অ্যাকাউন্ট থেকে সাইন আউট করবেন?") },
            text = {
                Text("আপনার সব তথ্য অনলাইন ক্লাউডে সুরক্ষিত থাকবে। পুনরায় Google দিয়ে সাইন ইন করলেই সব হিসাব ফিরে পাবেন।")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutConfirmDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_sign_out_button")
                ) {
                    Text("হ্যাঁ, সাইন আউট")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirmDialog = false }) {
                    Text("বাতিল")
                }
            }
        )
    }
}

@Composable
private fun PlanAmountField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onValueChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            onValueChange(raw.filter { it.isDigit() || it in '০'..'৯' })
        },
        label = { Text(label) },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth()
    )
}
