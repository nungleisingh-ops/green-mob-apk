package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.FriendReferralRecord
import com.example.model.GreenMobEconomy
import com.example.model.UserWallet
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.DeepForestContainer
import com.example.ui.theme.EmeraldBorder
import com.example.ui.theme.GoldCoin
import com.example.ui.theme.MintSpark
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.UiState
import java.util.Locale

@Composable
fun ProfileScreen(
    walletState: UiState<UserWallet>,
    referralsState: UiState<List<FriendReferralRecord>>,
    isActionBusy: Boolean,
    onApplyReferralCode: (String, () -> Unit) -> Unit,
    onSignOut: () -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler { onBackToHome() }

    val context = LocalContext.current
    val wallet = (walletState as? UiState.Success)?.data
    val referrals = (referralsState as? UiState.Success)?.data ?: emptyList()
    val securityId = wallet?.uniqueSecurityId?.ifBlank {
        wallet.userId.takeIf { it.isNotBlank() }?.let { GreenMobEconomy.generateUniqueSecurityId(it) } ?: "GM-PENDING"
    } ?: "GM-PENDING"
    val myReferralCode = wallet?.referralCode?.ifBlank {
        wallet.userId.takeIf { it.isNotBlank() }?.let { GreenMobEconomy.generateReferralCode(it) } ?: "GMWAIT00"
    } ?: "GMWAIT00"

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .testTag("profile_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "Profile & Security",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary
                )
            }

            // User Identity & Anti-Tamper Unique Security ID
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
                    colors = CardDefaults.cardColors(containerColor = CarbonCard)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            val photo = wallet?.photoUrl
                            if (!photo.isNullOrBlank()) {
                                AsyncImage(
                                    model = photo,
                                    contentDescription = "User avatar",
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, NeonEmerald, CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(CircleShape)
                                        .background(DeepForestContainer)
                                        .border(2.dp, NeonEmerald, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val initials = (wallet?.displayName?.firstOrNull() ?: 'G').uppercaseChar()
                                    Text(
                                        text = initials.toString(),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = NeonEmerald
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = wallet?.displayName?.ifBlank { "GreenMob Earner" } ?: "GreenMob Earner",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = TextPrimary
                                )
                                Text(
                                    text = wallet?.email?.ifBlank { "Google Linked Account" } ?: "Google Linked Account",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            }
                        }

                        // Unique Per-User Security ID Bar
                        Surface(
                            color = DeepForestContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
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
                                    Icon(
                                        imageVector = Icons.Filled.Security,
                                        contentDescription = "Unique Security ID",
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Column {
                                        Text(
                                            text = "UNIQUE SECURITY ID",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MintSpark
                                        )
                                        Text(
                                            text = securityId,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = TextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("GreenMob Security ID", securityId))
                                        Toast.makeText(context, "Security ID copied", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.testTag("copy_security_id_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy Security ID",
                                        tint = NeonEmerald,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Server-Recorded Metrics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatBox(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.AccountBalanceWallet,
                        tint = NeonEmerald,
                        label = "Server Coins",
                        value = GreenMobEconomy.formatCoins(wallet?.coinBalance ?: 0.0)
                    )
                    StatBox(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.CheckCircle,
                        tint = MintSpark,
                        label = "Tasks Done",
                        value = String.format(Locale.US, "%,d", wallet?.totalTasksDone ?: 0L)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatBox(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.Payments,
                        tint = GoldCoin,
                        label = "Withdrawals Done",
                        value = String.format(Locale.US, "%,d", wallet?.totalWithdrawalsDone ?: 0L)
                    )
                    StatBox(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Filled.LocalFireDepartment,
                        tint = AmberStreak,
                        label = "Streak Cycle",
                        value = "${wallet?.streakDay ?: 0} / 14"
                    )
                }
            }

            // Friend Referral Program (1.5x earning boost for 1 day per friend)
            item {
                FriendReferralSectionCard(
                    wallet = wallet,
                    myReferralCode = myReferralCode,
                    referrals = referrals,
                    isBusy = isActionBusy,
                    onCopyCode = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("GreenMob Referral Code", myReferralCode))
                        Toast.makeText(context, "Referral code copied: $myReferralCode", Toast.LENGTH_SHORT).show()
                    },
                    onShareCode = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Join GreenMob and earn rewards! Use my friend referral code $myReferralCode so we unlock 1.5x coin earning boosts."
                            )
                        }
                        safeLaunchIntent(context, Intent.createChooser(shareIntent, "Share Referral Code"))
                    },
                    onApplyCode = onApplyReferralCode
                )
            }

            // 5-Star Play Store Review Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.5f)),
                    colors = CardDefaults.cardColors(containerColor = CarbonCard)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(5) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "5 Star",
                                    tint = GoldCoin,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Love GreenMob?",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }
                        Text(
                            text = "Support our team by rating GreenMob 5 stars on the Google Play Store!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Button(
                            onClick = { openPlayStoreListing(context) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("rate_play_store_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldCoin,
                                contentColor = VoidBlack
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = "Rate 5 stars",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Rate 5 Stars on Play Store",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // About Us Section (Email, Contact Number, Instagram)
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("about_us_card"),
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
                                contentDescription = "About Us",
                                tint = NeonEmerald
                            )
                            Text(
                                text = "About Us • NewLite Technology",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                        }

                        AboutContactRow(
                            icon = Icons.Filled.Email,
                            label = "Email Support",
                            value = "newlitetechnology09@gmail.com",
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = Uri.parse("mailto:newlitetechnology09@gmail.com")
                                    putExtra(Intent.EXTRA_SUBJECT, "GreenMob Support ($securityId)")
                                }
                                safeLaunchIntent(context, intent)
                            }
                        )

                        AboutContactRow(
                            icon = Icons.Filled.Call,
                            label = "Contact Number",
                            value = "8259962550",
                            onClick = {
                                val intent = Intent(Intent.ACTION_DIAL).apply {
                                    data = Uri.parse("tel:8259962550")
                                }
                                safeLaunchIntent(context, intent)
                            }
                        )

                        AboutContactRow(
                            icon = Icons.Filled.Public,
                            label = "Instagram",
                            value = "@newlitetechnology09",
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://www.instagram.com/newlitetechnology09/")
                                )
                                safeLaunchIntent(context, intent)
                            }
                        )
                    }
                }
            }

            // Exchange Rate Reference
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
                        Text(
                            text = "GreenMob Exchange Rates",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        RateLine("1 Indian Rupee (₹1)", "21.4 GM Coins")
                        RateLine("1 US Dollar ($1)", "1,862 GM Coins")
                        RateLine("Daily Video Cap", "50 Videos / Day")
                        RateLine("Daily Login Cycle", "2 Coins × 1.5/day (Resets after Day 14)")
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("sign_out_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, DangerCrimson.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = DangerCrimson)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = "Sign out",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Sign Out",
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

private fun openPlayStoreListing(context: Context) {
    val pkg = context.packageName
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(marketIntent)
    } catch (_: Exception) {
        val webIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("https://play.google.com/store/apps/details?id=$pkg")
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        safeLaunchIntent(context, webIntent)
    }
}

private fun safeLaunchIntent(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No compatible app found to open link.", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun AboutContactRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = VoidBlack.copy(alpha = 0.55f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, EmeraldBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(DeepForestContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = NeonEmerald,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Text(text = value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
            }
        }
    }
}

