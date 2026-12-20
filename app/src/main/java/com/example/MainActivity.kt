package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.VeloraAiViewModel
import com.example.ai.configureAppCheck
import com.example.auth.AuthScreen
import com.example.auth.signOutVelora
import com.example.data.AccountStatus
import com.example.data.GameConfig
import com.example.data.GameType
import com.example.data.SettingsPreferences
import com.example.data.UiState
import com.example.data.VeloraRepository
import com.example.data.defaultGameConfigs
import com.example.ui.components.LoungeLoadingSkeleton
import com.example.ui.components.NeonActionButton
import com.example.ui.components.OfflineFallbackCard
import com.example.ui.components.OfflineStatusBanner
import com.example.ui.components.VeloraSplashScreen
import com.example.ui.games.BlackjackGameScreen
import com.example.ui.games.CrashGameScreen
import com.example.ui.games.DiceGameScreen
import com.example.ui.games.MinesGameScreen
import com.example.ui.games.RouletteGameScreen
import com.example.ui.games.SlotsGameScreen
import com.example.ui.screens.ActivityHubScreen
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.GamesHubScreen
import com.example.ui.screens.HomeLoungeScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SupportScreen
import com.example.util.ConnectivityObserver
import com.example.util.VeloraTelemetry
import com.example.ui.theme.VeloraBorder
import com.example.ui.theme.VeloraLavender
import com.example.ui.theme.VeloraObsidian
import com.example.ui.theme.VeloraPurple
import com.example.ui.theme.VeloraSurface
import com.example.ui.theme.VeloraTextMuted
import com.example.ui.theme.VeloraTextPrimary
import com.example.ui.theme.VeloraTextSecondary
import com.example.ui.theme.VeloraTheme
import com.example.ui.theme.VeloraVioletDeep
import com.example.ui.theme.VeloraVoid
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

sealed interface AppRoute {
    data object Lounge : AppRoute
    data object Games : AppRoute
    data object Ranks : AppRoute
    data object History : AppRoute
    data object Profile : AppRoute
    data class Game(val type: GameType) : AppRoute
    data object AiCoach : AppRoute
    data object Support : AppRoute
    data object Admin : AppRoute
}

private data class NavTab(
    val route: AppRoute,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String
)

private val MAIN_TABS = listOf(
    NavTab(AppRoute.Lounge, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(AppRoute.Games, "Games", Icons.Rounded.SportsEsports, Icons.Outlined.SportsEsports, "nav_games"),
    NavTab(AppRoute.History, "Activity", Icons.Rounded.History, Icons.Outlined.History, "nav_activity"),
    NavTab(AppRoute.Profile, "Profile", Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        VeloraTelemetry.markAppLaunch()
        // Configure App Check with launch intent BEFORE setContent, ViewModels, or Firebase calls
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            VeloraTheme {
                VeloraRoot()
            }
        }
    }
}

