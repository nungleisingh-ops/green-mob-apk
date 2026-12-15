package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.GreenMobEconomy
import com.example.model.UserWallet
import com.example.model.VideoCatalog
import com.example.model.VideoTaskItem
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.DangerSurface
import com.example.ui.theme.DeepForestContainer
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MintSpark
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.UiState
import kotlinx.coroutines.delay
import kotlin.math.sin

@Composable
fun WatchVideosScreen(
    walletState: UiState<UserWallet>,
    isActionBusy: Boolean,
    onVideoCompleted: (VideoTaskItem) -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler { onBackToHome() }

    val todayKey = remember { GreenMobEconomy.todayDateKey() }
    val wallet = (walletState as? UiState.Success)?.data
    val watchedToday = wallet?.effectiveVideosToday(todayKey) ?: 0
    val remainingToday = (GreenMobEconomy.MAX_VIDEOS_PER_DAY - watchedToday).coerceAtLeast(0)
    val quotaReached = remainingToday == 0

    var activeVideo by remember { mutableStateOf<VideoTaskItem?>(null) }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("watch_videos_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Watch Videos",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Earn +${GreenMobEconomy.formatCoins(GreenMobEconomy.VIDEO_REWARD_COINS)} GM Coins per video • Max 50 videos/day",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(
                        1.dp,
                        if (quotaReached) DangerCrimson.copy(alpha = 0.6f) else NeonEmerald.copy(alpha = 0.45f)
                    ),
                    colors = CardDefaults.cardColors(containerColor = CarbonCard)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "DAILY VIDEO QUOTA",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MintSpark
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "$watchedToday / ${GreenMobEconomy.MAX_VIDEOS_PER_DAY} Watched",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )
                            }
                            Surface(
                                color = if (quotaReached) DangerSurface else DeepForestContainer,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, if (quotaReached) DangerCrimson else EmeraldBorder)
                            ) {
                                Text(
                                    text = if (quotaReached) "LIMIT HIT" else "$remainingToday LEFT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (quotaReached) DangerCrimson else NeonEmerald,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { watchedToday / GreenMobEconomy.MAX_VIDEOS_PER_DAY.toFloat() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (quotaReached) DangerCrimson else NeonEmerald,
                            trackColor = EmeraldBorder
                        )

                        val earnedTodayCoins = watchedToday * GreenMobEconomy.VIDEO_REWARD_COINS
                        Text(
                            text = if (quotaReached) {
                                "50/50 daily video limit completed! Come back tomorrow for 50 more videos."
                            } else {
                                "Today's video earnings: ${GreenMobEconomy.formatCoins(earnedTodayCoins)} GM (${
                                    GreenMobEconomy.formatRs(GreenMobEconomy.coinsToRupees(earnedTodayCoins))
                                }) • Watch 50/day to reach ₹349 in 1 month!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            items(VideoCatalog.items, key = { it.id }) { video ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_card_${video.id}"),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, EmeraldBorder),
                    colors = CardDefaults.cardColors(containerColor = CarbonCard)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(DeepForestContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (quotaReached) Icons.Filled.Lock else Icons.Filled.PlayCircle,
                                    contentDescription = video.title,
                                    tint = if (quotaReached) TextSecondary else NeonEmerald,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = video.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "${video.category} • ${video.durationSeconds}s • ${video.sponsorTag}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Button(
                            onClick = { activeVideo = video },
                            enabled = !quotaReached && !isActionBusy && activeVideo == null,
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("watch_video_btn_${video.id}"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonEmerald,
                                contentColor = VoidBlack,
                                disabledContainerColor = ElevatedCarbon,
                                disabledContentColor = TextSecondary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = "Watch",
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "+${GreenMobEconomy.formatCoins(video.rewardCoins)}",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    activeVideo?.let { playing ->
        VideoPlayerRewardDialog(
            video = playing,
            onCompleted = {
                activeVideo = null
                onVideoCompleted(playing)
            },
            onCancel = { activeVideo = null }
        )
    }
}

@Composable
private fun VideoPlayerRewardDialog(
    video: VideoTaskItem,
    onCompleted: () -> Unit,
    onCancel: () -> Unit
) {
    var elapsed by remember(video) { mutableIntStateOf(0) }
    val finished = elapsed >= video.durationSeconds

    LaunchedEffect(video) {
        while (elapsed < video.durationSeconds) {
            delay(1000L)
            elapsed += 1
        }
    }

    val waveClock by rememberInfiniteTransition(label = "video_wave").animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Dialog(
        onDismissRequest = { if (finished) onCompleted() else onCancel() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(VoidBlack)
                .padding(20.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp),
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f)),
                colors = CardDefaults.cardColors(containerColor = CarbonCard)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = DeepForestContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = video.sponsorTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = MintSpark,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Text(
                            text = if (finished) "COMPLETED" else "${video.durationSeconds - elapsed}s left",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (finished) GoldCoin else NeonEmerald
                        )
                    }

                    // Animated video preview canvas
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(170.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(VoidBlack),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.height(54.dp)
                            ) {
                                for (i in 0 until 9) {
                                    val barH = if (finished) {
                                        14f
                                    } else {
                                        14f + 32f * ((sin(waveClock + i * 0.6f) + 1f) * 0.5f)
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(width = 7.dp, height = barH.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (finished) GoldCoin else NeonEmerald)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = video.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                    }

                    LinearProgressIndicator(
                        progress = { (elapsed / video.durationSeconds.toFloat()).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (finished) GoldCoin else NeonEmerald,
                        trackColor = EmeraldBorder
                    )

                    Button(
                        onClick = onCompleted,
                        enabled = finished,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("claim_video_reward_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald,
                            contentColor = VoidBlack,
                            disabledContainerColor = ElevatedCarbon,
                            disabledContentColor = TextSecondary
                        )
                    ) {
                        if (finished) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Claim",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Claim +${GreenMobEconomy.formatCoins(video.rewardCoins)} GM Coins",
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text("Watching Video Reward (${elapsed}/${video.durationSeconds}s)")
                        }
                    }
                }
            }
        }
    }
}
