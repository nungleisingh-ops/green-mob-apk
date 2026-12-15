package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.random.Random

object GreenMobEconomy {
    const val COINS_PER_RUPEE = 21.4
    const val COINS_PER_DOLLAR = 1862.0
    const val MIN_WITHDRAWAL_RS = 349.0
    const val MIN_WITHDRAWAL_COINS = 349.0 * COINS_PER_RUPEE // 7468.6 coins
    const val MAX_VIDEOS_PER_DAY = 50
    const val VIDEO_REWARD_COINS = 5.0
    const val MAX_STREAK_DAYS = 14
    const val BASE_DAILY_COINS = 2.0
    const val DAILY_MULTIPLIER = 1.5
    const val REFERRAL_MULTIPLIER = 1.5
    const val REFERRAL_BONUS_HOURS_PER_FRIEND = 24L
    const val ONE_DAY_MILLIS = 24L * 60L * 60L * 1000L

    fun generateUniqueSecurityId(uid: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
        val hex = digest.take(5).joinToString("") { "%02X".format(it) }
        return "GM-$hex"
    }

    fun generateReferralCode(uid: String): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val digest = MessageDigest.getInstance("SHA-256").digest("ref:$uid".toByteArray(Charsets.UTF_8))
        val suffix = (0 until 6).map { idx ->
            val byteVal = digest[idx].toInt() and 0xFF
            alphabet[byteVal % alphabet.length]
        }.joinToString("")
        return "GM$suffix"
    }

    fun formatSerialId(serialNumber: Long): String {
        return "SR-${serialNumber.toString().padStart(6, '0')}"
    }

    fun applyReferralMultiplier(baseCoins: Double, boostActive: Boolean): Double {
        return if (boostActive) round2(baseCoins * REFERRAL_MULTIPLIER) else round2(baseCoins)
    }

    fun computeExtendedReferralExpiryMs(
        currentExpiresAtMs: Long,
        nowMillis: Long,
        newFriendCount: Int = 1
    ): Long {
        if (newFriendCount <= 0) return currentExpiresAtMs
        val baseStart = maxOf(currentExpiresAtMs, nowMillis)
        return baseStart + (newFriendCount.toLong() * ONE_DAY_MILLIS)
    }

    fun remainingBonusDays(expiresAtMs: Long, nowMillis: Long): Int {
        val remaining = expiresAtMs - nowMillis
        if (remaining <= 0L) return 0
        return ceil(remaining.toDouble() / ONE_DAY_MILLIS.toDouble()).toInt()
    }

    fun formatRemainingBoostDuration(expiresAtMs: Long, nowMillis: Long): String {
        val remaining = expiresAtMs - nowMillis
        if (remaining <= 0L) return "Inactive"
        val totalHours = remaining / (60L * 60L * 1000L)
        val days = totalHours / 24L
        val hours = totalHours % 24L
        val mins = (remaining / (60L * 1000L)) % 60L
        return when {
            days > 0 -> "${days}d ${hours}h left"
            hours > 0 -> "${hours}h ${mins}m left"
            else -> "${mins.coerceAtLeast(1)}m left"
        }
    }

    fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0

    fun coinsToRupees(coins: Double): Double = coins / COINS_PER_RUPEE

    fun coinsToDollars(coins: Double): Double = coins / COINS_PER_DOLLAR

    fun dailyRewardForDay(day: Int): Double {
        val clampedDay = day.coerceIn(1, MAX_STREAK_DAYS)
        return round2(BASE_DAILY_COINS * DAILY_MULTIPLIER.pow(clampedDay - 1))
    }

    fun computeNextStreakDay(
        currentStreakDay: Int,
        lastCheckInDate: String,
        todayKey: String,
        yesterdayKey: String
    ): Int {
        if (lastCheckInDate == todayKey) return currentStreakDay
        if (lastCheckInDate == yesterdayKey) {
            return if (currentStreakDay >= MAX_STREAK_DAYS || currentStreakDay <= 0) 1 else currentStreakDay + 1
        }
        return 1
    }

    fun todayDateKey(): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Calendar.getInstance().time)
    }

    fun yesterdayDateKey(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(cal.time)
    }

    fun lastNDaysKeys(days: Int = 7): List<String> {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
        return List(days) {
            val key = formatter.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            key
        }
    }

    fun shortDayLabel(dateKey: String): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val date = parser.parse(dateKey) ?: return dateKey.takeLast(2)
            SimpleDateFormat("EEE", Locale.US).format(date)
        } catch (_: Exception) {
            dateKey.takeLast(2)
        }
    }

    fun formatCoins(coins: Double): String {
        return if (coins % 1.0 == 0.0) {
            String.format(Locale.US, "%,.0f", coins)
        } else {
            String.format(Locale.US, "%,.2f", coins)
        }
    }

    fun formatRs(rupees: Double): String = String.format(Locale.US, "₹%,.2f", rupees)

    fun formatUsd(dollars: Double): String = String.format(Locale.US, "$%,.3f", dollars)

    data class SpinTier(
        val coins: Double,
        val probabilityPercent: Double,
        val label: String
    )

    val spinTiers = listOf(
        SpinTier(2.0, 50.0, "2 Coins"),
        SpinTier(2.25, 25.0, "2.25 Coins"),
        SpinTier(2.5, 17.0, "2.5 Coins"),
        SpinTier(4.5, 5.0, "4.5 Coins"),
        SpinTier(5.0, 2.5, "5 Coins")
    )

    fun rollSpinReward(roll: Double = Random.nextDouble(0.0, 99.5)): SpinTier {
        return when {
            roll < 50.0 -> spinTiers[0]
            roll < 75.0 -> spinTiers[1]
            roll < 92.0 -> spinTiers[2]
            roll < 97.0 -> spinTiers[3]
            else -> spinTiers[4]
        }
    }
}

