package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CustomExpenseItem
import com.example.data.model.MonthlyRecord
import com.example.ui.theme.ChartOtherColor
import com.example.ui.theme.ChartSavingsColor
import com.example.util.BengaliFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthRecordEditorDialog(
    initialRecord: MonthlyRecord,
    isEditing: Boolean,
    errorMessage: String?,
    onClearError: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (MonthlyRecord) -> Unit
) {
    var selectedMonth by remember(initialRecord) { mutableIntStateOf(initialRecord.month) }
    var yearText by remember(initialRecord) { mutableStateOf(initialRecord.year.toString()) }
    var monthMenuExpanded by remember { mutableStateOf(false) }

    var salaryText by remember(initialRecord) { mutableStateOf(initialRecord.salary.toString()) }
    var rentText by remember(initialRecord) { mutableStateOf(initialRecord.rent.toString()) }
    var messText by remember(initialRecord) { mutableStateOf(initialRecord.messFood.toString()) }
    var sentHomeText by remember(initialRecord) { mutableStateOf(initialRecord.sentHome.toString()) }
    var savingsText by remember(initialRecord) { mutableStateOf(initialRecord.savings.toString()) }
    var investmentText by remember(initialRecord) { mutableStateOf(initialRecord.investment.toString()) }
    var leftoverText by remember(initialRecord) { mutableStateOf(initialRecord.leftoverToSavings.toString()) }
    var manualOtherText by remember(initialRecord) {
        mutableStateOf(
            if (initialRecord.customExpenses.isEmpty() && initialRecord.otherExpenses > 0L) {
                initialRecord.otherExpenses.toString()
            } else {
                "0"
            }
        )
    }
    var noteText by remember(initialRecord) { mutableStateOf(initialRecord.note) }

    val customExpenses = remember(initialRecord) {
        mutableStateListOf<CustomExpenseItem>().apply {
            addAll(initialRecord.customExpenses)
        }
    }

    // Inline custom expense entry state
    var newExpCategory by remember { mutableStateOf("যাতায়াত") }
    var newExpAmountText by remember { mutableStateOf("") }
    var newExpNote by remember { mutableStateOf("") }
    var customExpInlineError by remember { mutableStateOf<String?>(null) }

    // Live calculations
    val salary = BengaliFormat.parseAmount(salaryText)
    val rent = BengaliFormat.parseAmount(rentText)
    val mess = BengaliFormat.parseAmount(messText)
    val sentHome = BengaliFormat.parseAmount(sentHomeText)
    val savings = BengaliFormat.parseAmount(savingsText)
    val investment = BengaliFormat.parseAmount(investmentText)
    val leftoverToSavings = BengaliFormat.parseAmount(leftoverText)
    val manualOther = BengaliFormat.parseAmount(manualOtherText)
    val customTotal = customExpenses.sumOf { it.amount }
    val totalOther = if (customExpenses.isNotEmpty()) customTotal else manualOther

    val remainingBeforeLeftover = salary - rent - mess - sentHome - savings - investment - totalOther
    val finalRemaining = remainingBeforeLeftover - leftoverToSavings
    val totalKeptThisMonth = savings + leftoverToSavings + investment
    val hasDeficitWarning = remainingBeforeLeftover < 0L || finalRemaining < 0L

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .testTag("month_editor_dialog"),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (isEditing) "মাসের হিসাব সম্পাদনা" else "নতুন মাস যোগ করুন",
                            style = MaterialTheme.typography.titleLarge
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onDismiss) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "বন্ধ করুন"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                Surface(
                    tonalElevation = 3.dp,
                    shadowElevation = 6.dp,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("বাতিল")
                        }
                        Button(
                            onClick = {
                                val parsedYear = BengaliFormat.parseYear(yearText, 2026)
                                val finalExpensesList = if (customExpenses.isNotEmpty()) {
                                    customExpenses.toList()
                                } else if (manualOther > 0L) {
                                    listOf(
                                        CustomExpenseItem(
                                            category = "অন্যান্য",
                                            amount = manualOther,
                                            note = ""
                                        )
                                    )
                                } else {
                                    emptyList()
                                }
                                onSave(
                                    MonthlyRecord(
                                        id = initialRecord.id,
                                        month = selectedMonth,
                                        year = parsedYear,
                                        salary = salary,
                                        rent = rent,
                                        messFood = mess,
                                        sentHome = sentHome,
                                        savings = savings,
                                        investment = investment,
                                        leftoverToSavings = leftoverToSavings,
                                        otherExpenses = finalExpensesList.sumOf { it.amount },
                                        note = noteText.trim(),
                                        customExpenses = finalExpensesList
                                    )
                                )
                            },
                            modifier = Modifier
                                .weight(1.5f)
                                .height(50.dp)
                                .testTag("save_month_record_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Text("হিসাব সংরক্ষণ করুন", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Error banner (e.g. duplicate month/year)
                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Warning,
                                contentDescription = "ত্রুটি",
                                tint = MaterialTheme.colorScheme.error
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                // Live Balance Preview Card
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (hasDeficitWarning) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    },
                    border = BorderStroke(
                        1.dp,
                        if (hasDeficitWarning) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "বাকি টাকা (হিসাবের পর)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = BengaliFormat.formatTaka(finalRemaining),
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (finalRemaining < 0L) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "এই মাসে মোট জমানো",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = BengaliFormat.formatTaka(totalKeptThisMonth),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ChartSavingsColor
                                )
                            }
                        }

                        if (hasDeficitWarning) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Warning,
                                    contentDescription = "সতর্কতা",
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "সতর্কতা: খরচ ও বরাদ্দ বেতনের চেয়ে বেশি হয়েছে! বাকি টাকা ঋণাত্মক।",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                    }
                }

                // Month & Year Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ExposedDropdownMenuBox(
                        expanded = monthMenuExpanded,
                        onExpandedChange = { monthMenuExpanded = !monthMenuExpanded },
                        modifier = Modifier.weight(1.3f)
                    ) {
                        OutlinedTextField(
                            value = BengaliFormat.monthName(selectedMonth),
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("মাস") },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthMenuExpanded)
                            },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = monthMenuExpanded,
                            onDismissRequest = { monthMenuExpanded = false }
                        ) {
                            BengaliFormat.bengaliMonths.forEachIndexed { idx, name ->
                                DropdownMenuItem(
                                    text = { Text(name) },
                                    onClick = {
                                        selectedMonth = idx + 1
                                        monthMenuExpanded = false
                                        onClearError()
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = yearText,
                        onValueChange = {
                            yearText = it
                            onClearError()
                        },
                        label = { Text("বছর") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(0.9f)
                    )
                }

                // Salary & Primary Fixed Plan Fields
                Text(
                    text = "বেতন ও নিয়মিত খাতসমূহ",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                AmountInputField(
                    label = "মাসিক বেতন (৳)",
                    value = salaryText,
                    onValueChange = { salaryText = it },
                    tag = "input_salary"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AmountInputField(
                        label = "রুম ভাড়া (৳)",
                        value = rentText,
                        onValueChange = { rentText = it },
                        modifier = Modifier.weight(1f),
                        tag = "input_rent"
                    )
                    AmountInputField(
                        label = "মেস ও খাবার (৳)",
                        value = messText,
                        onValueChange = { messText = it },
                        modifier = Modifier.weight(1f),
                        tag = "input_mess"
                    )
                }

                AmountInputField(
                    label = "বাড়িতে পাঠানো (৳)",
                    value = sentHomeText,
                    onValueChange = { sentHomeText = it },
                    tag = "input_sent_home"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AmountInputField(
                        label = "নিয়মিত সঞ্চয় (৳)",
                        value = savingsText,
                        onValueChange = { savingsText = it },
                        modifier = Modifier.weight(1f),
                        tag = "input_savings"
                    )
                    AmountInputField(
                        label = "বিনিয়োগ (৳)",
                        value = investmentText,
                        onValueChange = { investmentText = it },
                        modifier = Modifier.weight(1f),
                        tag = "input_investment"
                    )
                }

                // Custom Expense Category Tracker Section
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "অন্যান্য অতিরিক্ত খরচের খাত",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "মোট: ${BengaliFormat.formatTaka(totalOther)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ChartOtherColor
                            )
                        }

                        Text(
                            text = "যাতায়াত, কেনাকাটা, চিকিৎসা বা যেকোনো কাস্টম খাত যোগ করুন:",
                            style = MaterialTheme.typography.bodySmall,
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
                                    selected = newExpCategory == preset,
                                    onClick = { newExpCategory = preset },
                                    label = { Text(preset) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newExpCategory,
                                onValueChange = {
                                    newExpCategory = it
                                    customExpInlineError = null
                                },
                                label = { Text("খরচের খাত") },
                                singleLine = true,
                                modifier = Modifier.weight(1.2f)
                            )
                            OutlinedTextField(
                                value = newExpAmountText,
                                onValueChange = {
                                    newExpAmountText = it
                                    customExpInlineError = null
                                },
                                label = { Text("টাকা (৳)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(0.9f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newExpNote,
                                onValueChange = { newExpNote = it },
                                label = { Text("সংক্ষিপ্ত বিবরণ (ঐচ্ছিক)") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            FilledTonalButton(
                                onClick = {
                                    val amt = BengaliFormat.parseAmount(newExpAmountText)
                                    val cat = newExpCategory.trim()
                                    if (cat.isEmpty()) {
                                        customExpInlineError = "খরচের খাতের নাম লিখুন।"
                                    } else if (amt <= 0L) {
                                        customExpInlineError = "সঠিক টাকার পরিমাণ লিখুন।"
                                    } else {
                                        customExpenses.add(
                                            CustomExpenseItem(
                                                category = cat,
                                                amount = amt,
                                                note = newExpNote.trim()
                                            )
                                        )
                                        manualOtherText = "0"
                                        newExpAmountText = ""
                                        newExpNote = ""
                                        customExpInlineError = null
                                    }
                                },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("add_custom_expense_item_button"),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("যোগ")
                            }
                        }

                        if (customExpInlineError != null) {
                            Text(
                                text = customExpInlineError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }

                        if (customExpenses.isNotEmpty()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                customExpenses.forEachIndexed { idx, item ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = item.category,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                                if (item.note.isNotBlank()) {
                                                    Text(
                                                        text = item.note,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = BengaliFormat.formatTaka(item.amount),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = ChartOtherColor
                                                )
                                                IconButton(
                                                    onClick = { customExpenses.removeAt(idx) },
                                                    modifier = Modifier.size(40.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Filled.Delete,
                                                        contentDescription = "খরচ মুছুন",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            // Optional direct lump-sum "অন্যান্য খরচ" when user doesn't split into items
                            AmountInputField(
                                label = "সরাসরি অন্যান্য খরচ (৳) (খাত না দিলে)",
                                value = manualOtherText,
                                onValueChange = { manualOtherText = it },
                                tag = "input_other_expenses"
                            )
                        }
                    }
                }

                // Leftover Money Moved to Savings Section
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "বেঁচে যাওয়া টাকা → সঞ্চয়ে",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "উদ্বৃত্ত: ${BengaliFormat.formatTaka(remainingBeforeLeftover)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        AmountInputField(
                            label = "বেঁচে যাওয়া টাকা → সঞ্চয়ে (৳)",
                            value = leftoverText,
                            onValueChange = { leftoverText = it },
                            tag = "input_leftover_to_savings"
                        )

                        Button(
                            onClick = {
                                val movable = remainingBeforeLeftover.coerceAtLeast(0L)
                                leftoverText = movable.toString()
                            },
                            enabled = remainingBeforeLeftover > 0L,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("move_all_leftover_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Savings,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "বাকি পুরোটা সঞ্চয়ে নাও (${BengaliFormat.formatTaka(remainingBeforeLeftover.coerceAtLeast(0L))})",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }

                // Note Field
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("মাসের নোট (ঐচ্ছিক)") },
                    placeholder = { Text("যেমন: বিনিয়োগ করা হয়নি, শুধু সঞ্চয়") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_note")
                )

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun AmountInputField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    tag: String = ""
) {
    OutlinedTextField(
        value = value,
        onValueChange = { raw ->
            // Allow digits (both ASCII and Bengali) cleanly
            val filtered = raw.filter { it.isDigit() || it in '০'..'৯' }
            onValueChange(filtered)
        },
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier
            .fillMaxWidth()
            .then(if (tag.isNotEmpty()) Modifier.testTag(tag) else Modifier)
    )
}