@Composable
private fun VeloraRoot() {
    var showSplash by remember { mutableStateOf(true) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    AnimatedContent(
        targetState = showSplash,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "splashTransition"
    ) { launching ->
        if (launching) {
            VeloraSplashScreen(onFinished = {
                VeloraTelemetry.markFirstInteractive()
                showSplash = false
            })
        } else {
            val user = currentUser
            if (user == null) {
                AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
            } else {
                key(user.uid) {
                    VeloraAuthenticatedShell(
                        currentUserId = user.uid,
                        onSignedOut = { currentUser = null }
                    )
                }
            }
        }
    }
}

@Composable
private fun VeloraAuthenticatedShell(
    currentUserId: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: VeloraViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) { "APPLICATION_KEY missing" }
                val dbId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                VeloraViewModel(
                    repository = VeloraRepository(db),
                    settingsPrefs = SettingsPreferences(app),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by vm.profileState.collectAsStateWithLifecycle()
    val accountActivity by vm.accountActivity.collectAsStateWithLifecycle()
    val games by vm.gameConfigs.collectAsStateWithLifecycle()
    val history by vm.history.collectAsStateWithLifecycle()
    val leaderboard by vm.leaderboard.collectAsStateWithLifecycle()
    val userTickets by vm.userTickets.collectAsStateWithLifecycle()
    val adminUsers by vm.adminUsers.collectAsStateWithLifecycle()
    val adminAllHistory by vm.adminAllHistory.collectAsStateWithLifecycle()
    val adminLogs by vm.adminLogs.collectAsStateWithLifecycle()
    val adminTickets by vm.adminTickets.collectAsStateWithLifecycle()
    val aiVm: VeloraAiViewModel = viewModel(key = "${currentUserId}_ai")
    val aiMessages by aiVm.messages.collectAsStateWithLifecycle()
    val aiResponseState by aiVm.responseState.collectAsStateWithLifecycle()

    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val isEmailVerified by vm.isEmailVerified.collectAsStateWithLifecycle()
    val platformSettings by vm.platformSettings.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val notifications by vm.notifications.collectAsStateWithLifecycle()

    val connectivityObserver = remember(context) { ConnectivityObserver(context) }
    val isOnline by connectivityObserver.observe().collectAsStateWithLifecycle(initialValue = true)

    var route by remember { mutableStateOf<AppRoute>(AppRoute.Lounge) }
    var openRanksOnActivity by remember { mutableStateOf(false) }
    var aiBackRoute by remember { mutableStateOf<AppRoute>(AppRoute.Lounge) }
    var showNotifications by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(vm) {
        vm.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(route) {
        when (val active = route) {
            is AppRoute.Game -> {
                VeloraTelemetry.recordScreenView("game_${active.type.name.lowercase()}")
                VeloraTelemetry.recordGameLaunch(active.type.name)
            }
            else -> VeloraTelemetry.recordScreenView(active::class.simpleName ?: "screen")
        }
    }

    val showChrome = route is AppRoute.Lounge || route is AppRoute.Games ||
        route is AppRoute.Ranks || route is AppRoute.History || route is AppRoute.Profile
    val myRank = remember(leaderboard, currentUserId) {
        leaderboard.indexOfFirst { it.userId == currentUserId }.takeIf { it >= 0 }?.plus(1)
    }

    VeloraTheme(deepObsidian = settings.deepObsidianTheme) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        if (settings.deepObsidianTheme) VeloraVoid else Color(0xFF0A0614)
                    )
                )
            )
    ) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (showChrome && !useRail) {
                    NavigationBar(
                        containerColor = VeloraSurface.copy(alpha = 0.96f),
                        contentColor = VeloraLavender,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        MAIN_TABS.forEach { tab ->
                            val selected = route == tab.route || (tab.route == AppRoute.History && route == AppRoute.Ranks)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == AppRoute.History) openRanksOnActivity = false
                                    route = tab.route
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = VeloraTextPrimary,
                                    selectedTextColor = VeloraLavender,
                                    indicatorColor = VeloraVioletDeep,
                                    unselectedIconColor = VeloraTextMuted,
                                    unselectedTextColor = VeloraTextMuted
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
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
                if (showChrome && useRail) {
                    NavigationRail(
                        containerColor = VeloraSurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .statusBarsPadding()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        Spacer(Modifier.height(16.dp))
                        MAIN_TABS.forEach { tab ->
                            val selected = route == tab.route || (tab.route == AppRoute.History && route == AppRoute.Ranks)
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab.route == AppRoute.History) openRanksOnActivity = false
                                    route = tab.route
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = VeloraTextPrimary,
                                    selectedTextColor = VeloraLavender,
                                    indicatorColor = VeloraVioletDeep,
                                    unselectedIconColor = VeloraTextMuted,
                                    unselectedTextColor = VeloraTextMuted
                                ),
                                modifier = Modifier.testTag(tab.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .statusBarsPadding()
                        .let { mod ->
                            if (!showChrome) mod.windowInsetsPadding(WindowInsets.navigationBars) else mod
                        },
                    contentAlignment = Alignment.TopCenter
                ) {
                    Column(modifier = Modifier.fillMaxSize().widthIn(max = 720.dp)) {
                        OfflineStatusBanner(isOnline = isOnline)
                        Box(modifier = Modifier.weight(1f)) {
                        when (val state = profileState) {
                            is UiState.Loading -> {
                                LoungeLoadingSkeleton()
                            }

                            is UiState.Error -> {
                                if (!isOnline) {
                                    OfflineFallbackCard(
                                        message = "Check your internet connection to sync your VELORA profile and token wallet.",
                                        onRetry = {
                                            Firebase.auth.currentUser?.reload()
                                        }
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text("Could not load profile", style = MaterialTheme.typography.titleLarge, color = VeloraTextPrimary)
                                        Text(state.message, color = VeloraTextSecondary)
                                        NeonActionButton(
                                            text = "Sign Out",
                                            onClick = { signOutVelora(credentialManager, scope, onSignedOut) }
                                        )
                                    }
                                }
                            }

                            is UiState.Success -> {
                                val profile = state.data
                                val suspended = profile.status == AccountStatus.SUSPENDED.name ||
                                    (platformSettings.maintenanceMode && !isAdmin)
                                val defaultConfigs = remember(games) {
                                    if (games.isEmpty()) defaultGameConfigs() else games
                                }

                                AnimatedContent(
                                    targetState = route,
                                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                                    label = "routeTransition"
                                ) { activeRoute ->
                                    when (activeRoute) {
                                        AppRoute.Lounge -> HomeLoungeScreen(
                                            profile = profile,
                                            games = defaultConfigs,
                                            history = history,
                                            rankPosition = myRank,
                                            notificationCount = notifications.size,
                                            platformSettings = platformSettings,
                                            isAdmin = isAdmin,
                                            onOpenNotifications = { showNotifications = true },
                                            onOpenAiCoach = {
                                                aiBackRoute = AppRoute.Lounge
                                                route = AppRoute.AiCoach
                                            },
                                            onOpenGame = { type -> route = AppRoute.Game(type) },
                                            onClaimDailyBonus = { vm.claimDailyBonus() },
                                            onOpenLeaderboard = {
                                                openRanksOnActivity = true
                                                route = AppRoute.History
                                            }
                                        )

                                        AppRoute.Games -> GamesHubScreen(
                                            games = defaultConfigs,
                                            history = history,
                                            platformSettings = platformSettings,
                                            isAdmin = isAdmin,
                                            onOpenGame = { type -> route = AppRoute.Game(type) },
                                            onOpenLeaderboard = {
                                                openRanksOnActivity = true
                                                route = AppRoute.History
                                            }
                                        )

                                        AppRoute.Ranks -> ActivityHubScreen(
                                            rounds = history,
                                            leaderboard = leaderboard,
                                            currentUserId = currentUserId,
                                            initialShowLeaderboard = true
                                        )

                                        AppRoute.History -> ActivityHubScreen(
                                            rounds = history,
                                            leaderboard = leaderboard,
                                            currentUserId = currentUserId,
                                            initialShowLeaderboard = openRanksOnActivity
                                        )

                                        AppRoute.Profile -> ProfileSettingsScreen(
                                            profile = profile,
                                            activity = accountActivity,
                                            settings = settings,
                                            isAdmin = isAdmin,
                                            isEmailVerified = isEmailVerified,
                                            hasPasswordProvider = vm.hasPasswordProvider,
                                            authCreatedAtMs = vm.authCreatedAtMs,
                                            onUpdateDisplayName = { vm.updateDisplayName(it) },
                                            onUpdateLocalAvatarPath = { vm.updateLocalAvatarPath(it) },
                                            onUpdateRemotePhotoUrl = { vm.updateProfilePhotoUrl(it) },
                                            onSendVerificationEmail = { vm.sendVerificationEmail() },
                                            onRefreshVerificationStatus = { vm.refreshEmailVerification() },
                                            onChangePassword = { cur, next, done -> vm.changePassword(cur, next, done) },
                                            onSendPasswordReset = { email, done -> vm.sendPasswordReset(email, done) },
                                            onClaimDailyBonus = { vm.claimDailyBonus() },
                                            onToggleSound = { vm.toggleSound(it) },
                                            onToggleHaptics = { vm.toggleHaptics(it) },
                                            onToggleAnimations = { vm.toggleAnimations(it) },
                                            onToggleDeepObsidian = { vm.toggleDeepObsidian(it) },
                                            onToggleNotifyAnnouncements = { vm.toggleNotifyAnnouncements(it) },
                                            onToggleNotifySecurity = { vm.toggleNotifySecurity(it) },
                                            onToggleNotifyRewards = { vm.toggleNotifyRewards(it) },
                                            onOpenAiCoach = {
                                                aiBackRoute = AppRoute.Profile
                                                route = AppRoute.AiCoach
                                            },
                                            onOpenSupport = { route = AppRoute.Support },
                                            onOpenAdmin = { route = AppRoute.Admin },
                                            onSignOut = {
                                                signOutVelora(credentialManager, scope, onSignedOut)
                                            }
                                        )

                                        AppRoute.AiCoach -> AiCoachScreen(
                                            profile = profile,
                                            history = history,
                                            messages = aiMessages,
                                            responseState = aiResponseState,
                                            onSendMessage = { msg, includeStats ->
                                                aiVm.sendMessage(msg, profile, history, includeStats)
                                            },
                                            onClearChat = { aiVm.clearConversation() },
                                            onDismissError = { aiVm.dismissError() },
                                            onBack = { route = aiBackRoute }
                                        )

                                        AppRoute.Support -> SupportScreen(
                                            tickets = userTickets,
                                            onBack = { route = AppRoute.Profile },
                                            onSubmitTicket = { subj, cat, msg ->
                                                vm.submitTicket(subj, cat, msg)
                                            }
                                        )

                                        AppRoute.Admin -> {
                                            if (isAdmin) {
                                                AdminDashboardScreen(
                                                    users = adminUsers,
                                                    games = defaultConfigs,
                                                    allHistory = adminAllHistory,
                                                    tickets = adminTickets,
                                                    adminLogs = adminLogs,
                                                    platformSettings = platformSettings,
                                                    onBack = { route = AppRoute.Profile },
                                                    onToggleUserStatus = { vm.adminToggleUserStatus(it) },
                                                    onGrantTokens = { u, amt -> vm.adminGrantTokens(u, amt) },
                                                    onResetTokens = { vm.adminResetTokens(it) },
                                                    onSeedDefaultGames = { vm.adminSeedGames() },
                                                    onCreateGameConfig = { vm.adminCreateGameConfig(it) },
                                                    onSaveGameConfig = { vm.adminSaveGameConfig(it) },
                                                    onSavePlatformSettings = { vm.adminSavePlatformSettings(it) },
                                                    onResolveTicket = { id, reply -> vm.adminResolveTicket(id, reply) }
                                                )
                                            } else {
                                                Column(
                                                    modifier = Modifier.fillMaxSize().padding(24.dp),
                                                    verticalArrangement = Arrangement.Center,
                                                    horizontalAlignment = Alignment.CenterHorizontally
                                                ) {
                                                    Text("Admin access required", style = MaterialTheme.typography.titleLarge, color = VeloraTextPrimary)
                                                    Spacer(Modifier.height(8.dp))
                                                    NeonActionButton(
                                                        text = "Back to Profile",
                                                        onClick = { route = AppRoute.Profile }
                                                    )
                                                }
                                            }
                                        }

                                        is AppRoute.Game -> {
                                            val cfg: GameConfig = defaultConfigs.firstOrNull {
                                                it.gameId == activeRoute.type.name
                                            } ?: defaultGameConfigs().first { it.gameId == activeRoute.type.name }

                                            when (activeRoute.type) {
                                                GameType.DICE -> DiceGameScreen(
                                                    config = cfg,
                                                    balance = profile.tokens,
                                                    defaultPlay = settings.defaultPlayAmount,
                                                    soundEnabled = settings.soundEnabled,
                                                    hapticsEnabled = settings.hapticsEnabled,
                                                    animationsEnabled = settings.animationsEnabled,
                                                    suspended = suspended,
                                                    onBack = { route = AppRoute.Lounge },
                                                    onBonusClick = { vm.claimDailyBonus() },
                                                    onRecordRound = { t, p, m, pay, o, s ->
                                                        vm.recordGameRound(t, p, m, pay, o, s)
                                                    }
                                                )

                                                GameType.CRASH -> CrashGameScreen(
                                                    config = cfg,
                                                    balance = profile.tokens,
                                                    defaultPlay = settings.defaultPlayAmount,
                                                    soundEnabled = settings.soundEnabled,
                                                    hapticsEnabled = settings.hapticsEnabled,
                                                    suspended = suspended,
                                                    onBack = { route = AppRoute.Lounge },
                                                    onBonusClick = { vm.claimDailyBonus() },
                                                    onRecordRound = { t, p, m, pay, o, s ->
                                                        vm.recordGameRound(t, p, m, pay, o, s)
                                                    }
                                                )

                                                GameType.SLOTS -> SlotsGameScreen(
                                                    config = cfg,
                                                    balance = profile.tokens,
                                                    defaultPlay = settings.defaultPlayAmount,
                                                    soundEnabled = settings.soundEnabled,
                                                    hapticsEnabled = settings.hapticsEnabled,
                                                    animationsEnabled = settings.animationsEnabled,
                                                    suspended = suspended,
                                                    onBack = { route = AppRoute.Lounge },
                                                    onBonusClick = { vm.claimDailyBonus() },
                                                    onRecordRound = { t, p, m, pay, o, s ->
                                                        vm.recordGameRound(t, p, m, pay, o, s)
                                                    }
                                                )

                                                GameType.BLACKJACK -> BlackjackGameScreen(
                                                    config = cfg,
                                                    balance = profile.tokens,
                                                    defaultPlay = settings.defaultPlayAmount,
                                                    soundEnabled = settings.soundEnabled,
                                                    hapticsEnabled = settings.hapticsEnabled,
                                                    suspended = suspended,
                                                    onBack = { route = AppRoute.Lounge },
                                                    onBonusClick = { vm.claimDailyBonus() },
                                                    onRecordRound = { t, p, m, pay, o, s ->
                                                        vm.recordGameRound(t, p, m, pay, o, s)
                                                    }
                                                )

                                                GameType.ROULETTE -> RouletteGameScreen(
                                                    config = cfg,
                                                    balance = profile.tokens,
                                                    defaultPlay = settings.defaultPlayAmount,
                                                    soundEnabled = settings.soundEnabled,
                                                    hapticsEnabled = settings.hapticsEnabled,
                                                    animationsEnabled = settings.animationsEnabled,
                                                    suspended = suspended,
                                                    onBack = { route = AppRoute.Lounge },
                                                    onBonusClick = { vm.claimDailyBonus() },
                                                    onRecordRound = { t, p, m, pay, o, s ->
                                                        vm.recordGameRound(t, p, m, pay, o, s)
                                                    }
                                                )

                                                GameType.MINES -> MinesGameScreen(
                                                    config = cfg,
                                                    balance = profile.tokens,
                                                    defaultPlay = settings.defaultPlayAmount,
                                                    soundEnabled = settings.soundEnabled,
                                                    hapticsEnabled = settings.hapticsEnabled,
                                                    animationsEnabled = settings.animationsEnabled,
                                                    suspended = suspended,
                                                    onBack = { route = AppRoute.Lounge },
                                                    onBonusClick = { vm.claimDailyBonus() },
                                                    onRecordRound = { t, p, m, pay, o, s ->
                                                        vm.recordGameRound(t, p, m, pay, o, s)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }

        if (showNotifications) {
            AlertDialog(
                onDismissRequest = { showNotifications = false },
                containerColor = VeloraSurface,
                icon = {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, tint = VeloraPurple)
                },
                title = {
                    Text("Notifications", color = VeloraTextPrimary)
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (notifications.isEmpty()) {
                            Text(
                                "You are all caught up. New daily drops, support replies, and big wins appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = VeloraTextSecondary
                            )
                        } else {
                            notifications.forEachIndexed { idx, item ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (item.isAlert) MaterialTheme.colorScheme.error else VeloraTextPrimary
                                    )
                                    Text(
                                        text = item.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VeloraTextSecondary
                                    )
                                }
                                if (idx < notifications.lastIndex) {
                                    HorizontalDivider(color = VeloraBorder.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showNotifications = false }) {
                        Text("Close", color = VeloraLavender)
                    }
                }
            )
        }
    }
    }
}
