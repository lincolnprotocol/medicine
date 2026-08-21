package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.models.AgeTier
import com.example.ui.haptics.UnifiedHapticFeedbackService
import com.example.ui.theme.*
import java.text.DecimalFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessibilitySettingsScreen(
    currentAgeTier: AgeTier,
    currentFontScale: Float,
    onFontScaleChange: (Float) -> Unit,
    onResetToDefault: () -> Unit,
    onAgeTierChange: (AgeTier) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scrollState = rememberScrollState()
    val recommendedScale = getRecommendedFontScaleForAge(currentAgeTier)
    val df = remember { DecimalFormat("0.00") }

    // Contrast calculations for active theme
    val bgColor = MaterialTheme.colorScheme.surface
    val textColor = MaterialTheme.colorScheme.onSurface
    val contrastRatio = remember(bgColor, textColor) {
        calculateContrastRatio(textColor, bgColor)
    }
    val isWcagAaa = contrastRatio >= 7.0f
    val isWcagAa = contrastRatio >= 4.5f

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("accessibility_settings_screen"),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Accessibility & Vision",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    // Reset to Recommended Baseline Button
                    TextButton(
                        onClick = {
                            UnifiedHapticFeedbackService.performMilestoneClick(context, 50)
                            onResetToDefault()
                        },
                        modifier = Modifier.testTag("reset_font_scale_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.RestartAlt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = SleekPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Reset Default",
                            fontWeight = FontWeight.Bold,
                            color = SleekPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Header Info Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SleekPrimary.copy(alpha = 0.08f),
                border = BorderStroke(1.dp, SleekPrimary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = SleekPrimary,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FormatSize,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.padding(10.dp)
                        )
                    }

                    Column {
                        Text(
                            text = "Adaptive Font & Contrast Engine",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SleekPrimary
                        )
                        Text(
                            text = "Adjust text magnification in real-time. Changes apply instantly across the whole application.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Real-Time Font Scale Slider Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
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
                        Column {
                            Text(
                                text = "GLOBAL FONT SCALING",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = "${df.format(currentFontScale)}x Multiplier",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Black,
                                color = SleekPrimary
                            )
                        }

                        // Age Recommendation Pill
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (kotlin.math.abs(currentFontScale - recommendedScale) < 0.05f) {
                                SleekSuccessGreen.copy(alpha = 0.15f)
                            } else {
                                SleekAccentAmber.copy(alpha = 0.15f)
                            }
                        ) {
                            Text(
                                text = if (kotlin.math.abs(currentFontScale - recommendedScale) < 0.05f) {
                                    "✓ Age Optimal"
                                } else {
                                    "Target: ${df.format(recommendedScale)}x"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (kotlin.math.abs(currentFontScale - recommendedScale) < 0.05f) {
                                    SleekSuccessGreen
                                } else {
                                    Color(0xFF825500)
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }

                    // Slider Component
                    Slider(
                        value = currentFontScale,
                        onValueChange = { newValue ->
                            val stepped = (kotlin.math.round(newValue * 20f) / 20f).coerceIn(0.75f, 1.60f)
                            onFontScaleChange(stepped)
                            UnifiedHapticFeedbackService.performHoldProgression(context, (stepped - 0.75f) / 0.85f)
                        },
                        valueRange = 0.75f..1.60f,
                        steps = 16,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("font_scale_slider")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "A (0.75x Compact)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "1.00x",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "A (1.60x Large)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = SleekPrimary
                        )
                    }

                    // Preset Quick-Jump Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            0.85f to "Compact",
                            1.00f to "Standard",
                            1.25f to "Enlarged",
                            1.50f to "Maximum"
                        ).forEach { (presetVal, label) ->
                            val isCurrent = kotlin.math.abs(currentFontScale - presetVal) < 0.04f
                            OutlinedButton(
                                onClick = {
                                    UnifiedHapticFeedbackService.performMilestoneClick(context, 50)
                                    onFontScaleChange(presetVal)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                colors = if (isCurrent) ButtonDefaults.outlinedButtonColors(containerColor = SleekPrimary.copy(alpha = 0.15f)) else ButtonDefaults.outlinedButtonColors(),
                                border = BorderStroke(if (isCurrent) 1.5.dp else 1.dp, if (isCurrent) SleekPrimary else MaterialTheme.colorScheme.outlineVariant),
                                contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isCurrent) SleekPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Live Interactive Preview Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, SleekPrimary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "LIVE UI PREVIEW",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SleekPrimary
                        )

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isWcagAaa) SleekSuccessGreen.copy(alpha = 0.15f) else SleekAccentAmber.copy(alpha = 0.15f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isWcagAaa) SleekSuccessGreen else SleekAccentAmber,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = if (isWcagAaa) "WCAG AAA Compliant (${DecimalFormat("0.0").format(contrastRatio)}:1)" else "WCAG AA Compliant",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isWcagAaa) SleekSuccessGreen else Color(0xFF825500)
                                )
                            }
                        }
                    }

                    // Simulated Medication Card inside Preview
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Amoxicillin Trihydrate",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(shape = RoundedCornerShape(6.dp), color = SleekPrimary) {
                                    Text(
                                        text = "500 mg",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Take 1 capsule 3 times daily after food. Complete the full 7-day course.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Scheduled: 08:00 AM • Morning Dose",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Ready to Take",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SleekSuccessGreen
                                )
                            }
                        }
                    }
                }
            }

            // Age Tier Baseline Synchronization
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "AGE TIER RECOMMENDATION",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    listOf(
                        AgeTier.CHILDREN to ("Junior (Under 18)" to "Friendly, non-overstimulating spacing • 1.00x base"),
                        AgeTier.ADULT to ("Adult (18 - 64)" to "Crisp, information-dense M3 standard • 1.00x base"),
                        AgeTier.SENIOR to ("Senior (65+)" to "Enlarged fonts, high contrast & 56dp touch targets • 1.25x base")
                    ).forEach { (tier, pair) ->
                        val (title, subtitle) = pair
                        val isSelected = currentAgeTier == tier
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) SleekPrimary.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) SleekPrimary else MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onAgeTierChange(tier)
                                    onFontScaleChange(getRecommendedFontScaleForAge(tier))
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                RadioButton(
                                    selected = isSelected,
                                    onClick = {
                                        onAgeTierChange(tier)
                                        onFontScaleChange(getRecommendedFontScaleForAge(tier))
                                    }
                                )
                                Column {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
