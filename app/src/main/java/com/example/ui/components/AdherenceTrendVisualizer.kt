package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.DoseLog
import com.example.data.models.DoseStatus
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

data class DayAdherenceSummary(
    val dateLabel: String,
    val dayOfWeek: String,
    val dayTimestamp: Long,
    val aiVerifiedCount: Int,
    val trustSliderCount: Int,
    val missedCount: Int,
    val pendingCount: Int,
    val totalScheduled: Int,
    val logs: List<DoseLog>
) {
    val totalTaken: Int get() = aiVerifiedCount + trustSliderCount
    val adherencePercent: Int
        get() = if (totalScheduled > 0) ((totalTaken.toFloat() / totalScheduled) * 100).toInt().coerceIn(0, 100) else 100
}

@Composable
fun AdherenceTrendVisualizer(
    doseLogs: List<DoseLog>,
    modifier: Modifier = Modifier
) {
    var viewModeDays by remember { mutableIntStateOf(7) } // 7 or 14 days
    var selectedDayIndex by remember { mutableIntStateOf(-1) }

    // Generate day summaries for past N days
    val daySummaries = remember(doseLogs, viewModeDays) {
        val list = mutableListOf<DayAdherenceSummary>()
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)

        val daySdf = SimpleDateFormat("d MMM", Locale.getDefault())
        val dowSdf = SimpleDateFormat("EEE", Locale.getDefault())

        for (i in (viewModeDays - 1) downTo 0) {
            val dayCal = calendar.clone() as Calendar
            dayCal.add(Calendar.DAY_OF_YEAR, -i)
            val startOfDay = dayCal.timeInMillis
            val endOfDay = startOfDay + (24 * 3600 * 1000L) - 1

            val daysLogs = doseLogs.filter { log ->
                val logTime = log.takenTimeMillis ?: log.scheduledTimeMillis
                logTime in startOfDay..endOfDay
            }

            val aiCount = daysLogs.count { it.status == DoseStatus.TAKEN_AI_VERIFIED }
            val trustCount = daysLogs.count { it.status == DoseStatus.TAKEN_TRUST_SLIDER }
            val missedCount = daysLogs.count { it.status == DoseStatus.MISSED }
            val pendingCount = daysLogs.count { it.status == DoseStatus.PENDING }
            val total = (aiCount + trustCount + missedCount + pendingCount).coerceAtLeast(1)

            list.add(
                DayAdherenceSummary(
                    dateLabel = daySdf.format(dayCal.time),
                    dayOfWeek = dowSdf.format(dayCal.time),
                    dayTimestamp = startOfDay,
                    aiVerifiedCount = aiCount,
                    trustSliderCount = trustCount,
                    missedCount = missedCount,
                    pendingCount = pendingCount,
                    totalScheduled = total,
                    logs = daysLogs
                )
            )
        }
        list
    }

    // Default select latest day if none selected
    val activeSelectedDay = remember(selectedDayIndex, daySummaries) {
        if (selectedDayIndex in daySummaries.indices) {
            daySummaries[selectedDayIndex]
        } else {
            daySummaries.lastOrNull()
        }
    }

    val totalAiOverall = doseLogs.count { it.status == DoseStatus.TAKEN_AI_VERIFIED }
    val totalTrustOverall = doseLogs.count { it.status == DoseStatus.TAKEN_TRUST_SLIDER }
    val totalMissedOverall = doseLogs.count { it.status == DoseStatus.MISSED }
    val totalRecorded = (totalAiOverall + totalTrustOverall + totalMissedOverall).coerceAtLeast(1)
    val overallAdherenceRate = (((totalAiOverall + totalTrustOverall).toFloat() / totalRecorded) * 100).toInt().coerceIn(0, 100)

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth().testTag("adherence_trend_chart_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header with range toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BarChart,
                            contentDescription = null,
                            tint = SleekPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Adherence Trends",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "AI-Verified vs Trust Slider vs Missed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Range Selector (7D vs 14D)
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(2.dp)
                ) {
                    listOf(7 to "7 Days", 14 to "14 Days").forEach { (days, label) ->
                        val isSelected = viewModeDays == days
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) SleekPrimary else Color.Transparent,
                            modifier = Modifier.clickable {
                                viewModeDays = days
                                selectedDayIndex = -1
                            }
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Interactive Stacked Bar Chart
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                val availableWidth = constraints.maxWidth.toFloat()
                val availableHeight = constraints.maxHeight.toFloat()
                val barCount = daySummaries.size
                val barSpacing = availableWidth / barCount
                val barWidth = (barSpacing * 0.58f).coerceIn(12f, 32f)

                val colorAi = SleekSuccessGreen
                val colorTrust = SleekAccentAmber
                val colorMissed = SleekErrorRed
                val colorPending = MaterialTheme.colorScheme.outlineVariant
                val colorHighlight = SleekPrimary

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(daySummaries) {
                            detectTapGestures { offset ->
                                val tappedIndex = (offset.x / barSpacing).toInt().coerceIn(0, daySummaries.lastIndex)
                                selectedDayIndex = tappedIndex
                            }
                        }
                ) {
                    val chartHeight = size.height - 30f // Leave space for bottom labels
                    val maxVal = (daySummaries.maxOfOrNull { it.totalScheduled } ?: 4).coerceAtLeast(3).toFloat()

                    // Draw baseline
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.4f),
                        start = Offset(0f, chartHeight),
                        end = Offset(size.width, chartHeight),
                        strokeWidth = 1.5f
                    )

                    // Draw Grid guide lines
                    val stepCount = 3
                    for (s in 1..stepCount) {
                        val y = chartHeight - (chartHeight * (s.toFloat() / stepCount))
                        drawLine(
                            color = Color.LightGray.copy(alpha = 0.2f),
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = 1f
                        )
                    }

                    // Render Bars for each day
                    daySummaries.forEachIndexed { index, summary ->
                        val centerX = (index * barSpacing) + (barSpacing / 2f)
                        val left = centerX - (barWidth / 2f)

                        val isDaySelected = (index == selectedDayIndex) || (selectedDayIndex == -1 && index == daySummaries.lastIndex)

                        // Highlight background pillar for selected day
                        if (isDaySelected) {
                            drawRoundRect(
                                color = colorHighlight.copy(alpha = 0.12f),
                                topLeft = Offset(left - 4f, 0f),
                                size = Size(barWidth + 8f, chartHeight + 4f),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }

                        // Calculate heights
                        val totalUnits = summary.totalScheduled.toFloat()
                        val aiHeight = (summary.aiVerifiedCount / maxVal) * chartHeight
                        val trustHeight = (summary.trustSliderCount / maxVal) * chartHeight
                        val missedHeight = (summary.missedCount / maxVal) * chartHeight
                        val pendingHeight = (summary.pendingCount / maxVal) * chartHeight

                        var currentY = chartHeight

                        // 1. Draw AI segment (Bottom)
                        if (summary.aiVerifiedCount > 0) {
                            val segTop = currentY - aiHeight
                            drawRoundRect(
                                color = colorAi,
                                topLeft = Offset(left, segTop),
                                size = Size(barWidth, aiHeight),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            currentY = segTop
                        }

                        // 2. Draw Trust Slider segment
                        if (summary.trustSliderCount > 0) {
                            val segTop = currentY - trustHeight
                            drawRoundRect(
                                color = colorTrust,
                                topLeft = Offset(left, segTop),
                                size = Size(barWidth, trustHeight),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            currentY = segTop
                        }

                        // 3. Draw Missed segment
                        if (summary.missedCount > 0) {
                            val segTop = currentY - missedHeight
                            drawRoundRect(
                                color = colorMissed,
                                topLeft = Offset(left, segTop),
                                size = Size(barWidth, missedHeight),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                            currentY = segTop
                        }

                        // 4. Draw Pending segment
                        if (summary.pendingCount > 0) {
                            val segTop = currentY - pendingHeight
                            drawRoundRect(
                                color = colorPending,
                                topLeft = Offset(left, segTop),
                                size = Size(barWidth, pendingHeight),
                                cornerRadius = CornerRadius(4f, 4f)
                            )
                        }

                        // Draw selection marker pip at bottom
                        if (isDaySelected) {
                            drawCircle(
                                color = colorHighlight,
                                radius = 3.5f,
                                center = Offset(centerX, chartHeight + 22f)
                            )
                        }
                    }
                }

                // Overlay Day of Week & Date labels
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    daySummaries.forEachIndexed { index, summary ->
                        val isDaySelected = (index == selectedDayIndex) || (selectedDayIndex == -1 && index == daySummaries.lastIndex)
                        Text(
                            text = if (viewModeDays == 7) summary.dayOfWeek else summary.dateLabel.split(" ").firstOrNull() ?: "",
                            fontSize = 10.sp,
                            fontWeight = if (isDaySelected) FontWeight.Black else FontWeight.Normal,
                            color = if (isDaySelected) SleekPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { selectedDayIndex = index }
                        )
                    }
                }
            }

            // Categorized Legend Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendChip(color = SleekSuccessGreen, label = "AI-Verified ($totalAiOverall)")
                LegendChip(color = SleekAccentAmber, label = "Trust Slider ($totalTrustOverall)")
                LegendChip(color = SleekErrorRed, label = "Missed ($totalMissedOverall)")
            }

            // Interactive Day Detail Card
            if (activeSelectedDay != null) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.CalendarToday, contentDescription = null, tint = SleekPrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${activeSelectedDay.dayOfWeek}, ${activeSelectedDay.dateLabel}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (activeSelectedDay.adherencePercent >= 80) SuccessGreenContainer else AlertRed.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "${activeSelectedDay.adherencePercent}% Adherence",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeSelectedDay.adherencePercent >= 80) SuccessGreen else SleekErrorRed,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniMetricBox(
                                label = "AI Video",
                                value = "${activeSelectedDay.aiVerifiedCount}",
                                color = SleekSuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            MiniMetricBox(
                                label = "Trust Slider",
                                value = "${activeSelectedDay.trustSliderCount}",
                                color = SleekAccentAmber,
                                modifier = Modifier.weight(1f)
                            )
                            MiniMetricBox(
                                label = "Missed",
                                value = "${activeSelectedDay.missedCount}",
                                color = SleekErrorRed,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        if (activeSelectedDay.logs.isNotEmpty()) {
                            Text(
                                text = "Dose Logs: ${activeSelectedDay.logs.joinToString { "${it.medicationName} (${it.dosageAmount})" }}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendChip(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MiniMetricBox(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surface,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}
