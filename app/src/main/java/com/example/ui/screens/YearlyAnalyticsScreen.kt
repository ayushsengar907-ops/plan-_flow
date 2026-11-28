package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.YearlyLineGraph
import com.example.ui.viewmodel.PlannerViewModel
import java.util.Calendar

@Composable
fun YearlyAnalyticsScreen(
    viewModel: PlannerViewModel,
    modifier: Modifier = Modifier
) {
    val selectedCal by viewModel.selectedCalendar.collectAsState()
    val allTasks by viewModel.tasks.collectAsState()

    val currentYear = selectedCal.get(Calendar.YEAR)

    val yearlyDataPoints = remember(allTasks, selectedCal) {
        viewModel.getYearlyProductivityData(allTasks, selectedCal)
    }

    val totalAnnualTasks = remember(allTasks, currentYear) {
        allTasks.count { it.date.startsWith("$currentYear-") }
    }
    val totalAnnualCompleted = remember(allTasks, currentYear) {
        allTasks.count { it.date.startsWith("$currentYear-") && it.isCompleted }
    }
    val annualAvgPct = if (totalAnnualTasks > 0) {
        ((totalAnnualCompleted.toFloat() / totalAnnualTasks) * 100).toInt()
    } else 0

    val bestMonth = remember(yearlyDataPoints) {
        yearlyDataPoints.maxByOrNull { it.percentage }?.takeIf { it.percentage > 0 }?.monthLabel ?: "N/A"
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .testTag("yearly_analytics_screen"),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Year Selector Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        val cal = selectedCal.clone() as Calendar
                        cal.add(Calendar.YEAR, -1)
                        viewModel.selectDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous Year")
                    }
                    Column {
                        Text(
                            text = "Year $currentYear Overview",
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Updated live from your planner",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = {
                        val cal = selectedCal.clone() as Calendar
                        cal.add(Calendar.YEAR, 1)
                        viewModel.selectDate(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "Next Year")
                    }
                }
            }
        }

        // Yearly Line Graph Chart (Jan - Dec)
        item {
            YearlyLineGraph(
                dataPoints = yearlyDataPoints
            )
        }

        // KPI Summary Cards
        item {
            Text(
                text = "Annual Performance Insights",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnalyticsKpiCard(
                    title = "Avg Productivity",
                    value = "$annualAvgPct%",
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )

                AnalyticsKpiCard(
                    title = "Best Month",
                    value = bestMonth,
                    icon = Icons.Default.WorkspacePremium,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AnalyticsKpiCard(
                    title = "Completed Tasks",
                    value = "$totalAnnualCompleted / $totalAnnualTasks",
                    icon = Icons.Default.CheckCircle,
                    color = Color(0xFF10B981),
                    modifier = Modifier.weight(1f)
                )

                val activeMonthsCount = yearlyDataPoints.count { it.tasksCompleted > 0 }
                AnalyticsKpiCard(
                    title = "Active Months",
                    value = "$activeMonthsCount / 12",
                    icon = Icons.Default.CalendarMonth,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Monthly Breakdown List
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "12-Month Detailed Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    yearlyDataPoints.forEach { pt ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = pt.monthLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.width(44.dp)
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 12.dp)
                                    .height(8.dp)
                                    .background(
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                                        shape = RoundedCornerShape(4.dp)
                                    )
                            ) {
                                if (pt.percentage > 0) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth(pt.percentage.toFloat() / 100f)
                                            .height(8.dp),
                                        shape = RoundedCornerShape(4.dp),
                                        color = if (pt.percentage >= 70) Color(0xFF10B981) else MaterialTheme.colorScheme.primary
                                    ) {}
                                }
                            }
                            Text(
                                text = "${pt.percentage}% (${pt.tasksCompleted} tasks)",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AnalyticsKpiCard(
    title: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = color.copy(alpha = 0.15f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
