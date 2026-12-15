package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyClaimOutcome
import com.example.data.GreenMobRepository
import com.example.model.EarningLog
import com.example.model.FriendReferralRecord
import com.example.model.GoalType
import com.example.model.GreenMobEconomy
import com.example.model.UserWallet
import com.example.model.VideoTaskItem
import com.example.model.WithdrawalMethod
import com.example.model.WithdrawalPack
import com.example.model.WithdrawalRequest
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MainTab {
    HOME,
    SPIN_WIN,
    WATCH_VIDEOS,
    WITHDRAWAL,
    PROFILE
}

data class AdPromptState(
    val title: String,
    val rewardCoins: Double,
    val subtitle: String,
    val isVideoReward: Boolean = false
)

class GreenMobViewModel(
    private val repository: GreenMobRepository,
    private val currentUserId: String,
    private val currentFirebaseUser: FirebaseUser?
) : ViewModel() {

    val walletState: StateFlow<UiState<UserWallet>> = repository.observeUserWallet(currentUserId)
        .map<UserWallet?, UiState<UserWallet>> { wallet ->
            if (wallet != null) {
                UiState.Success(wallet)
            } else {
                UiState.Loading
            }
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user wallet", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load wallet"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val earningsState: StateFlow<UiState<List<EarningLog>>> = repository.observeRecentEarnings(currentUserId)
        .map<List<EarningLog>, UiState<List<EarningLog>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing earnings", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load earnings analytics"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val withdrawalsState: StateFlow<UiState<List<WithdrawalRequest>>> = repository.observeWithdrawals(currentUserId)
        .map<List<WithdrawalRequest>, UiState<List<WithdrawalRequest>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing withdrawals", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load withdrawals"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val referralsState: StateFlow<UiState<List<FriendReferralRecord>>> = repository.observeReferrals(currentUserId)
        .map<List<FriendReferralRecord>, UiState<List<FriendReferralRecord>>> { records ->
            if (records.any { !it.bonusApplied }) {
                syncReferralBonusesSilently()
            }
            UiState.Success(records)
        }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing referrals", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load referrals"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private val _selectedTab = MutableStateFlow(MainTab.HOME)
    val selectedTab: StateFlow<MainTab> = _selectedTab.asStateFlow()

    private val _isActionBusy = MutableStateFlow(false)
    val isActionBusy: StateFlow<Boolean> = _isActionBusy.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _pendingAd = MutableStateFlow<AdPromptState?>(null)
    val pendingAd: StateFlow<AdPromptState?> = _pendingAd.asStateFlow()

    private val _lastClaimOutcome = MutableStateFlow<DailyClaimOutcome?>(null)
    val lastClaimOutcome: StateFlow<DailyClaimOutcome?> = _lastClaimOutcome.asStateFlow()

    init {
        ensureProfileInitialized()
    }

    fun ensureProfileInitialized() {
        val user = currentFirebaseUser ?: return
        viewModelScope.launch {
            val result = repository.ensureUserWallet(user)
            result.onSuccess {
                syncReferralBonusesSilently()
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Unable to sync profile"
            }
        }
    }

    private fun syncReferralBonusesSilently() {
        viewModelScope.launch {
            repository.syncPendingReferralBonuses().onSuccess { outcome ->
                if (outcome.newlyAppliedFriends > 0) {
                    val plural = if (outcome.newlyAppliedFriends == 1) "friend" else "friends"
                    _bannerMessage.value =
                        "1.5x Coin Boost unlocked for +${outcome.newlyAppliedFriends} day(s) from ${outcome.newlyAppliedFriends} $plural!"
                }
            }
        }
    }

    fun selectTab(tab: MainTab) {
        _selectedTab.value = tab
    }

    fun clearBannerMessage() {
        _bannerMessage.value = null
    }

    fun dismissAd() {
        _pendingAd.value = null
    }

    fun applyReferralCode(code: String, onSuccess: () -> Unit) {
        if (_isActionBusy.value) return
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.applyFriendReferralCode(code)
            _isActionBusy.value = false
            result.onSuccess { referrerName ->
                _bannerMessage.value =
                    "Referral code linked to $referrerName! Invite friends with your code for +1 day 1.5x boost per friend."
                onSuccess()
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Could not apply referral code"
            }
        }
    }

    fun claimDailyLogin() {
        if (_isActionBusy.value) return
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.claimDailyLogin()
            _isActionBusy.value = false
            result.onSuccess { outcome ->
                _lastClaimOutcome.value = outcome
                val boostNote = if (outcome.referralBoostApplied) " (1.5x Friend Boost!)" else ""
                val cycleNote = if (outcome.resetAfterCycle) {
                    " Day 14 mastered — cycle resets to 2 coins tomorrow!"
                } else ""
                _bannerMessage.value =
                    "Day ${outcome.claimedDay} claimed: +${GreenMobEconomy.formatCoins(outcome.coinsEarned)} GM Coins$boostNote!$cycleNote"
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Daily streak claim failed"
            }
        }
    }

    fun completeSpinAndShowAd(tier: GreenMobEconomy.SpinTier) {
        if (_isActionBusy.value) return
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.recordSpinReward(tier.coins)
            _isActionBusy.value = false
            result.onSuccess { creditedCoins ->
                val boostTag = if (creditedCoins > tier.coins) " • 1.5x Friend Boost!" else ""
                _pendingAd.value = AdPromptState(
                    title = "Spin Reward Unlocked!",
                    rewardCoins = creditedCoins,
                    subtitle = "+${GreenMobEconomy.formatCoins(creditedCoins)} GM Coins added (${tier.probabilityPercent}% tier$boostTag)",
                    isVideoReward = false
                )
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to credit spin reward"
            }
        }
    }

    fun completeVideoWatch(video: VideoTaskItem) {
        if (_isActionBusy.value) return
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.recordVideoWatched(video.title, video.rewardCoins)
            _isActionBusy.value = false
            result.onSuccess { outcome ->
                val boostTag = if (outcome.referralBoostApplied) " • 1.5x Boost" else ""
                _pendingAd.value = AdPromptState(
                    title = "Video Reward Credited!",
                    rewardCoins = outcome.coinsEarned,
                    subtitle = "${outcome.watchedToday}/${GreenMobEconomy.MAX_VIDEOS_PER_DAY} videos watched today$boostTag",
                    isVideoReward = true
                )
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to record video reward"
            }
        }
    }

    fun updatePreferredGoal(goal: GoalType) {
        viewModelScope.launch {
            repository.updatePreferredGoal(goal).onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Failed to update goal"
            }
        }
    }

    fun submitWithdrawal(
        method: WithdrawalMethod,
        pack: WithdrawalPack,
        destination: String,
        secondaryInfo: String?,
        providerDetail: String,
        onSuccess: () -> Unit
    ) {
        if (_isActionBusy.value) return
        viewModelScope.launch {
            _isActionBusy.value = true
            val result = repository.submitWithdrawal(
                method = method,
                pack = pack,
                destination = destination,
                secondaryInfo = secondaryInfo,
                providerDetail = providerDetail
            )
            _isActionBusy.value = false
            result.onSuccess { outcome ->
                _bannerMessage.value =
                    "${pack.title} saved (#${outcome.serialId})! Coins deducted: ${GreenMobEconomy.formatCoins(pack.coinsCost)}"
                onSuccess()
            }.onFailure { err ->
                _bannerMessage.value = err.localizedMessage ?: "Withdrawal failed"
            }
        }
    }

    private companion object {
        const val TAG = "GreenMobVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
