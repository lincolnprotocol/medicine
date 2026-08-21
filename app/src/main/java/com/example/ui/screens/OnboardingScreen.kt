package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

data class OnboardingStep(
    val title: String,
    val subtitle: String,
    val description: String,
    val icon: ImageVector,
    val highlightColor: Color,
    val bulletPoints: List<String>
)

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onFinish() }

    val steps = listOf(
        OnboardingStep(
            title = "Personalized Acute Regimens",
            subtitle = "Custom Dosage & Strict Antibiotic Timing",
            description = "Easily add your prescription or adjust tablet/mg dosage amounts at any time. Acute regimens run for fixed courses to eliminate infection without relapse.",
            icon = Icons.Default.Medication,
            highlightColor = SleekPrimary,
            bulletPoints = listOf(
                "Adjust dosage amounts and frequency anytime from medication cards",
                "Built-in acute presets for antibiotics and fever relief",
                "Automated reminders with open and closing ingestion windows"
            )
        ),
        OnboardingStep(
            title = "Two Ingestion Verification Modes",
            subtitle = "Gemini AI Camera vs. Honor-System Trust Gestures",
            description = "Choose how you log each dose based on your routine and privacy needs.",
            icon = Icons.Default.Verified,
            highlightColor = SleekAccentAmber,
            bulletPoints = listOf(
                "AI Camera: Multimodal video frame screening of pill ingestion",
                "Hold-to-Verify (3s): Fast off-camera confirmation with sustained press & haptic feedback",
                "Alternative Gestures: Slide & Hold (3s) or 2-Factor Unlock & Swipe"
            )
        ),
        OnboardingStep(
            title = "Guardian Angel Network",
            subtitle = "Invite Caregivers via Secure Pairing Codes",
            description = "Share your unique Invite Code (located directly inside Settings) with loved ones or care angels so they can monitor compliance and send nudges.",
            icon = Icons.Default.SupervisorAccount,
            highlightColor = SleekPrimary,
            bulletPoints = listOf(
                "Invite code permanently accessible in Settings with 1-tap copy",
                "Real-time notifications sent to Guardians on missed doses",
                "Chronological adherence reports for doctors and caregivers"
            )
        ),
        OnboardingStep(
            title = "Context-Aware AI Med-Check Support",
            subtitle = "Grounded with Real-Time Google Search",
            description = "Have questions about side effects, drug interactions, or missed dose instructions? Your clinical support assistant is ready 24/7.",
            icon = Icons.Default.SmartToy,
            highlightColor = SleekSuccessGreen,
            bulletPoints = listOf(
                "Conversational memory retains previous questions across turns",
                "Live Google Search grounding for latest clinical guidance",
                "Instant troubleshooting if camera verification is unavailable"
            )
        )
    )

    var currentStepIndex by remember { mutableIntStateOf(0) }
    val step = steps[currentStepIndex]

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("onboarding_screen"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Bar with Skip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    steps.indices.forEach { index ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (index == currentStepIndex) 28.dp else 10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == currentStepIndex) SleekPrimary else MaterialTheme.colorScheme.outlineVariant
                                )
                        )
                    }
                }

                TextButton(onClick = onFinish) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Step Content
            AnimatedContent(targetState = step, label = "onboarding_anim") { current ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Big Icon Card
                    Surface(
                        shape = CircleShape,
                        color = current.highlightColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(100.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = current.icon,
                                contentDescription = null,
                                tint = current.highlightColor,
                                modifier = Modifier.size(52.dp)
                            )
                        }
                    }

                    Text(
                        text = current.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Black,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = current.subtitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = current.highlightColor,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = current.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )

                    // Bullet points card
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            current.bulletPoints.forEach { point ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = current.highlightColor,
                                        modifier = Modifier.size(18.dp).padding(top = 2.dp)
                                    )
                                    Text(
                                        text = point,
                                        style = MaterialTheme.typography.bodySmall,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation Buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (currentStepIndex > 0) {
                    OutlinedButton(
                        onClick = { currentStepIndex-- },
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Previous")
                    }
                }

                Button(
                    onClick = {
                        if (currentStepIndex < steps.size - 1) {
                            currentStepIndex++
                        } else {
                            onFinish()
                        }
                    },
                    modifier = Modifier
                        .weight(if (currentStepIndex > 0) 1.5f else 1f)
                        .height(54.dp)
                        .testTag("onboarding_next_button"),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SleekPrimary)
                ) {
                    Text(
                        text = if (currentStepIndex == steps.size - 1) "Get Started" else "Next",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (currentStepIndex == steps.size - 1) Icons.Default.Check else Icons.Default.ArrowForward,
                        contentDescription = null
                    )
                }
            }
        }
    }
}
