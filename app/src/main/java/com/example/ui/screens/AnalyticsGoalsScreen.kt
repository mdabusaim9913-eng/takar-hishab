package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.MoneyTrackerUiState
import com.example.ui.components.EmergencyFundGoalCard
import com.example.ui.components.LongTermGoalCard
import com.example.ui.components.SalaryBreakdownDonutChart
import com.example.ui.components.SavingsInvestmentGrowthChart

@Composable
fun AnalyticsGoalsScreen(
    uiState: MoneyTrackerUiState,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("analytics_goals_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "লক্ষ্য ও বিশ্লেষণ",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "আপনার জরুরি তহবিল, ২০ লাখ টাকার মাইলফলক এবং মাসিক চার্ট",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            EmergencyFundGoalCard(summary = uiState.summary)
        }

        item {
            LongTermGoalCard(summary = uiState.summary, showMilestones = true)
        }

        item {
            SavingsInvestmentGrowthChart(records = uiState.records)
        }

        item {
            SalaryBreakdownDonutChart(records = uiState.records)
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}
