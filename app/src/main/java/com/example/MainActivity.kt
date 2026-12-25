package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.AudioFeedbackManager
import com.example.data.LocalProfileStore
import com.example.data.VanguardRepository
import com.example.data.attemptAutoSignIn
import com.example.data.model.PracticeDifficulty
import com.example.data.performSignOut
import com.example.ui.screens.ArGameplayScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CharacterCustomScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MatchResultsScreen
import com.example.ui.screens.MultiplayerLobbyScreen
import com.example.ui.screens.ProfileAndStatsScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ShopAndInventoryScreen
import com.example.ui.screens.WeaponLoadoutScreen
import com.example.ui.screens.WeaponSkinsScreen
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ElectricBlueContainer
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SlateCard
import com.example.ui.theme.TacticalWhite
import com.example.ui.theme.VanguardARTheme
import com.example.ui.viewmodel.MultiplayerViewModel
import com.example.ui.viewmodel.PracticeViewModel
import com.example.ui.viewmodel.VanguardViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppDestination {
    HOME,
    LOADOUT,
    SKINS,
    OPERATOR,
    SHOP,
    INVENTORY,
    PROFILE,
    SETTINGS,
    LOBBY,
    PRACTICE_AR,
    MULTIPLAYER_AR,
    RESULTS
}

private data class NavTab(
    val dest: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val primaryTabs = listOf(
    NavTab(AppDestination.HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(AppDestination.LOADOUT, "Loadout", Icons.Rounded.Tune, Icons.Outlined.Tune, "nav_loadout"),
    NavTab(AppDestination.SKINS, "Skins", Icons.Rounded.Palette, Icons.Outlined.Palette, "nav_skins"),
    NavTab(AppDestination.OPERATOR, "Operator", Icons.Rounded.Checkroom, Icons.Outlined.Checkroom, "nav_operator"),
    NavTab(AppDestination.SHOP, "Shop", Icons.Rounded.Storefront, Icons.Outlined.Storefront, "nav_shop")
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            VanguardARTheme {
                VanguardRootApp()
            }
        }
    }
}

