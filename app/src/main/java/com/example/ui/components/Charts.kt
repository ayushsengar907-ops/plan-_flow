package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

data class DayProductivityData(
    val dayLabel: String, // Mon, Tue, etc.
    val fullName: String, // Monday, Tuesday, etc.
    val completedCount: Int,
    val totalCount: Int,
    val isToday: Boolean = false
) {
    val percentage: Int
        get() = if (totalCount > 0) ((completedCount.toFloat() / totalCount) * 100).toInt() else 0
}

@Composable
fun WeekBarChart(
    days: List<DayProductivityData>,
    selectedDayIndex: Int,
    onDaySelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val animProgress = remember { Animatable(0f) }
    LaunchedEffect(days) {
        animProgress.snapTo(0f)
        animProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 800, easing = FastOutSlowInEasing)
        )
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        cornerRadius = 18.dp,
        tier = GlassTier.CARD
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Weekly Productivity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val weekPct = remember(days) {
                    val totalComp = days.sumOf { it.completedCount }
                    val totalAll = days.sumOf { it.totalCount }
                    if (totalAll > 0) ((totalComp.toFloat() / totalAll) * 100).toInt() else 0
                }
                GlassPill(
                    accentColor = MaterialTheme.colorScheme.primary,
                    isSelected = true
                ) {
                    Text(
                        text = "$weekPct% Avg",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Bars canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                val secondaryColor = MaterialTheme.colorScheme.tertiary
                val inactiveTrackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f)

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val count = days.size
                    if (count == 0) return@Canvas
                    val spacing = size.width / count
                    val barWidth = (spacing * 0.48f).coerceAtMost(36.dp.toPx())
                    val maxHeight = size.height - 24.dp.toPx()

                    days.forEachIndexed { i, dayData ->
                        val centerX = spacing * i + spacing / 2
                        val pct = dayData.percentage.toFloat() / 100f

                        // Background track
                        drawRoundRect(
                            color = inactiveTrackColor,
                            topLeft = Offset(centerX - barWidth / 2, 0f),
                            size = Size(barWidth, maxHeight),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )

                        // Colored progress bar (only when percentage > 0)
                        if (dayData.percentage > 0) {
                            val currentHeight = (maxHeight * pct * animProgress.value).coerceAtLeast(6.dp.toPx())
                            val barBrush = Brush.verticalGradient(
                                colors = if (dayData.isToday || i == selectedDayIndex) {
                                    listOf(secondaryColor, primaryColor)
                                } else {
                                    listOf(primaryColor.copy(alpha = 0.85f), primaryColor.copy(alpha = 0.5f))
                                },
                                startY = maxHeight - currentHeight,
                                endY = maxHeight
                            )

                            drawRoundRect(
                                brush = barBrush,
                                topLeft = Offset(centerX - barWidth / 2, maxHeight - currentHeight),
                                size = Size(barWidth, currentHeight),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                            )
                        }
                    }
                }
            }

            // Labels row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                days.forEachIndexed { index, day ->
                    val isSelected = index == selectedDayIndex
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onDaySelected(index) }
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = "${day.percentage}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .then(
                                    when {
                                        isSelected -> Modifier.background(
                                            brush = Brush.linearGradient(
                                                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)
                                            ),
                                            shape = CircleShape
                                        )
                                        day.isToday -> Modifier.glassSurface(
                                            shape = CircleShape,
                                            cornerRadiusDp = 16.dp,
                                            tier = GlassTier.ACCENT,
                                            accentColor = MaterialTheme.colorScheme.primary,
                                            isSelected = true,
                                            shadowElevation = 0.dp
                                        )
                                        else -> Modifier
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 11.sp,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else if (day.isToday) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}

data class PieSliceData(
    val label: String,
    val value: Float,
    val color: Color
)

