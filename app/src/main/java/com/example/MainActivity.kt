package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ads.AdMobBannerBar
import com.example.ads.AdMobManager
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.findActivity
import com.example.auth.signOutUser
import com.example.data.GreenMobRepository
import com.example.network.ConnectivityObserver
import com.example.ui.components.AdInterstitialOverlay
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NoInternetGateScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SpinWinScreen
import com.example.ui.screens.SplashLoadingScreen
import com.example.ui.screens.WatchVideosScreen
import com.example.ui.screens.WithdrawalScreen
import com.example.ui.theme.CarbonCard
import com.example.ui.theme.DeepForestContainer
import com.example.ui.theme.GreenMobTheme
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VoidBlack
import com.example.viewmodel.AdPromptState
import com.example.viewmodel.GreenMobViewModel
import com.example.viewmodel.MainTab
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            GreenMobTheme {
                GreenMobRootApp()
            }
        }
    }
}

@Composable
private fun GreenMobRootApp() {
    val context = LocalContext.current
    val isFirebaseConfigured = remember(context) {
        FirebaseApp.getApps(context).isNotEmpty() || FirebaseApp.initializeApp(context) != null
    }
    if (!isFirebaseConfigured) {
        FirebaseMissingConfigScreen()
        return
    }

    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val connectivityObserver = remember(context) { ConnectivityObserver(context) }
    DisposableEffect(connectivityObserver) {
        onDispose { connectivityObserver.unregister() }
    }
    val isConnected by connectivityObserver.isConnected.collectAsStateWithLifecycle()

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var showSplash by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {},
            onUnauthenticated = {},
            scope = scope
        )
        delay(2400L)
        showSplash = false
    }

    when {
        showSplash -> {
            SplashLoadingScreen()
        }
        !isConnected -> {
            NoInternetGateScreen(
                onRetryConnection = { connectivityObserver.refreshNow() },
                onExitApp = { context.findActivity()?.finishAffinity() }
            )
        }
        currentUser == null -> {
            AuthScreen(
                onAuthSuccess = { /* AuthStateFlow updates automatically */ }
            )
        }
        else -> {
            val user = currentUser!!
            key(user.uid) {
                GreenMobMainShell(
                    currentUserId = user.uid,
                    currentUser = user,
                    onSignOut = {
                        signOutUser(
                            credentialManager = credentialManager,
                            scope = scope
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun FirebaseMissingConfigScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack)
            .systemBarsPadding()
            .padding(24.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.material3.Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = CarbonCard)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Firebase Config Missing",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NeonEmerald
                )
                Text(
                    text = "This APK was built without app/google-services.json. Add app/google-services.json to your GitHub repository (or export the APK from AI Studio) so Google Sign-In and Firestore can connect.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

private data class NavDestinationItem(
    val tab: MainTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
private fun GreenMobMainShell(
    currentUserId: String,
    currentUser: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val viewModel: GreenMobViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                GreenMobViewModel(
                    repository = GreenMobRepository(db),
                    currentUserId = currentUserId,
                    currentFirebaseUser = currentUser
                )
            }
        }
    )

    val walletState by viewModel.walletState.collectAsStateWithLifecycle()
    val earningsState by viewModel.earningsState.collectAsStateWithLifecycle()
    val withdrawalsState by viewModel.withdrawalsState.collectAsStateWithLifecycle()
    val referralsState by viewModel.referralsState.collectAsStateWithLifecycle()
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val isActionBusy by viewModel.isActionBusy.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val pendingAd by viewModel.pendingAd.collectAsStateWithLifecycle()

    var fallbackAdOverlay by remember { mutableStateOf<AdPromptState?>(null) }

    LaunchedEffect(Unit) {
        AdMobManager.initialize(context)
    }

    LaunchedEffect(pendingAd) {
        val adState = pendingAd ?: return@LaunchedEffect
        val activity = context.findActivity()
        if (adState.isVideoReward) {
            AdMobManager.showRewardedAd(
                activity = activity,
                onRewardEarned = { viewModel.dismissAd() },
                onFallbackOverlay = { fallbackAdOverlay = adState }
            )
        } else {
            AdMobManager.showInterstitialAd(
                activity = activity,
                onAdClosed = { viewModel.dismissAd() },
                onFallbackOverlay = { fallbackAdOverlay = adState }
            )
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearBannerMessage()
    }

    val navItems = remember {
        listOf(
            NavDestinationItem(MainTab.HOME, R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
            NavDestinationItem(MainTab.SPIN_WIN, R.string.nav_spin, Icons.Filled.Casino, Icons.Outlined.Casino, "nav_spin"),
            NavDestinationItem(MainTab.WATCH_VIDEOS, R.string.nav_videos, Icons.Filled.PlayCircle, Icons.Outlined.PlayCircle, "nav_videos"),
            NavDestinationItem(MainTab.WITHDRAWAL, R.string.nav_withdraw, Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_withdraw"),
            NavDestinationItem(MainTab.PROFILE, R.string.nav_profile, Icons.Filled.Person, Icons.Outlined.Person, "nav_profile")
        )
    }

    val useNavRail = LocalConfiguration.current.screenWidthDp >= 840

    Scaffold(
        modifier = Modifier
            .fillMaxSize()
            .background(VoidBlack),
        containerColor = VoidBlack,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = CarbonCard,
                    contentColor = TextPrimary,
                    actionColor = NeonEmerald
                )
            }
        },
        bottomBar = {
            Column(modifier = Modifier.fillMaxWidth()) {
                AdMobBannerBar()
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = ObsidianSurface,
                        contentColor = TextPrimary,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = selectedTab == item.tab
                            val label = stringResource(id = item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.tab) },
                                modifier = Modifier.testTag(item.testTag),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = NeonEmerald,
                                    selectedTextColor = NeonEmerald,
                                    indicatorColor = DeepForestContainer,
                                    unselectedIconColor = TextSecondary,
                                    unselectedTextColor = TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (useNavRail) {
                NavigationRail(
                    containerColor = ObsidianSurface,
                    contentColor = TextPrimary
                ) {
                    navItems.forEach { item ->
                        val selected = selectedTab == item.tab
                        val label = stringResource(id = item.labelRes)
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            modifier = Modifier.testTag(item.testTag),
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = label
                                )
                            },
                            label = { Text(label) },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = NeonEmerald,
                                selectedTextColor = NeonEmerald,
                                indicatorColor = DeepForestContainer,
                                unselectedIconColor = TextSecondary,
                                unselectedTextColor = TextSecondary
                            )
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f)) {
                when (selectedTab) {
                    MainTab.HOME -> HomeScreen(
                        walletState = walletState,
                        earningsState = earningsState,
                        isActionBusy = isActionBusy,
                        onClaimDailyLogin = { viewModel.claimDailyLogin() },
                        onSelectGoal = { goal -> viewModel.updatePreferredGoal(goal) },
                        onNavigateToVideos = { viewModel.selectTab(MainTab.WATCH_VIDEOS) },
                        onNavigateToSpin = { viewModel.selectTab(MainTab.SPIN_WIN) },
                        onNavigateToReferrals = { viewModel.selectTab(MainTab.PROFILE) }
                    )
                    MainTab.SPIN_WIN -> SpinWinScreen(
                        walletState = walletState,
                        isActionBusy = isActionBusy,
                        onSpinRewardWon = { tier -> viewModel.completeSpinAndShowAd(tier) },
                        onBackToHome = { viewModel.selectTab(MainTab.HOME) }
                    )
                    MainTab.WATCH_VIDEOS -> WatchVideosScreen(
                        walletState = walletState,
                        isActionBusy = isActionBusy,
                        onVideoCompleted = { video -> viewModel.completeVideoWatch(video) },
                        onBackToHome = { viewModel.selectTab(MainTab.HOME) }
                    )
                    MainTab.WITHDRAWAL -> WithdrawalScreen(
                        walletState = walletState,
                        earningsState = earningsState,
                        withdrawalsState = withdrawalsState,
                        isActionBusy = isActionBusy,
                        onSubmitWithdrawal = { method, pack, dest, secInfo, provider, onDone ->
                            viewModel.submitWithdrawal(method, pack, dest, secInfo, provider, onDone)
                        },
                        onBackToHome = { viewModel.selectTab(MainTab.HOME) }
                    )
                    MainTab.PROFILE -> ProfileScreen(
                        walletState = walletState,
                        referralsState = referralsState,
                        isActionBusy = isActionBusy,
                        onApplyReferralCode = { code, onDone ->
                            viewModel.applyReferralCode(code, onDone)
                        },
                        onSignOut = onSignOut,
                        onBackToHome = { viewModel.selectTab(MainTab.HOME) }
                    )
                }
            }
        }
    }

    fallbackAdOverlay?.let { ad ->
        AdInterstitialOverlay(
            adState = ad,
            onDismiss = {
                fallbackAdOverlay = null
                viewModel.dismissAd()
            }
        )
    }
}
