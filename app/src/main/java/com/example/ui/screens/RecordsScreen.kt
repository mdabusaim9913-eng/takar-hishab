package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.CustomExpenseItem
import com.example.data.model.MonthlyRecord
import com.example.ui.MoneyTrackerUiState
import com.example.ui.theme.ChartInvestmentColor
import com.example.ui.theme.ChartOtherColor
import com.example.ui.theme.ChartSavingsColor
import com.example.util.BengaliFormat

@Composable
fun RecordsScreen(
    uiState: MoneyTrackerUiState,
    onAddNewMonth: () -> Unit,
    onEditRecord: (MonthlyRecord) -> Unit,
    onDeleteRecord: (MonthlyRecord) -> Unit,
    onQuickAddExpense: (MonthlyRecord, CustomExpenseItem) -> Unit,
    onExportPdf: (MonthlyRecord) -> Unit,
    modifier: Modifier = Modifier
) {
    var recordPendingDelete by remember { mutableStateOf<MonthlyRecord?>(null) }
    var recordForQuickExpense by remember { mutableStateOf<MonthlyRecord?>(null) }

    if (uiState.records.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("empty_records_state"),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_empty_records_1796993060932),
                    contentDescription = stringResource(R.string.cd_empty_illustration),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 240.dp, height = 180.dp)
                        .clip(RoundedCornerShape(24.dp))
                )
                Spacer(modifier = Modifier.height(20.dp))
                Text(
                    text = stringResource(R.string.empty_records_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.empty_records_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(22.dp))
                Button(
                    onClick = onAddNewMonth,
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("empty_add_month_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("প্রথম মাস যোগ করুন", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    } else {
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .testTag("records_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "মাসিক হিসাবের তালিকা",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "মোট ${BengaliFormat.formatNumber(uiState.records.size.toLong())}টি মাসের রেকর্ড সংরক্ষিত",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onAddNewMonth,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("records_add_month_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("নতুন মাস")
                    }
                }
            }

            items(uiState.records, key = { it.id }) { record ->
                MonthlyRecordCard(
                    record = record,
                    onEdit = { onEditRecord(record) },
                    onDeleteClick = { recordPendingDelete = record },
                    onQuickAddExpenseClick = { recordForQuickExpense = record },
                    onExportPdf = { onExportPdf(record) }
                )
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    // Delete Confirmation Dialog
    recordPendingDelete?.let { rec ->
        AlertDialog(
            onDismissRequest = { recordPendingDelete = null },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
            },
            title = { Text("হিসাব মুছে ফেলবেন?") },
            text = {
                Text(
                    "${BengaliFormat.monthYearLabel(rec.month, rec.year)} মাসের সম্পূর্ণ হিসাব এবং এর অন্যান্য খরচের বিবরণ স্থায়ীভাবে মুছে যাবে। আপনি কি নিশ্চিত?"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRecord(rec)
                        recordPendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("confirm_delete_record_button")
                ) {
                    Text("হ্যাঁ, মুছুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { recordPendingDelete = null }) {
                    Text("বাতিল")
                }
            }
        )
    }

    // Quick Add Custom Variable Expense Dialog
    recordForQuickExpense?.let { rec ->
        QuickAddExpenseDialog(
            record = rec,
            onDismiss = { recordForQuickExpense = null },
            onAdd = { item ->
                onQuickAddExpense(rec, item)
                recordForQuickExpense = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MonthlyRecordCard(
    record: MonthlyRecord,
    onEdit: () -> Unit,
    onDeleteClick: () -> Unit,
    onQuickAddExpenseClick: () -> Unit,
    onExportPdf: () -> Unit
) {
    val hasWarning = record.hasDeficitWarning

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("monthly_record_card_${record.year}_${record.month}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        border = BorderStroke(
            width = if (hasWarning) 1.5.dp else 1.dp,
            color = if (hasWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outlineVariant
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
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
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "বেতন: ${BengaliFormat.formatTaka(record.salary)} • জমানো: ${BengaliFormat.formatTaka(record.totalKept)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (record.remainingBalance < 0L) {
                        MaterialTheme.colorScheme.errorContainer
                    } else if (record.remainingBalance > 0L) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = "বাকি টাকা",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (record.remainingBalance < 0L) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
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
                }
            }

            if (hasWarning) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Warning,
                            contentDescription = "সতর্কতা",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "সতর্কতা: এই মাসে খরচ ও বরাদ্দ বেতনের চেয়ে বেশি হয়েছে!",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(10.dp))

            // Structured 2-column financial grid
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecordMetricLine("রুম ভাড়া", BengaliFormat.formatTaka(record.rent))
                    RecordMetricLine("মেস ও খাবার", BengaliFormat.formatTaka(record.messFood))
                    RecordMetricLine("বাড়িতে পাঠানো", BengaliFormat.formatTaka(record.sentHome))
                    RecordMetricLine("অন্যান্য খরচ", BengaliFormat.formatTaka(record.effectiveOtherExpenses))
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    RecordMetricLine(
                        "নিয়মিত সঞ্চয়",
                        BengaliFormat.formatTaka(record.savings),
                        highlightColor = ChartSavingsColor
                    )
                    RecordMetricLine(
                        "বেঁচে যাওয়া → সঞ্চয়ে",
                        BengaliFormat.formatTaka(record.leftoverToSavings),
                        highlightColor = ChartSavingsColor
                    )
                    RecordMetricLine(
                        "বিনিয়োগ",
                        BengaliFormat.formatTaka(record.investment),
                        highlightColor = ChartInvestmentColor
                    )
                    RecordMetricLine(
                        "মোট জমানো",
                        BengaliFormat.formatTaka(record.totalKept),
                        highlightColor = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // Custom Variable Expense Category Tracker Chips
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Category,
                                contentDescription = null,
                                tint = ChartOtherColor,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "অতিরিক্ত খরচের খাত",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        TextButton(
                            onClick = onQuickAddExpenseClick,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("quick_add_expense_${record.year}_${record.month}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                            Text("খরচ যোগ", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (record.customExpenses.isEmpty()) {
                        Text(
                            text = "যাতায়াত, কেনাকাটা বা চিকিৎসার মতো অতিরিক্ত খরচ যোগ করতে '+ খরচ যোগ' চাপুন।",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Spacer(modifier = Modifier.height(6.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            record.customExpenses.forEach { exp ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ChartOtherColor.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, ChartOtherColor.copy(alpha = 0.28f))
                                ) {
                                    val noteSuffix = if (exp.note.isNotBlank()) " (${exp.note})" else ""
                                    Text(
                                        text = "${exp.category}: ${BengaliFormat.formatTaka(exp.amount)}$noteSuffix",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Note box
            if (record.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "নোট: ${record.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Touch-friendly action buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("edit_record_${record.year}_${record.month}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("সম্পাদনা", style = MaterialTheme.typography.labelMedium)
                }

                FilledTonalButton(
                    onClick = onExportPdf,
                    modifier = Modifier
                        .weight(1.1f)
                        .height(48.dp)
                        .testTag("pdf_record_${record.year}_${record.month}"),
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF রিপোর্ট", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onDeleteClick,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("delete_record_${record.year}_${record.month}"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "মুছুন",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RecordMetricLine(
    label: String,
    value: String,
    highlightColor: androidx.compose.ui.graphics.Color? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = highlightColor ?: MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun QuickAddExpenseDialog(
    record: MonthlyRecord,
    onDismiss: () -> Unit,
    onAdd: (CustomExpenseItem) -> Unit
) {
    var category by remember { mutableStateOf("যাতায়াত") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "অতিরিক্ত খরচ যোগ করুন",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = BengaliFormat.monthYearLabel(record.month, record.year),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "খাত নির্বাচন করুন বা নিচে লিখুন:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BengaliFormat.presetExpenseCategories.forEach { preset ->
                        FilterChip(
                            selected = category == preset,
                            onClick = { category = preset },
                            label = { Text(preset) }
                        )
                    }
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("খরচের খাত (কাস্টম লিখতে পারেন)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = amountText,
                    onValueChange = {
                        amountText = it
                        errorText = null
                    },
                    label = { Text("টাকার পরিমাণ (৳)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorText != null) {
                    Text(
                        text = errorText!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = BengaliFormat.parseAmount(amountText)
                    val trimmedCat = category.trim()
                    if (trimmedCat.isEmpty()) {
                        errorText = "খরচের খাতের নাম লিখুন।"
                    } else if (amount <= 0L) {
                        errorText = "সঠিক টাকার পরিমাণ দিন।"
                    } else {
                        onAdd(
                            CustomExpenseItem(
                                category = trimmedCat,
                                amount = amount,
                                note = note.trim()
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("confirm_quick_expense_button")
            ) {
                Text("যোগ করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("বাতিল")
            }
        }
    )
}