enum class EarningSource(val displayName: String) {
    DAILY_LOGIN("Daily Login"),
    SPIN_WIN("Spin & Win"),
    VIDEO_WATCH("Watch Video");

    companion object {
        fun fromRaw(raw: String): EarningSource =
            entries.firstOrNull { it.name == raw } ?: VIDEO_WATCH
    }
}

enum class GoalType(val title: String, val subtitle: String) {
    RECHARGE("Mobile Recharge", "₹349 Prepaid Plan (28 Days)"),
    GIFT_CARD("Gift Card", "₹349 Amazon / Flipkart"),
    UPI_BANK("UPI / Bank", "₹349 Direct Instant Payout");

    companion object {
        fun fromRaw(raw: String): GoalType =
            entries.firstOrNull { it.name == raw } ?: RECHARGE
    }
}

enum class WithdrawalMethod(val title: String, val shortTitle: String) {
    GIFT_CARD("Gift Card", "Gift Card"),
    UPI_BANK("UPI / Bank Transfer", "UPI / Bank"),
    MOBILE_RECHARGE("Mobile Recharge", "Recharge"),
    MLBB_DIAMONDS("Mobile Legends Diamonds", "MLBB");

    companion object {
        fun fromRaw(raw: String): WithdrawalMethod =
            entries.firstOrNull { it.name == raw } ?: UPI_BANK
    }
}

data class WithdrawalPack(
    val id: String,
    val title: String,
    val subtitle: String,
    val amountRs: Double,
    val coinsCost: Double
)

enum class GiftCardBrand(val displayName: String, val badgeCode: String, val accentHex: Long) {
    AMAZON("Amazon Pay", "AMZ", 0xFFFF9900),
    FLIPKART("Flipkart", "FLK", 0xFF2874F0)
}

enum class MobileOperator(val displayName: String, val badgeCode: String, val accentHex: Long) {
    AIRTEL("Airtel", "AIR", 0xFFE40000),
    JIO("Jio", "JIO", 0xFF0A2885),
    VI("Vi", "Vi", 0xFFEE2737),
    BSNL("BSNL", "BSNL", 0xFF008751)
}

