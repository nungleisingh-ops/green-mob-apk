package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EarningLog
import com.example.model.EarningSource
import com.example.model.GoalType
import com.example.model.GreenMobEconomy
import com.example.model.UserWallet
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.DeepForestContainer
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElevatedCarbon
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MintSpark
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.PureEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.UiState
import kotlin.math.max
import kotlin.math.min

@Composable
fun HomeScreen(
    walletState: UiState<UserWallet>,
    earningsState: UiState<List<EarningLog>>,
    isActionBusy: Boolean,
    onClaimDailyLogin: () -> Unit,
    onSelectGoal: (GoalType) -> Unit,
    onNavigateToVideos: () -> Unit,
    onNavigateToSpin: () -> Unit,
    onNavigateToReferrals: () -> Unit
) {
    val todayKey = remember { GreenMobEconomy.todayDateKey() }
    val yesterdayKey = remember { GreenMobEconomy.yesterdayDateKey() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        when (walletState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NeonEmerald)
                }
            }
            is UiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = walletState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            is UiState.Success -> {
                val wallet = walletState.data
                val earnings = (earningsState as? UiState.Success)?.data ?: emptyList()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp)
                        .testTag("home_screen_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        HomeHeaderRow(
                            displayName = wallet.displayName,
                            videosToday = wallet.effectiveVideosToday(todayKey)
                        )
                    }

                    item {
                        BalanceHeroCard(
                            coinBalance = wallet.coinBalance,
                            totalEarned = wallet.totalEarnedCoins,
                            onNavigateToSpin = onNavigateToSpin,
                            onNavigateToVideos = onNavigateToVideos
                        )
                    }

                    item {
                        FriendReferralBoostBanner(
                            wallet = wallet,
                            onOpenReferrals = onNavigateToReferrals
                        )
                    }

                    item {
                        DailyLoginStreakCard(
                            wallet = wallet,
                            todayKey = todayKey,
                            yesterdayKey = yesterdayKey,
                            isBusy = isActionBusy,
                            onClaim = onClaimDailyLogin
                        )
                    }

                    item {
                        EarningAnalyticsChartCard(earnings = earnings)
                    }

                    item {
                        MonthlyGoalMotivationCard(
                            wallet = wallet,
                            todayKey = todayKey,
                            onSelectGoal = onSelectGoal,
                            onStartVideos = onNavigateToVideos
                        )
                    }

                    item { Spacer(modifier = Modifier.height(12.dp)) }
                }
            }
        }
    }
}

