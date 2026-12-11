package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TableChart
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.MonthlyRecord
import com.example.data.model.PlanSettings
import com.example.ui.MoneyTrackerUiState
import com.example.util.BengaliFormat

@Composable
fun SettingsScreen(
    uiState: MoneyTrackerUiState,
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
                text = "পরিকল্পনা ও ব্যাকআপ",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "মাসিক বাজেট পরিকল্পনা বদলান, মাসিক PDF রিপোর্ট তৈরি করুন এবং ডেটা ব্যাকআপ রাখুন",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // 1. Plan Settings Card ("পরিকল্পনা বদলাও")
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("plan_settings_card"),
                shape = RoundedCornerShape(20.dp),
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
                        style = MaterialTheme.typography.titleLarge,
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
                        style = MaterialTheme.typography.titleSmall,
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
                        shape = RoundedCornerShape(12.dp),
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
                                .padding(horizontal = 12.dp, vertical = 10.dp),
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
                                style = MaterialTheme.typography.titleMedium,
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

        // 2. Printable Monthly PDF Report Section
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pdf_report_section_card"),
                shape = RoundedCornerShape(20.dp),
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
                            style = MaterialTheme.typography.titleLarge,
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
                                shape = RoundedCornerShape(12.dp)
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
                                shape = RoundedCornerShape(12.dp)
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

        // 3. Backup & Export Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("backup_export_card"),
                shape = RoundedCornerShape(20.dp),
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
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "আপনার সব হিসাব JSON ফাইল হিসেবে নিরাপদে ব্যাকআপ রাখুন অথবা Excel/Google Sheets-এর জন্য CSV ডাউনলোড করুন।",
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

        // 4. Local Storage Status Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "অফলাইন ও স্থায়ী স্থানীয় সংরক্ষণ",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "সব হিসাব ফোনে স্থায়ীভাবে সংরক্ষিত থাকে এবং ইন্টারনেট ছাড়াই কাজ করে।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                    "সতর্কতা: ব্যাকআপ রিস্টোর করলে আপনার বর্তমানের সব মাসিক হিসাব এবং পরিকল্পনা মুছে গিয়ে ব্যাকআপ ফাইলের তথ্য বসে যাবে। এগিয়ে যেতে চান?"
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
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.fillMaxWidth()
    )
}
