package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.GreenMobEconomy
import com.example.model.UserWallet
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.DeepForestContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MintSpark
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PureEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

private data class WheelSegment(
    val tierIndex: Int,
    val label: String,
    val bgColor: Color,
    val textColor: Color
)

@Composable
fun SpinWinScreen(
    walletState: UiState<UserWallet>,
    isActionBusy: Boolean,
    onSpinRewardWon: (GreenMobEconomy.SpinTier) -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler { onBackToHome() }

    val scope = rememberCoroutineScope()
    val rotation = remember { Animatable(0f) }
    var isSpinning by remember { mutableStateOf(false) }
    var lastWonTier by remember { mutableStateOf<GreenMobEconomy.SpinTier?>(null) }

    val wheelSegments = remember {
        listOf(
            WheelSegment(0, "2", Color(0xFF0A2E1A), NeonEmerald),
            WheelSegment(1, "2.25", Color(0xFF103E23), TextPrimary),
            WheelSegment(0, "2", Color(0xFF0B1F14), MintSpark),
            WheelSegment(2, "2.5", Color(0xFF144B2A), GoldCoin),
            WheelSegment(1, "2.25", Color(0xFF0A2E1A), TextPrimary),
            WheelSegment(3, "4.5", Color(0xFF1A5732), GoldCoin),
            WheelSegment(0, "2", Color(0xFF0B1F14), NeonEmerald),
            WheelSegment(2, "2.5", Color(0xFF103E23), ElectricCyan),
            WheelSegment(0, "2", Color(0xFF0A2E1A), MintSpark),
            WheelSegment(4, "5.0", Color(0xFF332805), GoldCoin)
        )
    }

    val wallet = (walletState as? UiState.Success)?.data

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("spin_win_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Spin & Win",
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "Every spin awards coins followed by a sponsored ad",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        color = DeepForestContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = "${GreenMobEconomy.formatCoins(wallet?.coinBalance ?: 0.0)} GM",
                            style = MaterialTheme.typography.labelMedium,
                            color = NeonEmerald,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.4f)),
                    colors = CardDefaults.cardColors(containerColor = CarbonCard)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top Pointer + Wheel Canvas
                        Box(
                            modifier = Modifier.size(292.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val diameter = size.minDimension - 28f
                                val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f + 8f)
                                val wheelSize = Size(diameter, diameter)
                                val radius = diameter / 2f
                                val center = Offset(size.width / 2f, size.height / 2f + 8f)

                                // Outer neon rim
                                drawCircle(
                                    color = NeonEmerald.copy(alpha = 0.25f),
                                    radius = radius + 12f,
                                    center = center
                                )
                                drawCircle(
                                    color = NeonEmerald,
                                    radius = radius + 4f,
                                    center = center,
                                    style = Stroke(width = 6f)
                                )

                                // Rotating wheel slices
                                val sweep = 360f / wheelSegments.size
                                rotate(degrees = rotation.value, pivot = center) {
                                    wheelSegments.forEachIndexed { idx, seg ->
                                        val startAngle = idx * sweep - 90f - sweep / 2f
                                        drawArc(
                                            color = seg.bgColor,
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = true,
                                            topLeft = topLeft,
                                            size = wheelSize
                                        )
                                        drawArc(
                                            color = EmeraldBorder,
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = true,
                                            topLeft = topLeft,
                                            size = wheelSize,
                                            style = Stroke(width = 2.5f)
                                        )

                                        // Draw coin label along slice bisector
                                        val midRad = Math.toRadians((startAngle + sweep / 2f).toDouble())
                                        val textRadius = radius * 0.66f
                                        val tx = center.x + (textRadius * cos(midRad)).toFloat()
                                        val ty = center.y + (textRadius * sin(midRad)).toFloat()
                                        drawContext.canvas.nativeCanvas.apply {
                                            val paint = android.graphics.Paint().apply {
                                                color = android.graphics.Color.argb(
                                                    (seg.textColor.alpha * 255).toInt(),
                                                    (seg.textColor.red * 255).toInt(),
                                                    (seg.textColor.green * 255).toInt(),
                                                    (seg.textColor.blue * 255).toInt()
                                                )
                                                textSize = 36f
                                                textAlign = android.graphics.Paint.Align.CENTER
                                                isFakeBoldText = true
                                                isAntiAlias = true
                                            }
                                            drawText(seg.label, tx, ty + 12f, paint)
                                        }
                                    }

                                    // Rim LED studs
                                    for (i in wheelSegments.indices) {
                                        val angleRad = Math.toRadians((i * sweep - 90f).toDouble())
                                        val lx = center.x + ((radius + 4f) * cos(angleRad)).toFloat()
                                        val ly = center.y + ((radius + 4f) * sin(angleRad)).toFloat()
                                        drawCircle(
                                            color = if (i % 2 == 0) GoldCoin else MintSpark,
                                            radius = 5.5f,
                                            center = Offset(lx, ly)
                                        )
                                    }
                                }

                                // Center hub
                                drawCircle(color = VoidBlack, radius = 34f, center = center)
                                drawCircle(
                                    color = NeonEmerald,
                                    radius = 34f,
                                    center = center,
                                    style = Stroke(width = 5f)
                                )
                                drawCircle(color = GoldCoin, radius = 12f, center = center)

                                // Top indicator pointer
                                val pointerPath = Path().apply {
                                    moveTo(center.x, center.y - radius + 16f)
                                    lineTo(center.x - 16f, center.y - radius - 14f)
                                    lineTo(center.x + 16f, center.y - radius - 14f)
                                    close()
                                }
                                drawPath(pointerPath, color = GoldCoin)
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        AnimatedVisibility(visible = lastWonTier != null) {
                            lastWonTier?.let { won ->
                                Surface(
                                    color = DeepForestContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.7f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = "Won",
                                            tint = GoldCoin,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "You landed on ${won.label}! Loading reward ad...",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = GoldCoin
                                        )
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = {
                                if (isSpinning || isActionBusy) return@Button
                                scope.launch {
                                    isSpinning = true
                                    lastWonTier = null
                                    val rolledTier = GreenMobEconomy.rollSpinReward()
                                    val tierIndex = GreenMobEconomy.spinTiers.indexOf(rolledTier)
                                    val matchingIndices = wheelSegments.mapIndexedNotNull { idx, seg ->
                                        if (seg.tierIndex == tierIndex) idx else null
                                    }
                                    val targetSegmentIndex = matchingIndices.random()
                                    val sweep = 360f / wheelSegments.size
                                    // Top pointer corresponds to angle 0 modulo 360 when rotated by -(index * sweep)
                                    val desiredRemainder = ((360f - (targetSegmentIndex * sweep)) % 360f + 360f) % 360f
                                    val currentMod = ((rotation.value % 360f) + 360f) % 360f
                                    val deltaMod = ((desiredRemainder - currentMod) % 360f + 360f) % 360f
                                    val targetRotation = rotation.value + (360f * 5f) + deltaMod

                                    rotation.animateTo(
                                        targetValue = targetRotation,
                                        animationSpec = tween(
                                            durationMillis = 3000,
                                            easing = CubicBezierEasing(0.12f, 0.85f, 0.22f, 1.0f)
                                        )
                                    )
                                    lastWonTier = rolledTier
                                    delay(500L)
                                    isSpinning = false
                                    // Required sequence: Spin -> Reward -> Show Ad
                                    onSpinRewardWon(rolledTier)
                                }
                            },
                            enabled = !isSpinning && !isActionBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("spin_wheel_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonEmerald,
                                contentColor = VoidBlack,
                                disabledContainerColor = ElevatedCarbon,
                                disabledContentColor = MintSpark
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Casino,
                                contentDescription = "Spin",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isSpinning) "Spinning Wheel..." else "SPIN & WIN",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Probability Rules Table
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, EmeraldBorder),
                    colors = CardDefaults.cardColors(containerColor = CarbonCard)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = "Odds",
                                tint = NeonEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Official Spin Probability Rules",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }

                        GreenMobEconomy.spinTiers.forEachIndexed { idx, tier ->
                            val badgeColor = when (idx) {
                                4 -> GoldCoin
                                3 -> ElectricCyan
                                2 -> MintSpark
                                else -> NeonEmerald
                            }
                            Surface(
                                color = VoidBlack.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, EmeraldBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(badgeColor)
                                        )
                                        Text(
                                            text = tier.label,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary
                                        )
                                    }
                                    Text(
                                        text = "${tier.probabilityPercent}% chance",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeColor,
                                        textAlign = TextAlign.End
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Note: After every spin reward, a short sponsored ad plays before your next spin.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