@Composable
private fun VanguardRootApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf(auth.currentUser) }
    var offlineMode by remember { mutableStateOf(false) }

    val credentialManager = remember(context) { CredentialManager.create(context) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
            if (currentUser != null) offlineMode = false
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    if (currentUser == null && !offlineMode) {
        AuthScreen(
            onAuthSuccess = { currentUser = auth.currentUser },
            onContinueOfflinePractice = { offlineMode = true }
        )
    } else {
        val sessionKey = currentUser?.uid ?: "offline_session"
        key(sessionKey) {
            AuthenticatedOrOfflineShell(
                signedInUserId = currentUser?.uid,
                onRequestSignIn = { offlineMode = false },
                onSignOut = {
                    performSignOut(credentialManager, scope) {
                        currentUser = null
                        offlineMode = false
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedOrOfflineShell(
    signedInUserId: String?,
    onRequestSignIn: () -> Unit,
    onSignOut: () -> Unit
) {
    val sessionKey = signedInUserId ?: "offline_session"

    val appVm: VanguardViewModel = viewModel(
        key = "app_$sessionKey",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val localStore = LocalProfileStore(app)
                val audio = AudioFeedbackManager(app)
                val repo = if (signedInUserId != null) {
                    val dbId = app.getString(R.string.firestore_database_id)
                    VanguardRepository(FirebaseFirestore.getInstance(dbId))
                } else null
                VanguardViewModel(localStore, repo, audio, signedInUserId)
            }
        }
    )

    val practiceVm: PracticeViewModel = viewModel(
        key = "practice_$sessionKey",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                PracticeViewModel(AudioFeedbackManager(app))
            }
        }
    )

    val mpVm: MultiplayerViewModel = viewModel(
        key = "mp_$sessionKey",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val repo = if (signedInUserId != null) {
                    val dbId = app.getString(R.string.firestore_database_id)
                    VanguardRepository(FirebaseFirestore.getInstance(dbId))
                } else null
                MultiplayerViewModel(repo, AudioFeedbackManager(app), signedInUserId)
            }
        }
    )

    val profile by appVm.profile.collectAsStateWithLifecycle()
    val settings by appVm.settings.collectAsStateWithLifecycle()
    val history by appVm.matchHistory.collectAsStateWithLifecycle()
    val toastMsg by appVm.toastMessage.collectAsStateWithLifecycle()
    val lastSummary by appVm.lastMatchSummary.collectAsStateWithLifecycle()
    val practiceState by practiceVm.state.collectAsStateWithLifecycle()
    val mpState by mpVm.state.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf(AppDestination.HOME) }
    var lobbyJoinTab by remember { mutableStateOf(false) }
    var lastWasPractice by remember { mutableStateOf(true) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(toastMsg) {
        val msg = toastMsg
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            appVm.clearToast()
        }
    }

    // Auto-enter AR gameplay when host launches multiplayer match
    LaunchedEffect(mpState.room?.status, destination) {
        if (mpState.room?.status == "ACTIVE" && destination == AppDestination.LOBBY) {
            lastWasPractice = false
            destination = AppDestination.MULTIPLAYER_AR
        }
    }

    // Full-screen AR Gameplay bypasses Scaffold navigation chrome
    if (destination == AppDestination.PRACTICE_AR || destination == AppDestination.MULTIPLAYER_AR) {
        val isPractice = destination == AppDestination.PRACTICE_AR
        ArGameplayScreen(
            isPractice = isPractice,
            profile = profile,
            aimSensitivity = settings.aimSensitivity,
            useSimulatedArena = if (isPractice) true else (mpState.room?.simulatedArena ?: settings.simulatedArenaPreferred),
            practiceState = practiceState,
            mpState = mpState,
            onFire = { yaw, pitch ->
                if (isPractice) practiceVm.fire(yaw, pitch) else mpVm.fire(yaw, pitch)
            },
            onReload = {
                if (isPractice) practiceVm.reload() else mpVm.reload()
            },
            onSwitchWeapon = {
                if (isPractice) practiceVm.switchWeapon() else mpVm.switchWeapon()
            },
            onPracticeDifficulty = { practiceVm.setDifficulty(it) },
            onTogglePracticeTimer = { practiceVm.toggleTimerEnabled() },
            onLocationUpdate = { rx, rz, acc -> mpVm.syncLocation(rx, rz, acc) },
            onExitMatch = {
                val summary = if (isPractice) practiceVm.finishSession() else mpVm.finishMatch()
                appVm.recordMatchResult(summary)
                destination = AppDestination.RESULTS
            }
        )
        return
    }

    // Back handling for secondary screens
    val isTopTab = primaryTabs.any { it.dest == destination }
    if (!isTopTab) {
        BackHandler {
            destination = if (destination == AppDestination.RESULTS) AppDestination.HOME else AppDestination.HOME
        }
    }

    val showBottomChrome = isTopTab || destination == AppDestination.INVENTORY

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = SlateCard,
                        contentColor = TacticalWhite,
                        actionColor = ElectricBlue
                    )
                }
            },
            bottomBar = {
                if (showBottomChrome && !useRail) {
                    NavigationBar(
                        containerColor = CharcoalSurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = destination == tab.dest ||
                                (tab.dest == AppDestination.SHOP && destination == AppDestination.INVENTORY)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { destination = tab.dest },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = ElectricBlueContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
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
                if (showBottomChrome && useRail) {
                    NavigationRail(
                        containerColor = CharcoalSurface,
                        modifier = Modifier.fillMaxHeight().windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = destination == tab.dest ||
                                (tab.dest == AppDestination.SHOP && destination == AppDestination.INVENTORY)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { destination = tab.dest },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricBlue,
                                    selectedTextColor = ElectricBlue,
                                    indicatorColor = ElectricBlueContainer
                                )
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = destination,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "screenTransition"
                    ) { screen ->
                        when (screen) {
                            AppDestination.HOME -> MainMenuScreen(
                                profile = profile,
                                dailyAvailable = appVm.isDailyRewardAvailable(),
                                isSignedIn = signedInUserId != null,
                                onPlayMultiplayer = {
                                    lobbyJoinTab = false
                                    destination = AppDestination.LOBBY
                                },
                                onCreateRoom = {
                                    lobbyJoinTab = false
                                    destination = AppDestination.LOBBY
                                },
                                onJoinRoom = {
                                    lobbyJoinTab = true
                                    destination = AppDestination.LOBBY
                                },
                                onPracticeMode = {
                                    lastWasPractice = true
                                    practiceVm.startSession(
                                        profile = profile,
                                        difficulty = PracticeDifficulty.MEDIUM,
                                        timerEnabled = settings.practiceTimerEnabled
                                    )
                                    destination = AppDestination.PRACTICE_AR
                                },
                                onOpenLoadout = { destination = AppDestination.LOADOUT },
                                onOpenSkins = { destination = AppDestination.SKINS },
                                onOpenShop = { destination = AppDestination.SHOP },
                                onOpenInventory = { destination = AppDestination.INVENTORY },
                                onOpenProfile = { destination = AppDestination.PROFILE },
                                onOpenSettings = { destination = AppDestination.SETTINGS },
                                onClaimDaily = { appVm.claimDailyReward() }
                            )

                            AppDestination.LOADOUT -> WeaponLoadoutScreen(
                                profile = profile,
                                onEquipWeapon = { appVm.equipWeapon(it) },
                                onBuyWeapon = { appVm.buyWeapon(it) }
                            )

                            AppDestination.SKINS -> WeaponSkinsScreen(
                                profile = profile,
                                onEquipSkin = { skin, isPrimary -> appVm.equipSkin(skin, isPrimary) },
                                onBuySkin = { appVm.buySkin(it) },
                                onToggleFavorite = { appVm.toggleFavoriteSkin(it) }
                            )

                            AppDestination.OPERATOR -> CharacterCustomScreen(
                                profile = profile,
                                onEquipCosmetic = { appVm.equipCosmetic(it) },
                                onBuyCosmetic = { appVm.buyCosmetic(it) }
                            )

                            AppDestination.SHOP -> ShopAndInventoryScreen(
                                profile = profile,
                                dailyAvailable = appVm.isDailyRewardAvailable(),
                                initialShowInventory = false,
                                onClaimDaily = { appVm.claimDailyReward() },
                                onBuyBundle = { appVm.buyBundle(it) },
                                onClaimAchievement = { appVm.claimAchievement(it) }
                            )

                            AppDestination.INVENTORY -> ShopAndInventoryScreen(
                                profile = profile,
                                dailyAvailable = appVm.isDailyRewardAvailable(),
                                initialShowInventory = true,
                                onClaimDaily = { appVm.claimDailyReward() },
                                onBuyBundle = { appVm.buyBundle(it) },
                                onClaimAchievement = { appVm.claimAchievement(it) }
                            )

                            AppDestination.PROFILE -> ProfileAndStatsScreen(
                                profile = profile,
                                history = history,
                                isSignedIn = signedInUserId != null,
                                onBack = { destination = AppDestination.HOME },
                                onSaveCallsign = { appVm.updateCallsign(it) },
                                onSignOut = onSignOut
                            )

                            AppDestination.SETTINGS -> SettingsScreen(
                                settings = settings,
                                onBack = { destination = AppDestination.HOME },
                                onUpdateSettings = { appVm.updateSettings(it) }
                            )

                            AppDestination.LOBBY -> MultiplayerLobbyScreen(
                                profile = profile,
                                mpState = mpState,
                                currentUserId = signedInUserId,
                                defaultSimulatedArena = settings.simulatedArenaPreferred,
                                initialJoinTab = lobbyJoinTab,
                                onBack = { destination = AppDestination.HOME },
                                onCreateRoom = { mode, sim, dur ->
                                    mpVm.createRoom(profile, mode, sim, dur) { code ->
                                        appVm.postToast("Room $code created! Share code with friends.")
                                    }
                                },
                                onJoinRoom = { code ->
                                    mpVm.joinRoom(code, profile) { joined ->
                                        appVm.postToast("Joined room $joined!")
                                    }
                                },
                                onSetMode = { mpVm.setMode(it) },
                                onToggleReady = { mpVm.toggleReady() },
                                onSwitchTeam = { mpVm.switchTeam(it) },
                                onStartMatch = {
                                    lastWasPractice = false
                                    mpVm.startMatch(profile)
                                    destination = AppDestination.MULTIPLAYER_AR
                                },
                                onLeaveRoom = { mpVm.leaveRoom() },
                                onCopyCodeToast = { appVm.postToast("Room code copied to clipboard!") },
                                onRequestSignIn = onRequestSignIn
                            )

                            AppDestination.RESULTS -> {
                                val summary = lastSummary
                                if (summary != null) {
                                    MatchResultsScreen(
                                        summary = summary,
                                        onPlayAgain = {
                                            if (lastWasPractice) {
                                                practiceVm.startSession(profile, PracticeDifficulty.MEDIUM, settings.practiceTimerEnabled)
                                                destination = AppDestination.PRACTICE_AR
                                            } else {
                                                destination = AppDestination.LOBBY
                                            }
                                        },
                                        onReturnHome = { destination = AppDestination.HOME }
                                    )
                                } else {
                                    destination = AppDestination.HOME
                                }
                            }

                            AppDestination.PRACTICE_AR, AppDestination.MULTIPLAYER_AR -> Unit
                        }
                    }
                }
            }
        }
    }
}
