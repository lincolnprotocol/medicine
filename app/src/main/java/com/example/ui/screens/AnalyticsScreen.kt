package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.DoseLog
import com.example.data.models.DoseStatus
import com.example.data.models.Medication
import com.example.ui.components.AdherenceTrendVisualizer
import com.example.ui.theme.*

@Composable
fun AnalyticsScreen(
    medications: List<Medication>,
    doseLogs: List<DoseLog>,
    onPurgeAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    val totalScheduled = doseLogs.size.coerceAtLeast(1)
    val takenAi = doseLogs.count { it.status == DoseStatus.TAKEN_AI_VERIFIED }
    val takenTrust = doseLogs.count { it.status == DoseStatus.TAKEN_TRUST_SLIDER }
    val totalTaken = takenAi + takenTrust
    val adherencePercent = ((totalTaken.toFloat() / totalScheduled) * 100).toInt()

    val aiFraction = if (totalTaken > 0) takenAi.toFloat() / totalTaken else 0.7f
    val trustFraction = if (totalTaken > 0) takenTrust.toFloat() / totalTaken else 0.3f

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp)
    ) {
        item {
            Text(
                text = "Adherence & LegalTech Telemetry",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }

        // Overall Adherence Score Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Acute Adherence Rate",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$adherencePercent%",
                                style = MaterialTheme.typography.displayMedium,
                                fontWeight = FontWeight.Black,
                                color = BrandTealPrimary
                            )
                        }

                        Surface(
                            shape = CircleShape,
                            color = SuccessGreenContainer,
                            modifier = Modifier.size(54.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier
                                    .padding(14.dp)
                                    .size(28.dp)
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { adherencePercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(5.dp)),
                        color = BrandTealPrimary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Text(
                        text = "$totalTaken of $totalScheduled prescribed acute doses taken on schedule.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Trust Slider vs AI Verification Breakdown
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Verification Method Split",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // AI Camera Box
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = BrandTealContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "AI Video Check",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandOnTealContainer
                                )
                                Text(
                                    text = "$takenAi doses",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = BrandOnTealContainer
                                )
                                Text(
                                    text = "${(aiFraction * 100).toInt()}% of total",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = BrandOnTealContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        // Trust Slider Box
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = AccentAmberLight,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Trust Slider",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF332000)
                                )
                                Text(
                                    text = "$takenTrust doses",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Black,
                                    color = Color(0xFF332000)
                                )
                                Text(
                                    text = "${(trustFraction * 100).toInt()}% of total",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFF332000).copy(alpha = 0.8f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Visual Adherence Trends Chart
        item {
            AdherenceTrendVisualizer(doseLogs = doseLogs)
        }

        // PDPA Compliance Status
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = BrandTealPrimary
                        )
                        Text(
                            text = "Singapore PDPA & Zero-Retention Status",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "• All camera video frames discarded immediately upon AI feature extraction.\n• Encrypted local SQLite Room database on-device.\n• Automatic purge policy ready on acute regimen conclusion.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Data Purge Button
        item {
            Button(
                onClick = onPurgeAllData,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("manual_purge_data_btn"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AlertRed)
            ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Purge Acute Medical Data (PDPA Right to Erasure)", fontWeight = FontWeight.Bold)
            }
        }
    }
}