@Composable
private fun HomeHeaderRow(displayName: String, videosToday: Int) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "Welcome back,",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Text(
                text = displayName.ifBlank { "GreenMob Earner" },
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
        }
        Surface(
            color = DeepForestContainer,
            shape = RoundedCornerShape(50),
            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
        ) {
            Text(
                text = "$videosToday/${GreenMobEconomy.MAX_VIDEOS_PER_DAY} Videos",
                style = MaterialTheme.typography.labelMedium,
                color = NeonEmerald,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun BalanceHeroCard(
    coinBalance: Double,
    totalEarned: Double,
    onNavigateToSpin: () -> Unit,
    onNavigateToVideos: () -> Unit
) {
    val rsValue = GreenMobEconomy.coinsToRupees(coinBalance)
    val usdValue = GreenMobEconomy.coinsToDollars(coinBalance)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_balance_card"),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = CarbonCard)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF0A2416), CarbonCard, Color(0xFF07130C))
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = "GreenMob Balance",
                            tint = NeonEmerald,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "GREENMOB BALANCE",
                            style = MaterialTheme.typography.labelMedium,
                            color = MintSpark
                        )
                    }

                    Surface(
                        color = ElevatedCarbon,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, EmeraldBorder)
                    ) {
                        Text(
                            text = "Lifetime ${GreenMobEconomy.formatCoins(totalEarned)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = GreenMobEconomy.formatCoins(coinBalance),
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = "GM COINS",
                        style = MaterialTheme.typography.labelLarge,
                        color = NeonEmerald,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                }

                // Conversion boxes: 1 Rs = 21.4 coin, 1 $ = 1862 coins
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    ConversionChip(
                        modifier = Modifier.weight(1f),
                        label = "Approx INR (1₹ = 21.4)",
                        value = GreenMobEconomy.formatRs(rsValue),
                        accentColor = NeonEmerald
                    )
                    ConversionChip(
                        modifier = Modifier.weight(1f),
                        label = "Approx USD (1$ = 1862)",
                        value = GreenMobEconomy.formatUsd(usdValue),
                        accentColor = GoldCoin
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNavigateToSpin,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_quick_spin_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald,
                            contentColor = VoidBlack
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = "Spin",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Spin & Win", fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onNavigateToVideos,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("home_quick_videos_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElevatedCarbon,
                            contentColor = NeonEmerald
                        ),
                        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
                    ) {
                        Text("Watch Videos", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversionChip(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    accentColor: Color
) {
    Surface(
        modifier = modifier,
        color = VoidBlack.copy(alpha = 0.65f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, EmeraldBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor
            )
        }
    }
}

@Composable
private fun FriendReferralBoostBanner(
    wallet: UserWallet,
    onOpenReferrals: () -> Unit
) {
    val nowMs = System.currentTimeMillis()
    val isActive = wallet.isReferralBoostActive(nowMs)
    val activeDays = wallet.activeReferralDaysRemaining(nowMs)
    val durationText = GreenMobEconomy.formatRemainingBoostDuration(wallet.referralBonusExpiresAtMs, nowMs)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenReferrals)
            .testTag("home_referral_boost_banner"),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, if (isActive) GoldCoin.copy(alpha = 0.7f) else EmeraldBorder),
        colors = CardDefaults.cardColors(containerColor = if (isActive) Color(0xFF102A1B) else CarbonCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isActive) GoldCoin.copy(alpha = 0.2f) else DeepForestContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bolt,
                        contentDescription = "1.5x Friend Boost",
                        tint = if (isActive) GoldCoin else NeonEmerald,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = if (isActive) {
                            "1.5x Friend Boost Active ($activeDays ${if (activeDays == 1) "day" else "days"})"
                        } else {
                            "Invite Friends • 1.5x Coin Boost"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isActive) GoldCoin else TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isActive) {
                            "$durationText • ${wallet.referralCount} friend(s) referred (1 day/friend)"
                        } else {
                            "Code ${wallet.referralCode} • Get +1 day of 1.5x coins per friend"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
            Surface(
                color = if (isActive) GoldCoin else DeepForestContainer,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, if (isActive) GoldCoin else NeonEmerald.copy(alpha = 0.6f))
            ) {
                Text(
                    text = if (isActive) "1.5x ON" else "Invite",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isActive) VoidBlack else NeonEmerald,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun DailyLoginStreakCard(
    wallet: UserWallet,
    todayKey: String,
    yesterdayKey: String,
    isBusy: Boolean,
    onClaim: () -> Unit
) {
    val claimedToday = wallet.isDailyClaimedToday(todayKey)
    val activeDay = wallet.nextClaimableDay(todayKey, yesterdayKey)
    val activeReward = GreenMobEconomy.dailyRewardForDay(activeDay)
    val completedDays = if (claimedToday) activeDay else (activeDay - 1).coerceAtLeast(0)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("daily_streak_card"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, EmeraldBorder),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(DeepForestContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.LocalFireDepartment,
                            contentDescription = "Daily Streak",
                            tint = AmberStreak,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "14-Day 1.5x Streak",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "Starts at 2 coins • ×1.5 daily • Resets after Day 14",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
            }

            // 14-day horizontal strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                for (day in 1..GreenMobEconomy.MAX_STREAK_DAYS) {
                    val dayReward = GreenMobEconomy.dailyRewardForDay(day)
                    val isDone = day <= completedDays
                    val isCurrent = !claimedToday && day == activeDay
                    val borderColor = when {
                        isCurrent -> NeonEmerald
                        isDone -> PureEmerald.copy(alpha = 0.7f)
                        else -> EmeraldBorder
                    }
                    val bgColor = when {
                        isCurrent -> DeepForestContainer
                        isDone -> Color(0xFF0A2416)
                        else -> VoidBlack.copy(alpha = 0.55f)
                    }
                    Surface(
                        color = bgColor,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(if (isCurrent) 1.5.dp else 1.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(72.dp)
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Day $day",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isCurrent) NeonEmerald else TextSecondary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = GreenMobEconomy.formatCoins(dayReward),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isDone || isCurrent) GoldCoin else TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            if (isDone) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Claimed",
                                    tint = NeonEmerald,
                                    modifier = Modifier.size(14.dp)
                                )
                            } else {
                                Text(
                                    text = if (isCurrent) "TODAY" else "×1.5",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) NeonEmerald else TextMuted
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onClaim,
                enabled = !claimedToday && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("claim_daily_streak_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonEmerald,
                    contentColor = VoidBlack,
                    disabledContainerColor = ElevatedCarbon,
                    disabledContentColor = MintSpark
                )
            ) {
                if (claimedToday) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Claimed today",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Day $activeDay Claimed (+${GreenMobEconomy.formatCoins(activeReward)} Coins)",
                        fontWeight = FontWeight.SemiBold
                    )
                } else {
                    Text(
                        text = "Claim Day $activeDay (+${GreenMobEconomy.formatCoins(activeReward)} GM Coins)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun EarningAnalyticsChartCard(earnings: List<EarningLog>) {
    val dayKeys = remember { GreenMobEconomy.lastNDaysKeys(7) }
    val grouped = remember(earnings, dayKeys) {
        dayKeys.map { key ->
            val dayLogs = earnings.filter { it.dateKey == key }
            val dailySum = dayLogs.filter { it.sourceEnum == EarningSource.DAILY_LOGIN }.sumOf { it.amount }
            val spinSum = dayLogs.filter { it.sourceEnum == EarningSource.SPIN_WIN }.sumOf { it.amount }
            val videoSum = dayLogs.filter { it.sourceEnum == EarningSource.VIDEO_WATCH }.sumOf { it.amount }
            Triple(dailySum, spinSum, videoSum)
        }
    }
    var selectedDayIndex by remember { mutableIntStateOf(6) }
    val maxDayTotal = remember(grouped) {
        max(10.0, grouped.maxOfOrNull { it.first + it.second + it.third } ?: 10.0)
    }
    val total7Days = remember(grouped) {
        grouped.sumOf { it.first + it.second + it.third }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("earning_analytics_chart_card"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, EmeraldBorder),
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                        contentDescription = "Analytics",
                        tint = NeonEmerald
                    )
                    Column {
                        Text(
                            text = "Earning Analytics (7D)",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${GreenMobEconomy.formatCoins(total7Days)} coins earned this week",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                Surface(
                    color = DeepForestContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = GreenMobEconomy.formatRs(GreenMobEconomy.coinsToRupees(total7Days)),
                        style = MaterialTheme.typography.labelMedium,
                        color = NeonEmerald,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Custom Canvas Stacked Bar + Trend Line Chart
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            ) {
                val barCount = grouped.size
                val slotW = size.width / barCount
                val barW = slotW * 0.42f
                val chartH = size.height - 16f

                // Grid lines
                for (g in 0..3) {
                    val y = chartH * (g / 3f)
                    drawLine(
                        color = EmeraldBorder.copy(alpha = 0.5f),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.5f
                    )
                }

                val trendPoints = mutableListOf<Offset>()

                grouped.forEachIndexed { index, (daily, spin, video) ->
                    val total = daily + spin + video
                    val centerX = slotW * index + slotW / 2f
                    val left = centerX - barW / 2f
                    val totalH = ((total / maxDayTotal).toFloat() * (chartH - 8f)).coerceAtLeast(if (total > 0) 6f else 0f)

                    if (total == 0.0) {
                        drawRoundRect(
                            color = EmeraldBorder.copy(alpha = 0.45f),
                            topLeft = Offset(left, chartH - 4f),
                            size = Size(barW, 4f),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                        trendPoints.add(Offset(centerX, chartH - 2f))
                    } else {
                        var currentBottom = chartH
                        val segments = listOf(
                            video to NeonEmerald,
                            spin to GoldCoin,
                            daily to ElectricCyan
                        )
                        segments.forEach { (amount, color) ->
                            if (amount > 0.0) {
                                val segH = (amount / total).toFloat() * totalH
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(left, currentBottom - segH),
                                    size = Size(barW, segH),
                                    cornerRadius = CornerRadius(6f, 6f)
                                )
                                currentBottom -= segH
                            }
                        }
                        trendPoints.add(Offset(centerX, chartH - totalH))
                    }
                }

                if (trendPoints.size > 1) {
                    val path = Path().apply {
                        moveTo(trendPoints.first().x, trendPoints.first().y)
                        for (i in 1 until trendPoints.size) {
                            lineTo(trendPoints[i].x, trendPoints[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = MintSpark.copy(alpha = 0.85f),
                        style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                    )
                    trendPoints.forEachIndexed { idx, pt ->
                        drawCircle(
                            color = if (idx == selectedDayIndex) GoldCoin else MintSpark,
                            radius = if (idx == selectedDayIndex) 6.5f else 4f,
                            center = pt
                        )
                    }
                }
            }

            // Interactive Day Selector Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                dayKeys.forEachIndexed { index, key ->
                    val isSelected = index == selectedDayIndex
                    Surface(
                        color = if (isSelected) DeepForestContainer else Color.Transparent,
                        shape = RoundedCornerShape(8.dp),
                        border = if (isSelected) BorderStroke(1.dp, NeonEmerald) else null,
                        modifier = Modifier.clickable { selectedDayIndex = index }
                    ) {
                        Text(
                            text = GreenMobEconomy.shortDayLabel(key),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSelected) NeonEmerald else TextSecondary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            val selectedTuple = grouped.getOrElse(selectedDayIndex) { Triple(0.0, 0.0, 0.0) }
            val selectedTotal = selectedTuple.first + selectedTuple.second + selectedTuple.third
            Surface(
                color = VoidBlack.copy(alpha = 0.55f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, EmeraldBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LegendDot("Videos", NeonEmerald, selectedTuple.third)
                    LegendDot("Spin", GoldCoin, selectedTuple.second)
                    LegendDot("Streak", ElectricCyan, selectedTuple.first)
                    Text(
                        text = "Total: ${GreenMobEconomy.formatCoins(selectedTotal)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color, amount: Double) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = "$label ${GreenMobEconomy.formatCoins(amount)}",
            style = MaterialTheme.typography.labelSmall,
            color = TextSecondary
        )
    }
}

@Composable
private fun MonthlyGoalMotivationCard(
    wallet: UserWallet,
    todayKey: String,
    onSelectGoal: (GoalType) -> Unit,
    onStartVideos: () -> Unit
) {
    val selectedGoal = GoalType.fromRaw(wallet.preferredGoal)
    val currentRs = GreenMobEconomy.coinsToRupees(wallet.coinBalance)
    val targetRs = GreenMobEconomy.MIN_WITHDRAWAL_RS
    val progress = (currentRs / targetRs).toFloat().coerceIn(0f, 1f)
    val videosToday = wallet.effectiveVideosToday(todayKey)
    val remainingCoins = max(0.0, GreenMobEconomy.MIN_WITHDRAWAL_COINS - wallet.coinBalance)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("goal_motivation_card"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.35f)),
        colors = CardDefaults.cardColors(containerColor = CarbonCard)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "₹349 Monthly Target Roadmap",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
            Text(
                text = "Watch 50 videos daily for 1 month (7,500+ GM Coins) to unlock your ₹349 reward.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )

            // Goal Option Selector Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GoalType.entries.forEach { goal ->
                    val isSelected = goal == selectedGoal
                    val icon = when (goal) {
                        GoalType.RECHARGE -> Icons.Filled.PhoneAndroid
                        GoalType.GIFT_CARD -> Icons.Filled.CardGiftcard
                        GoalType.UPI_BANK -> Icons.Filled.AccountBalance
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelectGoal(goal) }
                            .testTag("goal_chip_${goal.name.lowercase()}"),
                        color = if (isSelected) DeepForestContainer else VoidBlack.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, if (isSelected) NeonEmerald else EmeraldBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = goal.title,
                                tint = if (isSelected) NeonEmerald else TextSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }

            // Graphical Circular Gauge + 30-Day Projection Curve
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(116.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = Stroke(width = 14f, cap = StrokeCap.Round)
                        drawArc(
                            color = EmeraldBorder,
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            style = stroke
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(PureEmerald, NeonEmerald, GoldCoin)),
                            startAngle = 135f,
                            sweepAngle = 270f * progress,
                            useCenter = false,
                            style = stroke
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${(progress * 100).toInt()}%",
                            style = MaterialTheme.typography.titleLarge,
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${GreenMobEconomy.formatRs(min(currentRs, targetRs))} / ₹349",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = selectedGoal.subtitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldCoin
                    )
                    Text(
                        text = if (remainingCoins <= 0.0) {
                            "Goal unlocked! Head to Withdraw to claim ₹349."
                        } else {
                            "${GreenMobEconomy.formatCoins(remainingCoins)} coins left to reach ₹349"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    // 30-Day Projection Graph
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        val path = Path().apply {
                            moveTo(0f, size.height)
                            lineTo(size.width * 0.35f, size.height * 0.65f)
                            lineTo(size.width * 0.70f, size.height * 0.32f)
                            lineTo(size.width, 4f)
                        }
                        drawPath(
                            path = path,
                            color = NeonEmerald,
                            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                        )
                        val markerX = size.width * progress.coerceIn(0.04f, 1f)
                        val markerY = size.height * (1f - progress).coerceIn(0.08f, 0.94f)
                        drawCircle(color = GoldCoin, radius = 6f, center = Offset(markerX, markerY))
                    }
                    Text(
                        text = "Today: $videosToday/50 videos • 30d pace = ₹350+",
                        style = MaterialTheme.typography.labelSmall,
                        color = MintSpark
                    )
                }
            }

            Button(
                onClick = onStartVideos,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("goal_watch_videos_cta"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DeepForestContainer,
                    contentColor = NeonEmerald
                ),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.6f))
            ) {
                Text(
                    text = "Boost Progress • Watch Daily Videos",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