object WithdrawalCatalog {
    val giftCardPacks = listOf(
        WithdrawalPack("gc_100", "₹100 Gift Card", "Instant email voucher", 100.0, 2144.0),
        WithdrawalPack("gc_250", "₹250 Gift Card", "Instant email voucher", 250.0, 5360.0),
        WithdrawalPack("gc_500", "₹500 Gift Card", "Instant email voucher", 500.0, 10720.0),
        WithdrawalPack("gc_750", "₹750 Gift Card", "Instant email voucher", 750.0, 16080.0),
        WithdrawalPack("gc_1000", "₹1,000 Gift Card", "Instant email voucher", 1000.0, 21440.0)
    )

    val upiPacks = listOf(
        WithdrawalPack("upi_100", "₹100 UPI Cash", "Direct bank / UPI", 100.0, 2144.0),
        WithdrawalPack("upi_250", "₹250 UPI Cash", "Direct bank / UPI", 250.0, 5360.0),
        WithdrawalPack("upi_500", "₹500 UPI Cash", "Direct bank / UPI", 500.0, 10720.0),
        WithdrawalPack("upi_750", "₹750 UPI Cash", "Direct bank / UPI", 750.0, 16080.0),
        WithdrawalPack("upi_1000", "₹1,000 UPI Cash", "Direct bank / UPI", 1000.0, 21440.0)
    )

    val mobileRechargePacks = listOf(
        WithdrawalPack("mob_22", "₹22 • 1GB Pack", "Data booster pack", 22.0, 471.0),
        WithdrawalPack("mob_33", "₹33 • 2GB Pack", "High-speed data pack", 33.0, 707.0),
        WithdrawalPack("mob_349", "₹349 • 28 Days Unlimited 5G + 2GB/Day", "Popular 1-month plan", 349.0, 7468.0),
        WithdrawalPack("mob_399", "₹399 • 4G+5G Unlimited 28 Days", "All-unlimited combo", 399.0, 8539.0)
    )

    val mlbbPacks = listOf(
        WithdrawalPack("mlbb_5", "5 Diamonds", "Instant top-up", 15.0, 322.0),
        WithdrawalPack("mlbb_11", "11 Diamonds", "Instant top-up", 23.0, 494.0),
        WithdrawalPack("mlbb_14", "14 Diamonds", "Instant top-up", 25.0, 536.0),
        WithdrawalPack("mlbb_weekly", "1x Weekly Diamond Pass", "7-day diamond pass", 170.0, 3645.0)
    )
}

enum class WithdrawalStatus(val label: String) {
    PENDING("Processing"),
    COMPLETED("Completed");