@Composable
fun ProductivityPieChart(
    slices: List<PieSliceData>,
    totalTitle: String = "Total Tasks",
    modifier: Modifier = Modifier
) {
    val totalValue = slices.sumOf { it.value.toDouble() }.toFloat()
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(slices) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(900, easing = FastOutSlowInEasing))
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        cornerRadius = 18.dp,
        tier = GlassTier.CARD
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Monthly Productivity Breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier.size(190.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (totalValue <= 0f) {
                        // Empty ring
                        drawArc(
                            color = Color.LightGray.copy(alpha = 0.4f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 30.dp.toPx(), cap = StrokeCap.Round)
                        )
                        return@Canvas
                    }

                    var currentStartAngle = -90f
                    val strokeWidth = 32.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val arcSize = Size(diameter, diameter)
                    val topLeft = Offset(
                        (size.width - diameter) / 2,
                        (size.height - diameter) / 2
                    )

                    slices.forEach { slice ->
                        val sweep = (slice.value / totalValue) * 360f * animProgress.value
                        if (sweep > 0f) {
                            drawArc(
                                color = slice.color,
                                startAngle = currentStartAngle,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )
                            currentStartAngle += sweep
                        }
                    }
                }

                // Center text
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = totalValue.toInt().toString(),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = totalTitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Legend
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                slices.forEach { slice ->
                    val percentage = if (totalValue > 0f) ((slice.value / totalValue) * 100).toInt() else 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .background(slice.color, shape = CircleShape)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${slice.label} (${slice.value.toInt()} • $percentage%)",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

data class MonthProductivityPoint(
    val monthLabel: String, // Jan, Feb, etc.
    val percentage: Int, // 0 - 100
    val tasksCompleted: Int
)

@Composable
fun YearlyLineGraph(
    dataPoints: List<MonthProductivityPoint>,
    modifier: Modifier = Modifier
) {
    val animProgress = remember { Animatable(0f) }

    LaunchedEffect(dataPoints) {
        animProgress.snapTo(0f)
        animProgress.animateTo(1f, animationSpec = tween(1000, easing = FastOutSlowInEasing))
    }

    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        cornerRadius = 18.dp,
        tier = GlassTier.CARD
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Annual Productivity Trend",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                val avgPct = if (dataPoints.isNotEmpty()) dataPoints.map { it.percentage }.average().toInt() else 0
                GlassPill(
                    accentColor = MaterialTheme.colorScheme.tertiary,
                    isSelected = true
                ) {
                    Text(
                        text = "$avgPct% Yearly Avg",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val lineColor = MaterialTheme.colorScheme.primary
            val dotHaloColor = MaterialTheme.colorScheme.surface
            val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
            val fillGradient = remember(lineColor) {
                Brush.verticalGradient(
                    colors = listOf(lineColor.copy(alpha = 0.35f), Color.Transparent)
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (dataPoints.size < 2) return@Canvas

                    val w = size.width
                    val h = size.height - 20.dp.toPx()
                    val paddingX = 16.dp.toPx()
                    val usableW = w - (paddingX * 2)
                    val stepX = usableW / (dataPoints.size - 1)

                    // Draw grid reference lines (0%, 50%, 100%)
                    val y100 = 0f
                    val y50 = h / 2f
                    val y0 = h

                    drawLine(gridColor, Offset(paddingX, y100), Offset(w - paddingX, y100), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(paddingX, y50), Offset(w - paddingX, y50), strokeWidth = 1.dp.toPx())
                    drawLine(gridColor, Offset(paddingX, y0), Offset(w - paddingX, y0), strokeWidth = 1.dp.toPx())

                    val points = dataPoints.mapIndexed { index, dp ->
                        val x = paddingX + index * stepX
                        val normalized = (dp.percentage.coerceIn(0, 100).toFloat() / 100f) * animProgress.value
                        val y = h - (h * normalized)
                        Offset(x, y)
                    }

                    // Build path
                    val linePath = Path()
                    val fillPath = Path()

                    points.forEachIndexed { i, pt ->
                        if (i == 0) {
                            linePath.moveTo(pt.x, pt.y)
                            fillPath.moveTo(pt.x, h)
                            fillPath.lineTo(pt.x, pt.y)
                        } else {
                            // Smooth bezier curve
                            val prev = points[i - 1]
                            val midX = (prev.x + pt.x) / 2
                            linePath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                            fillPath.cubicTo(midX, prev.y, midX, pt.y, pt.x, pt.y)
                        }
                    }

                    // Close fill path
                    val lastPt = points.last()
                    fillPath.lineTo(lastPt.x, h)
                    fillPath.close()

                    // Draw gradient fill
                    drawPath(fillPath, brush = fillGradient)

                    // Draw line
                    drawPath(
                        path = linePath,
                        color = lineColor,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )

                    // Draw points
                    points.forEach { pt ->
                        drawCircle(color = dotHaloColor, radius = 5.dp.toPx(), center = pt)
                        drawCircle(color = lineColor, radius = 3.5.dp.toPx(), center = pt)
                    }
                }
            }

            // Month Labels
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dataPoints.forEach { pt ->
                    Text(
                        text = pt.monthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        maxLines = 1,
                        softWrap = false,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}
