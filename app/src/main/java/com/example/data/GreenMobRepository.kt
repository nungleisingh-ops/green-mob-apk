package com.example.data

import android.content.Context
import com.example.R
import com.example.model.EarningLog
import com.example.model.EarningSource
import com.example.model.FriendReferralRecord
import com.example.model.GoalType
import com.example.model.GreenMobEconomy
import com.example.model.UserWallet
import com.example.model.WithdrawalMethod
import com.example.model.WithdrawalPack
import com.example.model.WithdrawalRequest
import com.example.model.WithdrawalStatus
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

data class DailyClaimOutcome(
    val claimedDay: Int,
    val coinsEarned: Double,
    val resetAfterCycle: Boolean,
    val referralBoostApplied: Boolean = false
)

data class VideoRewardOutcome(
    val watchedToday: Int,
    val coinsEarned: Double,
    val referralBoostApplied: Boolean = false
)

data class ReferralSyncOutcome(
    val newlyAppliedFriends: Int,
    val newExpiryMs: Long
)

data class WithdrawalSubmitOutcome(
    val serialNumber: Long,
    val serialId: String
)

class GreenMobRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeUserWallet(userId: String): Flow<UserWallet?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserWallet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeRecentEarnings(userId: String): Flow<List<EarningLog>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/earnings"
        emitAll(
            db.collection("users").document(userId).collection("earnings")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(EarningLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeWithdrawals(userId: String): Flow<List<WithdrawalRequest>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/withdrawals"
        emitAll(
            db.collection("users").document(userId).collection("withdrawals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(WithdrawalRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeReferrals(userId: String): Flow<List<FriendReferralRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/referrals"
        emitAll(
            db.collection("users").document(userId).collection("referrals")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FriendReferralRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserWallet(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snapshot = docRef.get().await()
            val safeName = (user.displayName?.trim().takeIf { !it.isNullOrEmpty() } ?: "GreenMob Earner").take(80)
            val safeEmail = (user.email?.trim() ?: "").take(120)
            val safePhoto = user.photoUrl?.toString()?.take(500)
            val securityId = GreenMobEconomy.generateUniqueSecurityId(uid)
            val referralCode = GreenMobEconomy.generateReferralCode(uid)

            if (!snapshot.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("uniqueSecurityId", securityId)
                    put("referralCode", referralCode)
                    put("referredByCode", "")
                    put("referredByUid", "")
                    put("referralCount", 0L)
                    put("referralBonusExpiresAtMs", 0L)
                    put("displayName", safeName)
                    put("email", safeEmail)
                    if (!safePhoto.isNullOrBlank()) put("photoUrl", safePhoto)
                    put("coinBalance", 0.0)
                    put("totalEarnedCoins", 0.0)
                    put("streakDay", 0L)
                    put("lastCheckInDate", "")
                    put("videosWatchedToday", 0L)
                    put("lastVideoDate", "")
                    put("totalSpins", 0L)
                    put("totalVideosWatched", 0L)
                    put("totalTasksDone", 0L)
                    put("totalWithdrawalsDone", 0L)
                    put("preferredGoal", GoalType.RECHARGE.name)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(payload).await()
            } else {
                val missingSecurityId = snapshot.getString("uniqueSecurityId").isNullOrBlank()
                val missingReferralCode = snapshot.getString("referralCode").isNullOrBlank()
                val missingTasks = !snapshot.contains("totalTasksDone")
                val missingWithdrawals = !snapshot.contains("totalWithdrawalsDone")
                if (missingSecurityId || missingReferralCode || missingTasks || missingWithdrawals) {
                    val existingSpins = (snapshot.get("totalSpins") as? Number)?.toLong() ?: 0L
                    val existingVideos = (snapshot.get("totalVideosWatched") as? Number)?.toLong() ?: 0L
                    val backfillMap = buildMap<String, Any> {
                        if (missingSecurityId) put("uniqueSecurityId", securityId)
                        if (missingReferralCode) {
                            put("referralCode", referralCode)
                            if (!snapshot.contains("referredByCode")) put("referredByCode", "")
                            if (!snapshot.contains("referredByUid")) put("referredByUid", "")
                            if (!snapshot.contains("referralCount")) put("referralCount", 0L)
                            if (!snapshot.contains("referralBonusExpiresAtMs")) put("referralBonusExpiresAtMs", 0L)
                        }
                        if (missingTasks) put("totalTasksDone", existingSpins + existingVideos)
                        if (missingWithdrawals) put("totalWithdrawalsDone", 0L)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.update(backfillMap).await()
                }
                val existingName = snapshot.getString("displayName") ?: ""
                val existingEmail = snapshot.getString("email") ?: ""
                val existingPhoto = snapshot.getString("photoUrl")
                if (existingName != safeName || existingEmail != safeEmail || existingPhoto != safePhoto) {
                    val updateMap = buildMap<String, Any> {
                        put("displayName", safeName)
                        put("email", safeEmail)
                        if (!safePhoto.isNullOrBlank()) put("photoUrl", safePhoto)
                        put("updatedAt", FieldValue.serverTimestamp())
                    }
                    docRef.update(updateMap).await()
                }
            }

            // Ensure user's public referral code lookup doc exists
            val activeCode = snapshot.getString("referralCode")?.takeIf { it.isNotBlank() } ?: referralCode
            val codeRef = db.collection("referralCodes").document(activeCode)
            if (!codeRef.get().await().exists()) {
                codeRef.set(
                    mapOf(
                        "ownerUid" to uid,
                        "code" to activeCode,
                        "ownerName" to safeName,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Checks any unapplied friend referrals under users/{uid}/referrals and atomically
     * credits +1 day (24h) of 1.5x earning boost per newly referred friend.
     */
    suspend fun syncPendingReferralBonuses(): Result<ReferralSyncOutcome> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/referrals"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            val pendingQuery = userDoc.collection("referrals")
                .whereEqualTo("bonusApplied", false)
                .limit(25)
                .get()
                .await()

            if (pendingQuery.isEmpty) {
                return Result.success(ReferralSyncOutcome(newlyAppliedFriends = 0, newExpiryMs = 0L))
            }

            val pendingRefs = pendingQuery.documents.map { it.reference }
            path = userDoc.path
            val nowMs = System.currentTimeMillis()

            val outcome = db.runTransaction { tx ->
                val userSnap = tx.get(userDoc)
                val unappliedDocs = pendingRefs.map { tx.get(it) }.filter { doc ->
                    doc.exists() && doc.getBoolean("bonusApplied") == false
                }
                if (unappliedDocs.isEmpty()) {
                    return@runTransaction ReferralSyncOutcome(0, 0L)
                }
                val currentCount = (userSnap.get("referralCount") as? Number)?.toLong() ?: 0L
                val currentExpiry = (userSnap.get("referralBonusExpiresAtMs") as? Number)?.toLong() ?: 0L
                val addedFriends = unappliedDocs.size
                val newExpiryMs = GreenMobEconomy.computeExtendedReferralExpiryMs(
                    currentExpiresAtMs = currentExpiry,
                    nowMillis = nowMs,
                    newFriendCount = addedFriends
                )

                tx.update(
                    userDoc,
                    mapOf(
                        "referralCount" to (currentCount + addedFriends.toLong()),
                        "referralBonusExpiresAtMs" to newExpiryMs,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                unappliedDocs.forEach { doc ->
                    tx.update(
                        doc.reference,
                        mapOf(
                            "bonusApplied" to true,
                            "appliedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                ReferralSyncOutcome(newlyAppliedFriends = addedFriends, newExpiryMs = newExpiryMs)
            }.await()

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Redeems a friend's referral code once per account, granting the referrer
     * +1 day (24 hours) of 1.5x coin earning boost.
     */
    suspend fun applyFriendReferralCode(rawCode: String): Result<String> {
        var path = "referralCodes"
        return try {
            val uid = requireUserId()
            val cleanCode = rawCode.trim().uppercase()
            require(cleanCode.length in 6..16 && cleanCode.startsWith("GM")) {
                "Enter a valid referral code starting with GM (e.g., GM4A9K2X)."
            }

            val codeDoc = db.collection("referralCodes").document(cleanCode).get().await()
            if (!codeDoc.exists()) {
                throw IllegalArgumentException("Referral code '$cleanCode' was not found.")
            }
            val referrerUid = codeDoc.getString("ownerUid")
                ?.takeIf { it.isNotBlank() }
                ?: throw IllegalStateException("Referral code owner unavailable.")
            val referrerName = codeDoc.getString("ownerName") ?: "Friend"

            if (referrerUid == uid) {
                throw IllegalArgumentException("You cannot apply your own referral code.")
            }

            val userDoc = db.collection("users").document(uid)
            val claimDoc = db.collection("referralClaims").document(uid)
            val referrerInviteDoc = db.collection("users").document(referrerUid)
                .collection("referrals").document(uid)
            path = claimDoc.path

            db.runTransaction { tx ->
                val userSnap = tx.get(userDoc)
                val existingClaimSnap = tx.get(claimDoc)
                val alreadyReferred = userSnap.getString("referredByCode")?.isNotBlank() == true
                if (existingClaimSnap.exists() || alreadyReferred) {
                    throw IllegalStateException("You have already redeemed a friend's referral code.")
                }

                val claimerName = (userSnap.getString("displayName")?.trim().takeIf { !it.isNullOrEmpty() }
                    ?: "GreenMob Friend").take(80)

                tx.set(
                    claimDoc,
                    mapOf(
                        "claimerUid" to uid,
                        "referrerUid" to referrerUid,
                        "codeUsed" to cleanCode,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.set(
                    referrerInviteDoc,
                    mapOf(
                        "claimerUid" to uid,
                        "claimerName" to claimerName,
                        "referrerUid" to referrerUid,
                        "codeUsed" to cleanCode,
                        "multiplier" to GreenMobEconomy.REFERRAL_MULTIPLIER,
                        "bonusHours" to GreenMobEconomy.REFERRAL_BONUS_HOURS_PER_FRIEND,
                        "bonusApplied" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                tx.update(
                    userDoc,
                    mapOf(
                        "referredByCode" to cleanCode,
                        "referredByUid" to referrerUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()

            Result.success(referrerName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun claimDailyLogin(): Result<DailyClaimOutcome> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            path = userDoc.path
            val todayKey = GreenMobEconomy.todayDateKey()
            val yesterdayKey = GreenMobEconomy.yesterdayDateKey()
            val nowMs = System.currentTimeMillis()

            val outcome = db.runTransaction { tx ->
                val snap = tx.get(userDoc)
                val currentBalance = (snap.get("coinBalance") as? Number)?.toDouble() ?: 0.0
                val totalEarned = (snap.get("totalEarnedCoins") as? Number)?.toDouble() ?: 0.0
                val currentStreak = (snap.get("streakDay") as? Number)?.toInt() ?: 0
                val totalTasksDone = (snap.get("totalTasksDone") as? Number)?.toLong() ?: 0L
                val bonusExpiryMs = (snap.get("referralBonusExpiresAtMs") as? Number)?.toLong() ?: 0L
                val lastDate = snap.getString("lastCheckInDate") ?: ""

                if (lastDate == todayKey) {
                    throw IllegalStateException("Today's daily streak reward has already been claimed.")
                }

                val nextDay = GreenMobEconomy.computeNextStreakDay(
                    currentStreakDay = currentStreak,
                    lastCheckInDate = lastDate,
                    todayKey = todayKey,
                    yesterdayKey = yesterdayKey
                )
                val baseReward = GreenMobEconomy.dailyRewardForDay(nextDay)
                val boostActive = bonusExpiryMs > nowMs
                val rewardCoins = GreenMobEconomy.applyReferralMultiplier(baseReward, boostActive)
                val newBalance = GreenMobEconomy.round2(currentBalance + rewardCoins)
                val newTotalEarned = GreenMobEconomy.round2(totalEarned + rewardCoins)

                tx.update(
                    userDoc,
                    mapOf(
                        "coinBalance" to newBalance,
                        "totalEarnedCoins" to newTotalEarned,
                        "streakDay" to nextDay.toLong(),
                        "lastCheckInDate" to todayKey,
                        "totalTasksDone" to (totalTasksDone + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val earningRef = userDoc.collection("earnings").document()
                val label = if (boostActive) "Day $nextDay Streak (1.5x Friend Boost)" else "Day $nextDay Daily Streak"
                tx.set(
                    earningRef,
                    mapOf(
                        "userId" to uid,
                        "source" to EarningSource.DAILY_LOGIN.name,
                        "amount" to rewardCoins,
                        "dateKey" to todayKey,
                        "label" to label,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                DailyClaimOutcome(
                    claimedDay = nextDay,
                    coinsEarned = rewardCoins,
                    resetAfterCycle = nextDay == GreenMobEconomy.MAX_STREAK_DAYS,
                    referralBoostApplied = boostActive
                )
            }.await()

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordSpinReward(baseRewardCoins: Double): Result<Double> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(baseRewardCoins > 0.0 && baseRewardCoins <= 300.0) { "Invalid spin reward" }
            val userDoc = db.collection("users").document(uid)
            path = userDoc.path
            val todayKey = GreenMobEconomy.todayDateKey()
            val nowMs = System.currentTimeMillis()

            val creditedCoins = db.runTransaction { tx ->
                val snap = tx.get(userDoc)
                val currentBalance = (snap.get("coinBalance") as? Number)?.toDouble() ?: 0.0
                val totalEarned = (snap.get("totalEarnedCoins") as? Number)?.toDouble() ?: 0.0
                val totalSpins = (snap.get("totalSpins") as? Number)?.toLong() ?: 0L
                val totalTasksDone = (snap.get("totalTasksDone") as? Number)?.toLong() ?: 0L
                val bonusExpiryMs = (snap.get("referralBonusExpiresAtMs") as? Number)?.toLong() ?: 0L

                val boostActive = bonusExpiryMs > nowMs
                val finalCoins = GreenMobEconomy.applyReferralMultiplier(baseRewardCoins, boostActive)

                tx.update(
                    userDoc,
                    mapOf(
                        "coinBalance" to GreenMobEconomy.round2(currentBalance + finalCoins),
                        "totalEarnedCoins" to GreenMobEconomy.round2(totalEarned + finalCoins),
                        "totalSpins" to (totalSpins + 1L),
                        "totalTasksDone" to (totalTasksDone + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val earningRef = userDoc.collection("earnings").document()
                val label = if (boostActive) {
                    "Spin & Win 1.5x (+${GreenMobEconomy.formatCoins(finalCoins)})"
                } else {
                    "Spin & Win (+${GreenMobEconomy.formatCoins(finalCoins)})"
                }
                tx.set(
                    earningRef,
                    mapOf(
                        "userId" to uid,
                        "source" to EarningSource.SPIN_WIN.name,
                        "amount" to finalCoins,
                        "dateKey" to todayKey,
                        "label" to label,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                finalCoins
            }.await()
            Result.success(creditedCoins)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordVideoWatched(videoTitle: String, baseRewardCoins: Double): Result<VideoRewardOutcome> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            require(baseRewardCoins > 0.0 && baseRewardCoins <= 300.0) { "Invalid video reward" }
            val userDoc = db.collection("users").document(uid)
            path = userDoc.path
            val todayKey = GreenMobEconomy.todayDateKey()
            val nowMs = System.currentTimeMillis()

            val outcome = db.runTransaction { tx ->
                val snap = tx.get(userDoc)
                val currentBalance = (snap.get("coinBalance") as? Number)?.toDouble() ?: 0.0
                val totalEarned = (snap.get("totalEarnedCoins") as? Number)?.toDouble() ?: 0.0
                val lastVideoDate = snap.getString("lastVideoDate") ?: ""
                val watchedOnDate = (snap.get("videosWatchedToday") as? Number)?.toInt() ?: 0
                val totalVideos = (snap.get("totalVideosWatched") as? Number)?.toLong() ?: 0L
                val totalTasksDone = (snap.get("totalTasksDone") as? Number)?.toLong() ?: 0L
                val bonusExpiryMs = (snap.get("referralBonusExpiresAtMs") as? Number)?.toLong() ?: 0L

                val currentTodayCount = if (lastVideoDate == todayKey) watchedOnDate else 0
                if (currentTodayCount >= GreenMobEconomy.MAX_VIDEOS_PER_DAY) {
                    throw IllegalStateException("Daily limit of ${GreenMobEconomy.MAX_VIDEOS_PER_DAY} videos reached.")
                }

                val boostActive = bonusExpiryMs > nowMs
                val finalCoins = GreenMobEconomy.applyReferralMultiplier(baseRewardCoins, boostActive)
                val updatedCount = currentTodayCount + 1
                tx.update(
                    userDoc,
                    mapOf(
                        "coinBalance" to GreenMobEconomy.round2(currentBalance + finalCoins),
                        "totalEarnedCoins" to GreenMobEconomy.round2(totalEarned + finalCoins),
                        "videosWatchedToday" to updatedCount.toLong(),
                        "lastVideoDate" to todayKey,
                        "totalVideosWatched" to (totalVideos + 1L),
                        "totalTasksDone" to (totalTasksDone + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                val safeLabel = if (boostActive) {
                    "Video 1.5x: ${videoTitle.trim().take(50)}"
                } else {
                    "Video: ${videoTitle.trim().take(60)}"
                }
                val earningRef = userDoc.collection("earnings").document()
                tx.set(
                    earningRef,
                    mapOf(
                        "userId" to uid,
                        "source" to EarningSource.VIDEO_WATCH.name,
                        "amount" to finalCoins,
                        "dateKey" to todayKey,
                        "label" to safeLabel,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                VideoRewardOutcome(
                    watchedToday = updatedCount,
                    coinsEarned = finalCoins,
                    referralBoostApplied = boostActive
                )
            }.await()

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredGoal(goal: GoalType): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val userDoc = db.collection("users").document(uid)
            path = userDoc.path
            userDoc.update(
                mapOf(
                    "preferredGoal" to goal.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Deducts coins, increments serial counter atomically, records the user's own history item,
     * AND writes the full user-submitted form payload in serial order (SR-000001, SR-000002, ...)
     * into the top-level `withdrawal_requests` collection for manual fulfillment.
     */
    suspend fun submitWithdrawal(
        method: WithdrawalMethod,
        pack: WithdrawalPack,
        destination: String,
        secondaryInfo: String?,
        providerDetail: String
    ): Result<WithdrawalSubmitOutcome> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanDest = destination.trim()
            val cleanSecondary = secondaryInfo?.trim()?.takeIf { it.isNotEmpty() }
            val cleanProvider = providerDetail.trim().take(80)
            val cleanPackTitle = pack.title.trim().take(80)

            require(pack.coinsCost >= 322.0) { "Invalid withdrawal pack" }
            require(cleanDest.length in 3..120) {
                "Please enter valid destination details (3-120 characters)."
            }
            if (cleanSecondary != null) {
                require(cleanSecondary.length in 1..120) {
                    "Secondary detail is too long."
                }
            }
            require(cleanProvider.length in 1..80) {
                "Please select a provider or pack."
            }

            val coinsToDeduct = pack.coinsCost
            val userDoc = db.collection("users").document(uid)
            val counterDoc = db.collection("system").document("withdrawalCounter")
            path = "withdrawal_requests"

            val outcome = db.runTransaction { tx ->
                // All reads first!
                val snap = tx.get(userDoc)
                val counterSnap = tx.get(counterDoc)

                val currentBalance = (snap.get("coinBalance") as? Number)?.toDouble() ?: 0.0
                val totalWithdrawals = (snap.get("totalWithdrawalsDone") as? Number)?.toLong() ?: 0L
                val securityId = snap.getString("uniqueSecurityId")
                    ?.takeIf { it.isNotBlank() }
                    ?: GreenMobEconomy.generateUniqueSecurityId(uid)
                val userName = (snap.getString("displayName")?.trim().takeIf { !it.isNullOrEmpty() }
                    ?: "GreenMob Earner").take(80)
                val userEmail = (snap.getString("email")?.trim() ?: "").take(120)

                if (currentBalance < coinsToDeduct) {
                    throw IllegalStateException(
                        "Insufficient coins. Need ${GreenMobEconomy.formatCoins(coinsToDeduct)} GM Coins for ${pack.title}."
                    )
                }

                val nextSerial = if (counterSnap.exists()) {
                    ((counterSnap.get("lastSerial") as? Number)?.toLong() ?: 0L) + 1L
                } else {
                    1L
                }
                val serialId = GreenMobEconomy.formatSerialId(nextSerial)
                val remaining = GreenMobEconomy.round2(currentBalance - coinsToDeduct)

                // Update user wallet balance and counter
                tx.update(
                    userDoc,
                    mapOf(
                        "coinBalance" to remaining,
                        "totalWithdrawalsDone" to (totalWithdrawals + 1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )

                // Advance atomic serial counter
                if (counterSnap.exists()) {
                    tx.update(
                        counterDoc,
                        mapOf(
                            "lastSerial" to nextSerial,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        counterDoc,
                        mapOf(
                            "lastSerial" to nextSerial,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Store in user's personal Payouts history
                val userWithdrawalRef = userDoc.collection("withdrawals").document()
                val userPayload = buildMap<String, Any> {
                    put("serialNumber", nextSerial)
                    put("serialId", serialId)
                    put("userId", uid)
                    put("userSecurityId", securityId)
                    put("method", method.name)
                    put("amountRs", pack.amountRs)
                    put("coinsDeducted", coinsToDeduct)
                    put("destination", cleanDest)
                    if (cleanSecondary != null) put("secondaryInfo", cleanSecondary)
                    put("providerDetail", cleanProvider)
                    put("status", WithdrawalStatus.PENDING.name)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.set(userWithdrawalRef, userPayload)

                // Store in top-level serial-wise collection `withdrawal_requests/{SR-000001}` for manual owner processing
                val queueDocRef = db.collection("withdrawal_requests").document(serialId)
                val queuePayload = buildMap<String, Any> {
                    put("serialNumber", nextSerial)
                    put("serialId", serialId)
                    put("userId", uid)
                    put("userSecurityId", securityId)
                    put("userName", userName)
                    put("userEmail", userEmail)
                    put("method", method.name)
                    put("packTitle", cleanPackTitle)
                    put("amountRs", pack.amountRs)
                    put("coinsDeducted", coinsToDeduct)
                    put("destination", cleanDest)
                    if (cleanSecondary != null) put("secondaryInfo", cleanSecondary)
                    put("providerDetail", cleanProvider)
                    put("status", WithdrawalStatus.PENDING.name)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                tx.set(queueDocRef, queuePayload)

                WithdrawalSubmitOutcome(serialNumber = nextSerial, serialId = serialId)
            }.await()

            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