    companion object {
        fun fromRaw(raw: String): WithdrawalStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserWallet(
    @DocumentId val id: String = "",
    val userId: String = "",
    val uniqueSecurityId: String = "",
    val referralCode: String = "",
    val referredByCode: String = "",
    val referredByUid: String = "",
    val referralCount: Long = 0L,
    val referralBonusExpiresAtMs: Long = 0L,
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val coinBalance: Double = 0.0,
    val totalEarnedCoins: Double = 0.0,
    val streakDay: Long = 0L,
    val lastCheckInDate: String = "",
    val videosWatchedToday: Long = 0L,
    val lastVideoDate: String = "",
    val totalSpins: Long = 0L,
    val totalVideosWatched: Long = 0L,
    val totalTasksDone: Long = 0L,
    val totalWithdrawalsDone: Long = 0L,
    val preferredGoal: String = GoalType.RECHARGE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun effectiveVideosToday(todayKey: String): Int =
        if (lastVideoDate == todayKey) videosWatchedToday.toInt().coerceIn(0, GreenMobEconomy.MAX_VIDEOS_PER_DAY) else 0

    fun isDailyClaimedToday(todayKey: String): Boolean = lastCheckInDate == todayKey

    fun isReferralBoostActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        referralBonusExpiresAtMs > nowMillis

    fun activeReferralDaysRemaining(nowMillis: Long = System.currentTimeMillis()): Int =
        GreenMobEconomy.remainingBonusDays(referralBonusExpiresAtMs, nowMillis)

    fun nextClaimableDay(todayKey: String, yesterdayKey: String): Int {
        return if (isDailyClaimedToday(todayKey)) {
            streakDay.toInt().coerceIn(1, GreenMobEconomy.MAX_STREAK_DAYS)
        } else {
            GreenMobEconomy.computeNextStreakDay(
                currentStreakDay = streakDay.toInt(),
                lastCheckInDate = lastCheckInDate,
                todayKey = todayKey,
                yesterdayKey = yesterdayKey
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class EarningLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val source: String = EarningSource.VIDEO_WATCH.name,
    val amount: Double = 0.0,
    val dateKey: String = "",
    val label: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val sourceEnum: EarningSource get() = EarningSource.fromRaw(source)
}

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val serialNumber: Long = 0L,
    val serialId: String = "",
    val userId: String = "",
    val userSecurityId: String = "",
    val method: String = WithdrawalMethod.UPI_BANK.name,
    val amountRs: Double = 100.0,
    val coinsDeducted: Double = 2144.0,
    val destination: String = "",
    val secondaryInfo: String? = null,
    val providerDetail: String = "",
    val status: String = WithdrawalStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val methodEnum: WithdrawalMethod get() = WithdrawalMethod.fromRaw(method)
    val statusEnum: WithdrawalStatus get() = WithdrawalStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FriendReferralRecord(
    @DocumentId val id: String = "",
    val claimerUid: String = "",
    val claimerName: String = "",
    val referrerUid: String = "",
    val codeUsed: String = "",
    val multiplier: Double = GreenMobEconomy.REFERRAL_MULTIPLIER,
    val bonusHours: Long = GreenMobEconomy.REFERRAL_BONUS_HOURS_PER_FRIEND,
    val bonusApplied: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class VideoTaskItem(
    val id: String,
    val title: String,
    val category: String,
    val durationSeconds: Int,
    val rewardCoins: Double,
    val sponsorTag: String
)

object VideoCatalog {
    val items = listOf(
        VideoTaskItem("v1", "Next-Gen Solar Microgrids", "CleanTech", 6, GreenMobEconomy.VIDEO_REWARD_COINS, "AdMob Rewarded • EcoPower"),
        VideoTaskItem("v2", "Smart UPI Cashback Hacks", "FinTech", 6, GreenMobEconomy.VIDEO_REWARD_COINS, "AdMob Rewarded • PayPulse"),
        VideoTaskItem("v3", "EV Battery Fast-Charge Lab", "Mobility", 7, GreenMobEconomy.VIDEO_REWARD_COINS, "AdMob Rewarded • VoltDrive"),
        VideoTaskItem("v4", "Zero-Fee Digital Savings", "Finance", 5, GreenMobEconomy.VIDEO_REWARD_COINS, "AdMob Rewarded • MintVault"),
        VideoTaskItem("v5", "Neon Arena Mobile Championship", "Gaming", 7, GreenMobEconomy.VIDEO_REWARD_COINS, "AdMob Rewarded • ApexPlay"),
        VideoTaskItem("v6", "AI Pocket Cloud Backup", "Cloud", 6, GreenMobEconomy.VIDEO_REWARD_COINS, "AdMob Rewarded • SyncGrid"),
        VideoTaskItem("v7", "5G Ultra-Low Latency Streaming", "Telecom", 5, GreenMobEconomy.VIDEO_REWARD_COINS, "AdMob Rewarded • AirWave"),
        VideoTaskItem("v8", "Carbon-Neutral E-Commerce", "Retail", 6, GreenMobEconomy.VIDEO_REWARD_COINS, "AdMob Rewarded • LeafCart")
    )
}
