package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.EarningLog
import com.example.model.EarningSource
import com.example.model.GiftCardBrand
import com.example.model.GreenMobEconomy
import com.example.model.MobileOperator
import com.example.model.UserWallet
import com.example.model.WithdrawalCatalog
import com.example.model.WithdrawalMethod
import com.example.model.WithdrawalPack
import com.example.model.WithdrawalRequest
import com.example.ui.theme.AmberStreak
import com.example.ui.theme.CarbonCard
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

private enum class WithdrawalSubTab(val label: String) {
    REDEEM("Redeem"),
    COIN_HISTORY("Coins History"),
    PAYOUT_HISTORY("Payouts")
}

@Composable
fun WithdrawalScreen(
    walletState: UiState<UserWallet>,
    earningsState: UiState<List<EarningLog>>,
    withdrawalsState: UiState<List<WithdrawalRequest>>,
    isActionBusy: Boolean,
    onSubmitWithdrawal: (WithdrawalMethod, WithdrawalPack, String, String?, String, () -> Unit) -> Unit,
    onBackToHome: () -> Unit
) {
    BackHandler { onBackToHome() }

    val wallet = (walletState as? UiState.Success)?.data
    val earnings = (earningsState as? UiState.Success)?.data ?: emptyList()
    val withdrawals = (withdrawalsState as? UiState.Success)?.data ?: emptyList()

    val balanceCoins = wallet?.coinBalance ?: 0.0
    val balanceRs = GreenMobEconomy.coinsToRupees(balanceCoins)
    val balanceUsd = GreenMobEconomy.coinsToDollars(balanceCoins)

    var subTab by remember { mutableStateOf(WithdrawalSubTab.REDEEM) }
    var selectedMethod by remember { mutableStateOf(WithdrawalMethod.GIFT_CARD) }

    // Sub-selections per category
    var selectedGiftBrand by remember { mutableStateOf(GiftCardBrand.AMAZON) }
    var selectedOperator by remember { mutableStateOf(MobileOperator.AIRTEL) }

    val packsForMethod = when (selectedMethod) {
        WithdrawalMethod.GIFT_CARD -> WithdrawalCatalog.giftCardPacks
        WithdrawalMethod.UPI_BANK -> WithdrawalCatalog.upiPacks
        WithdrawalMethod.MOBILE_RECHARGE -> WithdrawalCatalog.mobileRechargePacks
        WithdrawalMethod.MLBB_DIAMONDS -> WithdrawalCatalog.mlbbPacks
    }
    var selectedPack by remember(selectedMethod) { mutableStateOf(packsForMethod.first()) }

    // Form fields
    var primaryInput by remember(selectedMethod) { mutableStateOf("") }
    var secondaryInput by remember(selectedMethod) { mutableStateOf("") }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("withdrawal_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column {
                    Text(
                        text = "Withdrawal & History",
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Redeem Gift Cards, UPI Cash, Mobile Recharge & MLBB Diamonds",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }

            // Wallet + Server Counters Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.45f)),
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
                                    text = "SERVER COIN BALANCE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MintSpark
                                )
                                Text(
                                    text = "${GreenMobEconomy.formatCoins(balanceCoins)} GM",
                                    style = MaterialTheme.typography.displaySmall,
                                    color = TextPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = GreenMobEconomy.formatRs(balanceRs),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = NeonEmerald
                                )
                                Text(
                                    text = GreenMobEconomy.formatUsd(balanceUsd),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldCoin
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MiniCounterChip(
                                modifier = Modifier.weight(1f),
                                label = "Tasks Done",
                                value = "${wallet?.totalTasksDone ?: 0}"
                            )
                            MiniCounterChip(
                                modifier = Modifier.weight(1f),
                                label = "Withdrawals",
                                value = "${wallet?.totalWithdrawalsDone ?: 0}"
                            )
                            MiniCounterChip(
                                modifier = Modifier.weight(1f),
                                label = "Security ID",
                                value = wallet?.uniqueSecurityId?.ifBlank { "GM-SYNC" } ?: "GM-SYNC"
                            )
                        }
                    }
                }
            }

            // 3 Sub-Tabs: Redeem | Coins History | Payouts
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WithdrawalSubTab.entries.forEach { tab ->
                        val selected = subTab == tab
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { subTab = tab }
                                .testTag("withdraw_tab_${tab.name.lowercase()}"),
                            color = if (selected) NeonEmerald else CarbonCard,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (selected) NeonEmerald else EmeraldBorder)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = tab.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) VoidBlack else TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            when (subTab) {
                WithdrawalSubTab.REDEEM -> {
                    // 4 Category Selector Grid
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Choose Reward Category",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryChipCard(
                                    modifier = Modifier.weight(1f),
                                    method = WithdrawalMethod.GIFT_CARD,
                                    selected = selectedMethod == WithdrawalMethod.GIFT_CARD,
                                    icon = Icons.Filled.CardGiftcard,
                                    onClick = { selectedMethod = WithdrawalMethod.GIFT_CARD }
                                )
                                CategoryChipCard(
                                    modifier = Modifier.weight(1f),
                                    method = WithdrawalMethod.UPI_BANK,
                                    selected = selectedMethod == WithdrawalMethod.UPI_BANK,
                                    icon = Icons.Filled.AccountBalance,
                                    onClick = { selectedMethod = WithdrawalMethod.UPI_BANK }
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CategoryChipCard(
                                    modifier = Modifier.weight(1f),
                                    method = WithdrawalMethod.MOBILE_RECHARGE,
                                    selected = selectedMethod == WithdrawalMethod.MOBILE_RECHARGE,
                                    icon = Icons.Filled.PhoneAndroid,
                                    onClick = { selectedMethod = WithdrawalMethod.MOBILE_RECHARGE }
                                )
                                CategoryChipCard(
                                    modifier = Modifier.weight(1f),
                                    method = WithdrawalMethod.MLBB_DIAMONDS,
                                    selected = selectedMethod == WithdrawalMethod.MLBB_DIAMONDS,
                                    icon = Icons.Filled.Diamond,
                                    onClick = { selectedMethod = WithdrawalMethod.MLBB_DIAMONDS }
                                )
                            }
                        }
                    }

                    // Category-Specific Logos & Header
                    item {
                        when (selectedMethod) {
                            WithdrawalMethod.GIFT_CARD -> {
                                GiftCardBrandMenu(
                                    selected = selectedGiftBrand,
                                    onSelect = { selectedGiftBrand = it }
                                )
                            }
                            WithdrawalMethod.UPI_BANK -> {
                                UpiBrandHeader()
                            }
                            WithdrawalMethod.MOBILE_RECHARGE -> {
                                MobileOperatorMenu(
                                    selected = selectedOperator,
                                    onSelect = { selectedOperator = it }
                                )
                            }
                            WithdrawalMethod.MLBB_DIAMONDS -> {
                                MlbbHeroHeader()
                            }
                        }
                    }

                    // Pack Selection Grid
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(1.dp, EmeraldBorder),
                            colors = CardDefaults.cardColors(containerColor = CarbonCard)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "Select ${selectedMethod.title} Pack",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                packsForMethod.forEach { pack ->
                                    val isSelected = pack.id == selectedPack.id
                                    val affordable = balanceCoins >= pack.coinsCost
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedPack = pack }
                                            .testTag("pack_${pack.id}"),
                                        color = if (isSelected) DeepForestContainer else VoidBlack.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(
                                            if (isSelected) 1.5.dp else 1.dp,
                                            if (isSelected) NeonEmerald else EmeraldBorder
                                        )
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pack.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = TextPrimary
                                                )
                                                Text(
                                                    text = pack.subtitle,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = TextSecondary
                                                )
                                            }
                                            Surface(
                                                color = if (affordable) NeonEmerald.copy(alpha = 0.16f) else ElevatedCarbon,
                                                shape = RoundedCornerShape(50),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (affordable) NeonEmerald else EmeraldBorder
                                                )
                                            ) {
                                                Text(
                                                    text = "${GreenMobEconomy.formatCoins(pack.coinsCost)} GM",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (affordable) NeonEmerald else GoldCoin,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Fill-up Form & Submit Button
                    item {
                        WithdrawalSubmissionForm(
                            method = selectedMethod,
                            selectedPack = selectedPack,
                            giftBrand = selectedGiftBrand,
                            mobileOperator = selectedOperator,
                            primaryInput = primaryInput,
                            secondaryInput = secondaryInput,
                            onPrimaryChange = { primaryInput = it },
                            onSecondaryChange = { secondaryInput = it },
                            balanceCoins = balanceCoins,
                            isBusy = isActionBusy,
                            onSubmit = { providerLabel, secVal ->
                                onSubmitWithdrawal(
                                    selectedMethod,
                                    selectedPack,
                                    primaryInput,
                                    secVal,
                                    providerLabel
                                ) {
                                    primaryInput = ""
                                    secondaryInput = ""
                                }
                            }
                        )
                    }
                }

                WithdrawalSubTab.COIN_HISTORY -> {
                    if (earnings.isEmpty()) {
                        item {
                            EmptyHistoryCard(
                                title = "No coin rewards recorded yet",
                                subtitle = "Claim daily streak, spin the wheel, or watch videos to see your earning history here."
                            )
                        }
                    } else {
                        items(earnings, key = { it.id }) { log ->
                            val icon = when (log.sourceEnum) {
                                EarningSource.DAILY_LOGIN -> Icons.Filled.LocalFireDepartment
                                EarningSource.SPIN_WIN -> Icons.Filled.Casino
                                EarningSource.VIDEO_WATCH -> Icons.Filled.PlayCircle
                            }
                            val tint = when (log.sourceEnum) {
                                EarningSource.DAILY_LOGIN -> AmberStreak
                                EarningSource.SPIN_WIN -> GoldCoin
                                EarningSource.VIDEO_WATCH -> NeonEmerald
                            }
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, EmeraldBorder),
                                colors = CardDefaults.cardColors(containerColor = CarbonCard)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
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
                                                .background(DeepForestContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = log.sourceEnum.displayName,
                                                tint = tint,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = log.label,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "${log.sourceEnum.displayName} • ${log.dateKey}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary
                                            )
                                        }
                                    }
                                    Text(
                                        text = "+${GreenMobEconomy.formatCoins(log.amount)} GM",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NeonEmerald,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                WithdrawalSubTab.PAYOUT_HISTORY -> {
                    if (withdrawals.isEmpty()) {
                        item {
                            EmptyHistoryCard(
                                title = "No withdrawal requests yet",
                                subtitle = "Pick a Gift Card, UPI, Mobile Recharge, or MLBB Diamond pack in the Redeem tab."
                            )
                        }
                    } else {
                        items(withdrawals, key = { it.id }) { req ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, EmeraldBorder),
                                colors = CardDefaults.cardColors(containerColor = CarbonCard)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val headerText = if (req.serialId.isNotBlank()) {
                                            "#${req.serialId} • ${req.providerDetail}"
                                        } else {
                                            req.providerDetail
                                        }
                                        Text(
                                            text = headerText,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = DeepForestContainer,
                                            shape = RoundedCornerShape(50),
                                            border = BorderStroke(1.dp, GoldCoin.copy(alpha = 0.5f))
                                        ) {
                                            Text(
                                                text = req.statusEnum.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldCoin,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    val destText = if (req.secondaryInfo.isNullOrBlank()) {
                                        "Target: ${req.destination}"
                                    } else {
                                        "Target: ${req.destination} • ${req.secondaryInfo}"
                                    }
                                    Text(
                                        text = destText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "Coins: -${GreenMobEconomy.formatCoins(req.coinsDeducted)} GM",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = NeonEmerald
                                        )
                                        if (req.userSecurityId.isNotBlank()) {
                                            Text(
                                                text = "ID: ${req.userSecurityId}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MintSpark
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MiniCounterChip(
    modifier: Modifier = Modifier,
    label: String,
    value: String
) {
    Surface(
        modifier = modifier,
        color = VoidBlack.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, EmeraldBorder)
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryChipCard(
    modifier: Modifier = Modifier,
    method: WithdrawalMethod,
    selected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("withdraw_method_${method.name.lowercase()}"),
        color = if (selected) DeepForestContainer else CarbonCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) NeonEmerald else EmeraldBorder)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(VoidBlack.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = method.title,
                    tint = if (selected) NeonEmerald else TextSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = method.shortTitle,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GiftCardBrandMenu(
    selected: GiftCardBrand,
    onSelect: (GiftCardBrand) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldBorder),
        colors = CardDefaults.cardColors(containerColor = CarbonCard)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Select Gift Card Brand",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                GiftCardBrand.entries.forEach { brand ->
                    val isSelected = brand == selected
                    val accent = Color(brand.accentHex)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelect(brand) }
                            .testTag("gift_brand_${brand.name.lowercase()}"),
                        color = if (isSelected) DeepForestContainer else VoidBlack.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, if (isSelected) accent else EmeraldBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = brand.badgeCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column {
                                Text(
                                    text = brand.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "E-Voucher",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UpiBrandHeader() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldBorder),
        colors = CardDefaults.cardColors(containerColor = CarbonCard)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF0E3A24)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "UPI",
                    style = MaterialTheme.typography.titleMedium,
                    color = NeonEmerald,
                    fontWeight = FontWeight.Bold
                )
            }
            Column {
                Text(
                    text = "UPI / Instant Bank Transfer",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Text(
                    text = "Supports GPay, PhonePe, Paytm, BHIM & all Indian bank UPI IDs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
private fun MobileOperatorMenu(
    selected: MobileOperator,
    onSelect: (MobileOperator) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldBorder),
        colors = CardDefaults.cardColors(containerColor = CarbonCard)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Choose Telecom Operator",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MobileOperator.entries.forEach { op ->
                    val isSelected = op == selected
                    val accent = Color(op.accentHex)
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onSelect(op) }
                            .testTag("operator_${op.name.lowercase()}"),
                        color = if (isSelected) DeepForestContainer else VoidBlack.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, if (isSelected) NeonEmerald else EmeraldBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = op.badgeCode,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = op.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isSelected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MlbbHeroHeader() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, NeonEmerald.copy(alpha = 0.5f)),
        colors = CardDefaults.cardColors(containerColor = CarbonCard)
    ) {
        Column {
            Image(
                painter = painterResource(id = R.drawable.img_mlbb_diamonds),
                contentDescription = "Mobile Legends Bang Bang Diamond Recharge Emblem",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(146.dp),
                contentScale = ContentScale.Crop
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DeepForestContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Diamond,
                        contentDescription = "Diamonds",
                        tint = NeonEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = "Mobile Legends: Bang Bang",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Diamond & Weekly Pass Recharge • Enter Game ID & Server",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
            }
        }
    }
}

@Composable
private fun WithdrawalSubmissionForm(
    method: WithdrawalMethod,
    selectedPack: WithdrawalPack,
    giftBrand: GiftCardBrand,
    mobileOperator: MobileOperator,
    primaryInput: String,
    secondaryInput: String,
    onPrimaryChange: (String) -> Unit,
    onSecondaryChange: (String) -> Unit,
    balanceCoins: Double,
    isBusy: Boolean,
    onSubmit: (providerLabel: String, secondaryValue: String?) -> Unit
) {
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = NeonEmerald,
        unfocusedBorderColor = EmeraldBorder,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        focusedLabelColor = NeonEmerald,
        unfocusedLabelColor = TextSecondary
    )

    val affordable = balanceCoins >= selectedPack.coinsCost
    val validInputs = when (method) {
        WithdrawalMethod.GIFT_CARD -> primaryInput.trim().contains("@") && primaryInput.trim().length >= 5
        WithdrawalMethod.UPI_BANK -> primaryInput.trim().contains("@") && secondaryInput.trim().length >= 10
        WithdrawalMethod.MOBILE_RECHARGE -> primaryInput.trim().filter { it.isDigit() }.length >= 10
        WithdrawalMethod.MLBB_DIAMONDS -> primaryInput.trim().length >= 4 && secondaryInput.trim().length >= 3
    }

    val providerDetail = when (method) {
        WithdrawalMethod.GIFT_CARD -> "${giftBrand.displayName} • ${selectedPack.title}"
        WithdrawalMethod.UPI_BANK -> "UPI Transfer • ${selectedPack.title}"
        WithdrawalMethod.MOBILE_RECHARGE -> "${mobileOperator.displayName} • ${selectedPack.title}"
        WithdrawalMethod.MLBB_DIAMONDS -> "MLBB • ${selectedPack.title}"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, EmeraldBorder),
        colors = CardDefaults.cardColors(containerColor = CarbonCard)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Delivery Details",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )

            when (method) {
                WithdrawalMethod.GIFT_CARD -> {
                    OutlinedTextField(
                        value = primaryInput,
                        onValueChange = onPrimaryChange,
                        label = { Text("Email Address (for Gift Card Code)") },
                        placeholder = { Text("you@example.com") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_primary_input")
                    )
                }
                WithdrawalMethod.UPI_BANK -> {
                    OutlinedTextField(
                        value = primaryInput,
                        onValueChange = onPrimaryChange,
                        label = { Text("UPI ID") },
                        placeholder = { Text("username@okaxis") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_primary_input")
                    )
                    OutlinedTextField(
                        value = secondaryInput,
                        onValueChange = onSecondaryChange,
                        label = { Text("Phone Number") },
                        placeholder = { Text("10-digit mobile number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_secondary_input")
                    )
                }
                WithdrawalMethod.MOBILE_RECHARGE -> {
                    OutlinedTextField(
                        value = primaryInput,
                        onValueChange = onPrimaryChange,
                        label = { Text("${mobileOperator.displayName} Mobile Number") },
                        placeholder = { Text("10-digit mobile number") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_primary_input")
                    )
                }
                WithdrawalMethod.MLBB_DIAMONDS -> {
                    OutlinedTextField(
                        value = primaryInput,
                        onValueChange = onPrimaryChange,
                        label = { Text("Game ID (User ID)") },
                        placeholder = { Text("e.g. 123456789") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_primary_input")
                    )
                    OutlinedTextField(
                        value = secondaryInput,
                        onValueChange = onSecondaryChange,
                        label = { Text("Game Server (Zone ID)") },
                        placeholder = { Text("e.g. 2045") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("withdraw_secondary_input")
                    )
                }
            }

            if (!affordable) {
                val deficit = selectedPack.coinsCost - balanceCoins
                Text(
                    text = "Need ${GreenMobEconomy.formatCoins(deficit)} more GM Coins for ${selectedPack.title}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GoldCoin
                )
            }

            Button(
                onClick = {
                    val sec = when (method) {
                        WithdrawalMethod.UPI_BANK -> "Phone: ${secondaryInput.trim()}"
                        WithdrawalMethod.MLBB_DIAMONDS -> "Server: ${secondaryInput.trim()}"
                        else -> null
                    }
                    onSubmit(providerDetail, sec)
                },
                enabled = affordable && validInputs && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("submit_withdrawal_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NeonEmerald,
                    contentColor = VoidBlack,
                    disabledContainerColor = ElevatedCarbon,
                    disabledContentColor = TextSecondary
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = "Redeem",
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Redeem ${selectedPack.title} (${GreenMobEconomy.formatCoins(selectedPack.coinsCost)} GM)",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryCard(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, EmeraldBorder),
        colors = CardDefaults.cardColors(containerColor = CarbonCard)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.History,
                contentDescription = title,
                tint = TextSecondary,
                modifier = Modifier.size(32.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}
