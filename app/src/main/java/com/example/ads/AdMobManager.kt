package com.example.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.BuildConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

object AdMobManager {
    private const val TAG = "AdMobManager"

    private val sdkScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initStarted = AtomicBoolean(false)

    private val _isInitializedFlow = MutableStateFlow(false)
    val isInitializedFlow: StateFlow<Boolean> = _isInitializedFlow.asStateFlow()

    @Volatile
    private var interstitialAd: InterstitialAd? = null

    @Volatile
    private var rewardedAd: RewardedAd? = null

    @Volatile
    private var isLoadingInterstitial = false

    @Volatile
    private var isLoadingRewarded = false

    /**
     * Initializes Google Mobile Ads SDK off the main thread per AdMob best practices,
     * preventing WebView / GMS initialization from blocking UI startup.
     */
    fun initialize(context: Context) {
        if (!initStarted.compareAndSet(false, true)) return
        val appContext = context.applicationContext
        sdkScope.launch {
            try {
                MobileAds.initialize(appContext) { status ->
                    _isInitializedFlow.value = true
                    Log.d(TAG, "AdMob initialized: ${status.adapterStatusMap.keys}")
                    sdkScope.launch {
                        withContext(Dispatchers.Main) {
                            preloadInterstitial(appContext)
                            preloadRewarded(appContext)
                        }
                    }
                }
            } catch (e: Exception) {
                initStarted.set(false)
                Log.w(TAG, "AdMob initialization warning: ${e.message}")
            }
        }
    }

    fun preloadInterstitial(context: Context) {
        if (!_isInitializedFlow.value || isLoadingInterstitial || interstitialAd != null) return
        val unitId = BuildConfig.ADMOB_INTERSTITIAL_AD_UNIT_ID
        if (unitId.isBlank()) return

        isLoadingInterstitial = true
        try {
            val adRequest = AdRequest.Builder().build()
            InterstitialAd.load(
                context.applicationContext,
                unitId,
                adRequest,
                object : InterstitialAdLoadCallback() {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        interstitialAd = ad
                        isLoadingInterstitial = false
                        Log.d(TAG, "AdMob Interstitial loaded")
                    }

                    override fun onAdFailedToLoad(loadError: LoadAdError) {
                        interstitialAd = null
                        isLoadingInterstitial = false
                        Log.w(TAG, "AdMob Interstitial failed to load: ${loadError.message}")
                    }
                }
            )
        } catch (e: Exception) {
            isLoadingInterstitial = false
            Log.w(TAG, "AdMob Interstitial load error: ${e.message}")
        }
    }

    fun preloadRewarded(context: Context) {
        if (!_isInitializedFlow.value || isLoadingRewarded || rewardedAd != null) return
        val unitId = BuildConfig.ADMOB_REWARDED_AD_UNIT_ID
        if (unitId.isBlank()) return

        isLoadingRewarded = true
        try {
            val adRequest = AdRequest.Builder().build()
            RewardedAd.load(
                context.applicationContext,
                unitId,
                adRequest,
                object : RewardedAdLoadCallback() {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedAd = ad
                        isLoadingRewarded = false
                        Log.d(TAG, "AdMob RewardedAd loaded")
                    }

                    override fun onAdFailedToLoad(loadError: LoadAdError) {
                        rewardedAd = null
                        isLoadingRewarded = false
                        Log.w(TAG, "AdMob RewardedAd failed to load: ${loadError.message}")
                    }
                }
            )
        } catch (e: Exception) {
            isLoadingRewarded = false
            Log.w(TAG, "AdMob RewardedAd load error: ${e.message}")
        }
    }

    /**
     * Attempts to show a live AdMob Interstitial Ad (or Rewarded Ad for video tasks).
     * If AdMob fill is not yet ready, calls [onFallbackOverlay] so the reward -> ad
     * sequence is always preserved without blocking the user.
     */
    fun showInterstitialAd(
        activity: Activity?,
        onAdClosed: () -> Unit,
        onFallbackOverlay: () -> Unit
    ) {
        val ad = interstitialAd
        if (activity != null && ad != null) {
            interstitialAd = null
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadInterstitial(activity)
                    onAdClosed()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "AdMob Interstitial failed to show: ${adError.message}")
                    preloadInterstitial(activity)
                    onFallbackOverlay()
                }
            }
            ad.show(activity)
        } else {
            activity?.let { preloadInterstitial(it) }
            onFallbackOverlay()
        }
    }

    fun showRewardedAd(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onFallbackOverlay: () -> Unit
    ) {
        val ad = rewardedAd
        if (activity != null && ad != null) {
            rewardedAd = null
            var earned = false
            ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                override fun onAdDismissedFullScreenContent() {
                    preloadRewarded(activity)
                    if (earned) onRewardEarned() else onFallbackOverlay()
                }

                override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                    Log.w(TAG, "AdMob Rewarded failed to show: ${adError.message}")
                    preloadRewarded(activity)
                    onFallbackOverlay()
                }
            }
            ad.show(activity) {
                earned = true
            }
        } else {
            activity?.let { preloadRewarded(it) }
            onFallbackOverlay()
        }
    }
}

@Composable
fun AdMobBannerBar(modifier: Modifier = Modifier) {
    if (LocalInspectionMode.current) return
    val bannerUnitId = BuildConfig.ADMOB_BANNER_AD_UNIT_ID
    if (bannerUnitId.isBlank()) return

    val isSdkReady by AdMobManager.isInitializedFlow.collectAsStateWithLifecycle()
    if (!isSdkReady) return

    AndroidView(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp),
        factory = { context ->
            AdView(context).apply {
                setAdSize(AdSize.BANNER)
                adUnitId = bannerUnitId
                adListener = object : AdListener() {
                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        Log.w("AdMobBanner", "Banner failed to load: ${adError.message}")
                    }
                }
                try {
                    loadAd(AdRequest.Builder().build())
                } catch (e: Exception) {
                    Log.w("AdMobBanner", "Banner load warning: ${e.message}")
                }
            }
        },
        onRelease = { adView ->
            try {
                adView.destroy()
            } catch (_: Exception) {
            }
        }
    )
}