@Composable
private fun StatBox(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    tint: Color,
    label: String,
    value: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldBorder),
        colors = CardDefaults.cardColors(containerColor = CarbonCard)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun RateLine(left: String, right: String) {
    Surface(
        color = VoidBlack.copy(alpha = 0.45f),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(text = left, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text(text = right, style = MaterialTheme.typography.labelMedium, color = NeonEmerald)
        }
    }
}

@Composable
private fun FriendReferralSectionCard(
    wallet: UserWallet?,
    myReferralCode: String,
    referrals: List<FriendReferralRecord>,
    isBusy: Boolean,
    onCopyCode: () -> Unit,
    onShareCode: () -> Unit,
    onApplyCode: (String, () -> Unit) -> Unit
) {
    val nowMs = System.currentTimeMillis()
    val isBoostActive = wallet?.isReferralBoostActive(nowMs) == true
    val activeDays = wallet?.activeReferralDaysRemaining(nowMs) ?: 0
    val durationLabel = GreenMobEconomy.formatRemainingBoostDuration(
        wallet?.referralBonusExpiresAtMs ?: 0L,
        nowMs
    )
    val alreadyReferredCode = wallet?.referredByCode?.takeIf { it.isNotBlank() }
    var friendCodeInput by remember { mutableStateOf("") }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("friend_referral_card"),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, if (isBoostActive) GoldCoin.copy(alpha = 0.7f) else NeonEmerald.copy(alpha = 0.45f)),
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
                        imageVector = Icons.Filled.GroupAdd,
                        contentDescription = "Friend Referrals",
                        tint = if (isBoostActive) GoldCoin else NeonEmerald
                    )
                    Column {
                        Text(
                            text = "Friend Referral Boost (1.5x)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "1 day of 1.5x earning coins per friend invited",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                    }
                }
                Surface(
                    color = if (isBoostActive) GoldCoin else DeepForestContainer,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, if (isBoostActive) GoldCoin else EmeraldBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = if (isBoostActive) VoidBlack else NeonEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isBoostActive) "1.5x ACTIVE" else "1.5x / FRIEND",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isBoostActive) VoidBlack else NeonEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Proportional active bonus metrics
            Surface(
                color = DeepForestContainer,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, EmeraldBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "FRIENDS JOINED",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintSpark
                        )
                        Text(
                            text = "${wallet?.referralCount ?: 0} Friend(s)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "ACTIVE 1.5x BONUSES",
                            style = MaterialTheme.typography.labelSmall,
                            color = MintSpark
                        )
                        Text(
                            text = if (isBoostActive) "$activeDays day(s) • $durationLabel" else "0 active days",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isBoostActive) GoldCoin else TextSecondary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // My shareable code row
            Surface(
                color = VoidBlack.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "YOUR REFERRAL CODE",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                        Text(
                            text = myReferralCode,
                            style = MaterialTheme.typography.titleLarge,
                            color = NeonEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onCopyCode,
                            modifier = Modifier.testTag("copy_referral_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy Referral Code",
                                tint = NeonEmerald
                            )
                        }
                        IconButton(
                            onClick = onShareCode,
                            modifier = Modifier.testTag("share_referral_code_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Share,
                                contentDescription = "Share Referral Code",
                                tint = GoldCoin
                            )
                        }
                    }
                }
            }

            // Redeem a friend's referral code
            if (alreadyReferredCode != null) {
                Surface(
                    color = VoidBlack.copy(alpha = 0.45f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, EmeraldBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = "Referral linked",
                            tint = NeonEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Friend Referral Code Linked: $alreadyReferredCode",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = friendCodeInput,
                        onValueChange = { friendCodeInput = it.uppercase().take(16) },
                        label = { Text("Enter Friend's Code") },
                        placeholder = { Text("GMXXXXXX") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("friend_referral_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = NeonEmerald,
                            unfocusedBorderColor = EmeraldBorder,
                            focusedTextColor = TextPrimary,
                            unfocusedTextColor = TextPrimary,
                            focusedLabelColor = NeonEmerald,
                            unfocusedLabelColor = TextSecondary
                        )
                    )
                    Button(
                        onClick = {
                            onApplyCode(friendCodeInput) {
                                friendCodeInput = ""
                            }
                        },
                        enabled = !isBusy && friendCodeInput.trim().length >= 6,
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("apply_referral_code_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NeonEmerald,
                            contentColor = VoidBlack
                        )
                    ) {
                        Text("Apply", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (referrals.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Referred Friends (${referrals.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MintSpark
                    )
                    referrals.take(5).forEach { ref ->
                        Surface(
                            color = VoidBlack.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ref.claimerName.ifBlank { "GreenMob Friend" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "+1 Day • 1.5x Boost",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldCoin,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
