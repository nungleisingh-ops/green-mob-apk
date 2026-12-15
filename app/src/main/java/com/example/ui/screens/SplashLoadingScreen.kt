package com.example.ui.screens

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.MintSpark
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PureEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import kotlin.math.sin

private data class SparkSeed(
    val xFraction: Float,
    val yFraction: Float,
    val radius: Float,
    val phase: Float
)

@Composable
fun SplashLoadingScreen() {
    val infiniteTransition = rememberInfiniteTransition(label = "splash_anim")

    val slashOffset by infiniteTransition.animateFloat(
        initialValue = -0.4f,
        targetValue = 1.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "slash_sweep"
    )

    val sparkClock by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spark_clock"
    )

    val logoPulse by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_pulse"
    )

    val loaderSweep by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "loader_sweep"
    )

    val sparks = remember {
        listOf(
            SparkSeed(0.14f, 0.18f, 3.5f, 0.2f),
            SparkSeed(0.84f, 0.22f, 4.5f, 1.3f),
            SparkSeed(0.25f, 0.36f, 2.8f, 2.5f),
            SparkSeed(0.76f, 0.41f, 3.8f, 0.9f),
            SparkSeed(0.12f, 0.62f, 4.2f, 3.1f),
            SparkSeed(0.88f, 0.68f, 3.2f, 1.9f),
            SparkSeed(0.38f, 0.78f, 2.6f, 4.2f),
            SparkSeed(0.64f, 0.26f, 3.4f, 5.0f),
            SparkSeed(0.51f, 0.14f, 4.0f, 2.0f),
            SparkSeed(0.20f, 0.84f, 3.0f, 3.8f),
            SparkSeed(0.79f, 0.80f, 4.4f, 0.4f),
            SparkSeed(0.92f, 0.48f, 2.9f, 4.8f)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .testTag("splash_loading_screen")
    ) {
        // Black and green mix slash animations sparkling
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Ambient emerald radial backdrop
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF0A2E1A), VoidBlack),
                    center = Offset(w * 0.5f, h * 0.44f),
                    radius = size.maxDimension * 0.65f
                )
            )

            // Diagonal black & green sweeping slash beams
            val slashConfigs = listOf(
                Triple(0f, 56f, NeonEmerald.copy(alpha = 0.22f)),
                Triple(0.14f, 22f, MintSpark.copy(alpha = 0.35f)),
                Triple(-0.18f, 84f, PureEmerald.copy(alpha = 0.14f)),
                Triple(0.28f, 12f, Color(0xFFB9F6CA).copy(alpha = 0.45f))
            )

            slashConfigs.forEach { (offsetDelta, strokeW, color) ->
                val progress = ((slashOffset + offsetDelta) % 1.8f)
                val startX = w * (progress - 0.35f)
                val endX = startX + w * 0.55f
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, color, Color.Transparent),
                        start = Offset(startX, 0f),
                        end = Offset(endX, h)
                    ),
                    start = Offset(startX, -h * 0.1f),
                    end = Offset(endX, h * 1.1f),
                    strokeWidth = strokeW,
                    cap = StrokeCap.Round
                )
            }

            // Sparkling particles
            sparks.forEach { seed ->
                val alpha = (0.25f + 0.75f * ((sin(sparkClock + seed.phase) + 1f) * 0.5f))
                val cx = w * seed.xFraction
                val cy = h * seed.yFraction
                drawCircle(
                    color = MintSpark.copy(alpha = alpha * 0.35f),
                    radius = seed.radius * 3.2f,
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = seed.radius,
                    center = Offset(cx, cy)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .systemBarsPadding()
                .padding(horizontal = 28.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(24.dp))

            // Centered App Logo
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(152.dp)
                        .scale(logoPulse)
                        .clip(CircleShape)
                        .background(CarbonCard)
                        .border(2.dp, NeonEmerald.copy(alpha = 0.75f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_greenmob_logo),
                        contentDescription = "GreenMob logo",
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "GREENMOB",
                    style = MaterialTheme.typography.displaySmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Earn • Spin • Watch • Withdraw",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MintSpark
                )
            }

            // Bottom graphical loading animation + "This action may contain ads"
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Graphical animated emerald pulse bars + sweep track
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(34.dp)
                ) {
                    for (i in 0 until 7) {
                        val barHeight = 10f + 22f * ((sin(sparkClock * 2f + i * 0.7f) + 1f) * 0.5f)
                        Box(
                            modifier = Modifier
                                .size(width = 6.dp, height = barHeight.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (i % 2 == 0) NeonEmerald else MintSpark)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(8.dp)
                ) {
                    drawRoundRect(
                        color = Color(0xFF13261B),
                        cornerRadius = CornerRadius(50f, 50f)
                    )
                    val thumbWidth = size.width * 0.36f
                    val travel = size.width - thumbWidth
                    val left = travel * loaderSweep
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(PureEmerald, NeonEmerald, MintSpark)
                        ),
                        topLeft = Offset(left, 0f),
                        size = Size(thumbWidth, size.height),
                        cornerRadius = CornerRadius(50f, 50f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Connecting to GreenMob servers...",
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = stringResource(id = R.string.splash_ad_notice),
                    style = MaterialTheme.typography.labelSmall,
                    color = MintSpark.copy(alpha = 0.9f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("splash_ad_notice")
                )
            }
        }
    }
}
