package com.example

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.billing.BillingUiState
import com.example.billing.PlayBillingManager
import com.example.core.configureAppCheck
import com.example.core.formatRelativeTime
import com.example.data.AdminRepository
import com.example.data.AiChatRepository
import com.example.data.AiWorldRepository
import com.example.data.CommunityRepository
import com.example.data.GameRepository
import com.example.data.GuestMigrationDecision
import com.example.data.GuestMigrationPlanner
import com.example.data.GuestSessionData
import com.example.data.GuestSessionManager
import com.example.data.RealtimeSocialRepository
import com.example.data.ThemePreferencesManager
import com.example.engine.AdminSecurityEngine
import com.example.engine.CelebrityCatalog
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.AiWorldCatalog
import com.example.model.AppFeatureKey
import com.example.model.CreatorPost
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile
import com.example.model.UiState
import com.example.notifications.AppVisibilityTracker
import com.example.notifications.DeepLinkPayload
import com.example.notifications.InAppNotificationBus
import com.example.notifications.NotificationChannels
import com.example.notifications.WorldSyncWorker
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.reauthenticateCurrentGoogleUser
import com.example.ui.auth.signOutWithCleanup
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import com.example.core.formatCompactCount
import com.example.ui.components.AccountSwitcherBottomSheet
import com.example.ui.components.CreateMenuOption
import com.example.ui.components.FeedSkeletonLoadingView
import com.example.ui.components.FlatEditorialBottomBar
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.components.ModernCreateMenuSheet
import com.example.ui.components.PremiumUnlockedCelebrationDialog
import com.example.ui.components.SandboxUnlockedDialog
import com.example.ui.screens.AdminDashboardScreen
import com.example.ui.screens.AiCharacterProfileScreen
import com.example.ui.screens.AnimatedBrandIntroScreen
import com.example.ui.screens.CallHistoryScreen
import com.example.ui.screens.CoinWalletAndPromotionsScreen
import com.example.ui.screens.CollaborationsAndEventsScreen
import com.example.ui.screens.CommunitiesHubScreen
import com.example.ui.screens.CommunityDetailScreen
import com.example.ui.screens.CreateContentScreen
import com.example.ui.screens.CreatorDashboardScreen
import com.example.ui.screens.DirectMessageRoomScreen
import com.example.ui.screens.DirectMessagesInboxScreen
import com.example.ui.screens.EditProfileAndPreviewScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FeatureUnavailableGateScreen
import com.example.ui.screens.FollowersAndFollowingScreen
import com.example.ui.screens.GoLiveScreen
import com.example.ui.screens.GroupChatRoomScreen
import com.example.ui.screens.GuestModeFameGramApp
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.InteractiveStoryViewerScreen
import com.example.ui.screens.LiveCallScreen
import com.example.ui.screens.ManageProfilesScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PersonaProfileScreen
import com.example.ui.screens.PremiumIntroPopup
import com.example.ui.screens.PremiumMembershipScreen
import com.example.ui.screens.ProfileFrameStudioScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.PromoteContentBottomSheet
import com.example.ui.screens.QuotaLimitDialog
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SandboxMembershipScreen
import com.example.ui.screens.SettingsAndSandboxScreen
import com.example.ui.screens.StoryAccountDeck
import com.example.ui.screens.StorySegmentItem
import com.example.ui.screens.TasksAndRewardsScreen
import com.example.ui.frames.ProfileFrameEntitlementManager
import com.example.ui.motion.DynamicActivityCapsuleOverlay
import com.example.ui.motion.LiquidGlassBottomNavBar
import com.example.ui.motion.MotionPreferencesManager
import com.example.ui.motion.MotionSettings
import com.example.ui.motion.ProvideFameGramMotion
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.FameGramTheme
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.AdminViewModel
import com.example.viewmodel.GameViewModel
import com.example.viewmodel.RealtimeSocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val _pendingDeepLink = MutableStateFlow<String?>(null)
    private val pendingDeepLink: StateFlow<String?> = _pendingDeepLink.asStateFlow()
    private val _pendingNotificationDocId = MutableStateFlow<String?>(null)
    private val pendingNotificationDocId: StateFlow<String?> = _pendingNotificationDocId.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        com.example.core.PerformanceMonitor.markAppStart()
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Mandatory Firebase App Check wiring with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)

        // Initialize Android Notification Channels (periodic background sync deferred until after first frame)
        NotificationChannels.ensureChannelsCreated(this)
        NotificationChannels.extractDeepLinkFromIntent(intent)?.let { _pendingDeepLink.value = it }
        extractCommunityUriDeepLink(intent)?.let { _pendingDeepLink.value = it }
        NotificationChannels.extractNotificationDocId(intent)?.let { _pendingNotificationDocId.value = it }

        enableEdgeToEdge()

        setContent {
            AppRoot(
                pendingDeepLinkFlow = pendingDeepLink,
                pendingNotificationDocIdFlow = pendingNotificationDocId,
                onDeepLinkConsumed = {
                    _pendingDeepLink.value = null
                    _pendingNotificationDocId.value = null
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NotificationChannels.extractDeepLinkFromIntent(intent)?.let { _pendingDeepLink.value = it }
        extractCommunityUriDeepLink(intent)?.let { _pendingDeepLink.value = it }
        NotificationChannels.extractNotificationDocId(intent)?.let { _pendingNotificationDocId.value = it }
    }

    private fun extractCommunityUriDeepLink(intent: Intent?): String? {
        val data = intent?.data ?: return null
        val path = data.path.orEmpty().trim('/')
        return when {
            data.scheme.equals("famegram", ignoreCase = true) &&
                data.host.equals("community", ignoreCase = true) -> {
                val cid = path.substringBefore('/').trim()
                if (cid.isNotBlank()) "community:$cid" else "communities"
            }
            data.host.equals("famegram.evokinstudios.app", ignoreCase = true) &&
                path.startsWith("community") -> {
                val cid = path.removePrefix("community").trim('/').substringBefore('/').trim()
                if (cid.isNotBlank()) "community:$cid" else "communities"
            }
            else -> null
        }
    }

    override fun onStart() {
        super.onStart()
        AppVisibilityTracker.onForeground()
    }

    override fun onStop() {
        super.onStop()
        AppVisibilityTracker.onBackground()
    }
}

private enum class MainTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Home", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("explore", "Explore", Icons.Filled.Search, Icons.Outlined.Search),
    CREATE("create", "Create", Icons.Filled.AddBox, Icons.Outlined.AddBox),
    REELS("reels", "Reels", Icons.Filled.Movie, Icons.Outlined.Movie),
    PROFILE("profile", "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

private sealed interface AppDestination {
    data class Main(val tab: MainTab, val createInitialTab: Int = 0) : AppDestination
    data object DmInbox : AppDestination
    data class ChatRoom(val personaId: String) : AppDestination
    data class GroupChatRoom(val groupId: String) : AppDestination
    data object GoLive : AppDestination
    data object CallHistory : AppDestination
    data object Notifications : AppDestination
    data object NotificationSettings : AppDestination
    data object Collaborations : AppDestination
    data object Dashboard : AppDestination
    data object Tasks : AppDestination
    data object Settings : AppDestination
    data object Sandbox : AppDestination
    data object Premium : AppDestination
    data object ProfileFrameStudio : AppDestination
    data object ManageProfiles : AppDestination
    data object Verification : AppDestination
    data object AdminDashboard : AppDestination
    data object CoinWallet : AppDestination
    data object Communities : AppDestination
    data class CommunityDetail(val communityId: String) : AppDestination
    data class Followers(val initialTab: Int) : AppDestination
    data class PersonaProfile(val personaId: String) : AppDestination
    data class PublicProfile(val record: com.example.model.PublicProfileRecord) : AppDestination
    data class AiCharacterProfile(val characterId: String) : AppDestination
    data class EditProfile(val startPreview: Boolean) : AppDestination
    data class OwnStoryView(val storyId: String) : AppDestination
    data class PersonaStoryView(val persona: DirectoryPersona) : AppDestination
}

@Composable
private fun AppRoot(
    pendingDeepLinkFlow: StateFlow<String?>,
    pendingNotificationDocIdFlow: StateFlow<String?>,
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val rootScope = rememberCoroutineScope()
    val themePrefs = remember(context) { ThemePreferencesManager(context) }
    val selectedThemeMode by themePrefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.EDITORIAL_WHITE)
    val motionPrefs = remember(context) { MotionPreferencesManager(context) }
    val motionSettings by motionPrefs.settingsFlow.collectAsStateWithLifecycle(initialValue = MotionSettings())

    val guestManager = remember(context) { GuestSessionManager(context) }
    val guestSession by guestManager.session.collectAsStateWithLifecycle()

    var showBrandIntro by remember { mutableStateOf(true) }
    var restartNonce by remember { mutableStateOf(0) }
    var skipAutoSignIn by remember { mutableStateOf(false) }
    var openAdminOnLaunch by remember { mutableStateOf(false) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    SideEffect {
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            val useLightBars = !selectedThemeMode.isDark
            controller.isAppearanceLightStatusBars = useLightBars
            controller.isAppearanceLightNavigationBars = useLightBars
        }
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    key(restartNonce) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (currentUser == null && guestSession.active) {
                FameGramTheme(themeMode = selectedThemeMode) {
                    GuestModeFameGramApp(
                        guestSession = guestSession,
                        guestManager = guestManager,
                        onRequestLinkGoogleAccount = {
                            // Keep guestSession data intact for safe upgrade/migration once Google Sign-In completes
                            guestManager.deactivateKeepingData()
                            skipAutoSignIn = true
                        },
                        onExitGuestToSignIn = {
                            guestManager.deactivateKeepingData()
                            skipAutoSignIn = true
                        }
                    )
                }
            } else if (currentUser == null) {
                FameGramTheme(themeMode = selectedThemeMode) {
                    AuthScreen(
                        skipAutoSignIn = skipAutoSignIn,
                        onAuthSuccess = {
                            skipAutoSignIn = false
                            currentUser = Firebase.auth.currentUser
                        },
                        onContinueAsGuest = {
                            guestManager.startOrResumeGuestSession()
                        },
                        onAdminAuthSuccess = {
                            skipAutoSignIn = false
                            openAdminOnLaunch = true
                            currentUser = Firebase.auth.currentUser
                        }
                    )
                }
            } else {
                val user = currentUser!!
                val uid = user.uid
                val pendingGuestMigration = if (guestSession.guestId.isNotBlank()) guestSession else null
                // Key composition and ViewModel by uid + restartNonce so surrender / account switch cleanly resets everything
                key(uid, restartNonce) {
                    ProvideFameGramMotion(settings = motionSettings) {
                        AuthenticatedFameGramApp(
                            currentUserId = uid,
                            userDisplayName = user.displayName ?: "New Creator",
                            userEmail = user.email ?: "creator@famegram.app",
                            selectedThemeMode = selectedThemeMode,
                            onSelectThemeMode = { mode ->
                                rootScope.launch { themePrefs.setThemeMode(mode) }
                            },
                            motionSettings = motionSettings,
                            onUpdateMotionSettings = { next ->
                                rootScope.launch { motionPrefs.saveSettings(next) }
                            },
                            pendingDeepLinkFlow = pendingDeepLinkFlow,
                            pendingNotificationDocIdFlow = pendingNotificationDocIdFlow,
                            onDeepLinkConsumed = onDeepLinkConsumed,
                            pendingGuestSession = pendingGuestMigration,
                            onClearGuestSession = { guestManager.clearGuestSession() },
                            initialDedicatedAdminMode = openAdminOnLaunch,
                            onConsumeDedicatedAdminMode = { openAdminOnLaunch = false },
                            onSignedOutOrSwitchedAccount = {
                                openAdminOnLaunch = false
                                skipAutoSignIn = true
                                currentUser = null
                            },
                            onRestartGameAfterSurrender = {
                                openAdminOnLaunch = false
                                guestManager.clearGuestSession()
                                skipAutoSignIn = true
                                currentUser = null
                                showBrandIntro = true
                                restartNonce += 1
                            }
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = showBrandIntro,
                enter = fadeIn(androidx.compose.animation.core.tween(120)),
                exit = fadeOut(androidx.compose.animation.core.tween(240))
            ) {
                FameGramTheme(themeMode = selectedThemeMode) {
                    AnimatedBrandIntroScreen(
                        onFinished = { showBrandIntro = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedFameGramApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    selectedThemeMode: ThemeMode,
    onSelectThemeMode: (ThemeMode) -> Unit,
    motionSettings: MotionSettings = MotionSettings(),
    onUpdateMotionSettings: (MotionSettings) -> Unit = {},
    pendingDeepLinkFlow: StateFlow<String?>,
    pendingNotificationDocIdFlow: StateFlow<String?>,
    onDeepLinkConsumed: () -> Unit,
    pendingGuestSession: GuestSessionData? = null,
    onClearGuestSession: () -> Unit = {},
    initialDedicatedAdminMode: Boolean = false,
    onConsumeDedicatedAdminMode: () -> Unit = {},
    onSignedOutOrSwitchedAccount: () -> Unit = {},
    onRestartGameAfterSurrender: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var dedicatedAdminMode by remember(initialDedicatedAdminMode) { mutableStateOf(initialDedicatedAdminMode) }

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val defaultHandle = userEmail.substringBefore("@").ifBlank { "new_creator" }
                GameViewModel(
                    repository = GameRepository(db),
                    aiChatRepository = AiChatRepository(),
                    currentUserId = currentUserId,
                    defaultDisplayName = userDisplayName,
                    defaultUsername = defaultHandle,
                    userEmail = userEmail,
                    communityRepository = CommunityRepository(db),
                    aiWorldRepository = AiWorldRepository(db)
                )
            }
        }
    )

    val realtimeVm: RealtimeSocialViewModel = viewModel(
        key = "rt_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                RealtimeSocialViewModel(
                    repository = RealtimeSocialRepository(db),
                    aiChatRepository = AiChatRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val adminVm: AdminViewModel = viewModel(
        key = "admin_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                AdminViewModel(
                    repository = AdminRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val billingManager = remember(context, viewModel, currentUserId) {
        PlayBillingManager(
            context = context,
            currentUidProvider = { currentUserId },
            onTierSubscriptionTokenReadyForServerVerification = { tier, _, token, autoRenewing ->
                viewModel.submitPendingTierSubscription(tier, token, autoRenewing)
            },
            onSandboxMonthlyTokenReadyForServerVerification = { _, token, autoRenewing ->
                viewModel.submitPendingSandboxMonthlySubscription(token, autoRenewing)
            },
            onSubscriptionVerified = { productId, tierLabel ->
                viewModel.onPlaySubscriptionVerified(productId, tierLabel)
            }
        )
    }

    LaunchedEffect(billingManager) {
        billingManager.connectAndLoadSubscription()
    }

    // Register current device FCM token in Firestore for background push delivery
    LaunchedEffect(currentUserId) {
        FirebaseMessaging.getInstance().token.addOnSuccessListener { token ->
            if (!token.isNullOrBlank()) {
                viewModel.registerFcmToken(token, context)
            }
        }
    }

    // Trigger real-world offline catch-up AND Play Billing queryPurchasesAsync on ON_RESUME
    // to catch delayed Indian UPI approvals, renewals, and background state transitions.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel, billingManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncOfflineWorldNow()
                billingManager.refreshOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    DisposableEffect(billingManager) {
        onDispose { billingManager.release() }
    }

    val billingState by billingManager.state.collectAsStateWithLifecycle()
    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val activeActivityCapsule by viewModel.activeActivityCapsule.collectAsStateWithLifecycle()
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val aiCharacters by viewModel.aiCharacters.collectAsStateWithLifecycle()
    val userAiStates by viewModel.userAiCharacterStates.collectAsStateWithLifecycle()
    val chatThreads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val sponsorships by viewModel.sponsorships.collectAsStateWithLifecycle()
    val collaborations by viewModel.collaborations.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPreferences.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()
    val postPublishState by viewModel.postPublishState.collectAsStateWithLifecycle()
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()
    val celebrationMilestone by viewModel.celebrationMilestone.collectAsStateWithLifecycle()
    val sandboxUnlockedEvent by viewModel.sandboxUnlockedEvent.collectAsStateWithLifecycle()
    val premiumUnlockedEvent by viewModel.premiumUnlockedEvent.collectAsStateWithLifecycle()
    val quotaLimitPrompt by viewModel.quotaLimitPrompt.collectAsStateWithLifecycle()
    val likedDirPosts by viewModel.likedDirectoryPosts.collectAsStateWithLifecycle()
    val savedDirPosts by viewModel.savedDirectoryPosts.collectAsStateWithLifecycle()
    val moderationAppeals by viewModel.moderationAppeals.collectAsStateWithLifecycle()
    val pendingDeepLink by pendingDeepLinkFlow.collectAsStateWithLifecycle()
    val pendingNotificationDocId by pendingNotificationDocIdFlow.collectAsStateWithLifecycle()

    // v4.0.0 Realtime Social state (Go Live, Voice/Video Calling, Call History, Group Chats)
    val liveSessions by realtimeVm.liveSessions.collectAsStateWithLifecycle()
    val activeLive by realtimeVm.activeLive.collectAsStateWithLifecycle()
    val activeLiveChat by realtimeVm.activeLiveChat.collectAsStateWithLifecycle()
    val activeCall by realtimeVm.activeCall.collectAsStateWithLifecycle()
    val callHistory by realtimeVm.callHistory.collectAsStateWithLifecycle()
    val groupChats by realtimeVm.groupChats.collectAsStateWithLifecycle()
    val activeGroupMessages by realtimeVm.activeGroupMessages.collectAsStateWithLifecycle()
    val activeGroupAiState by realtimeVm.activeGroupAiState.collectAsStateWithLifecycle()

    // Phase 3 & 5: Admin remote config, verified admin session, multi-profile slots, wallet, promos & communities
    val creatorProfiles by viewModel.creatorProfiles.collectAsStateWithLifecycle()
    val publicProfiles by viewModel.publicProfiles.collectAsStateWithLifecycle()
    val searchProfileResults by viewModel.searchProfileResults.collectAsStateWithLifecycle()
    val isSearchingProfiles by viewModel.isSearchingProfiles.collectAsStateWithLifecycle()
    val promotions by viewModel.promotions.collectAsStateWithLifecycle()
    val verificationApplications by viewModel.verificationApplications.collectAsStateWithLifecycle()
    val isSubmittingVerification by viewModel.isSubmittingVerification.collectAsStateWithLifecycle()
    val detectedPhoneBackup by viewModel.detectedPhoneBackup.collectAsStateWithLifecycle()
    val lastBackupEpochMs by viewModel.lastBackupEpochMs.collectAsStateWithLifecycle()
    val activeCloutWar by viewModel.activeCloutWar.collectAsStateWithLifecycle()
    val walletSummary by viewModel.walletSummary.collectAsStateWithLifecycle()
    val communities by viewModel.communities.collectAsStateWithLifecycle()
    val activeCommunity by viewModel.activeCommunity.collectAsStateWithLifecycle()
    val activeCommunityPosts by viewModel.activeCommunityPosts.collectAsStateWithLifecycle()
    val activeCommunityChat by viewModel.activeCommunityChat.collectAsStateWithLifecycle()
    val selectedCommunityChannel by viewModel.selectedCommunityChannel.collectAsStateWithLifecycle()
    val claimedEcosystemMissionIds by viewModel.claimedEcosystemMissionIds.collectAsStateWithLifecycle()
    val isLaunchingPromotion by viewModel.isLaunchingPromotion.collectAsStateWithLifecycle()
    val globalAdminConfig by adminVm.globalConfig.collectAsStateWithLifecycle()
    val adminSession by adminVm.adminSession.collectAsStateWithLifecycle()
    val isAdminSessionActive by adminVm.isAdminSessionActive.collectAsStateWithLifecycle()
    val adminUsers by adminVm.users.collectAsStateWithLifecycle()
    val adminAuditLogs by adminVm.auditLogs.collectAsStateWithLifecycle()
    val adminTeamMembers by adminVm.teamMembers.collectAsStateWithLifecycle()
    val adminAnnouncements by adminVm.announcements.collectAsStateWithLifecycle()
    val adminNotifDiagnostics by adminVm.notificationDiagnostics.collectAsStateWithLifecycle()
    val adminActiveUserTokens by adminVm.activeUserTokens.collectAsStateWithLifecycle()
    val adminRegisteredUsers by adminVm.registeredUserResults.collectAsStateWithLifecycle()
    val isSearchingAdminUsers by adminVm.isSearchingRegisteredUsers.collectAsStateWithLifecycle()
    val ownAdminTeamAssignment by adminVm.ownTeamAssignment.collectAsStateWithLifecycle()
    val accountDeletionState by viewModel.accountDeletionState.collectAsStateWithLifecycle()
    val isEquippingFrame by viewModel.isEquippingFrame.collectAsStateWithLifecycle()
    val frameEquipError by viewModel.frameEquipError.collectAsStateWithLifecycle()
    val isGeneratingSandboxFollowers by viewModel.isGeneratingSandboxFollowers.collectAsStateWithLifecycle()
    val searchError by viewModel.searchError.collectAsStateWithLifecycle()
    val locallyHiddenProfileIds by viewModel.locallyHiddenProfileIds.collectAsStateWithLifecycle()
    val identityDeletionState by viewModel.identityDeletionState.collectAsStateWithLifecycle()
    val isAdminBusy by adminVm.isBusy.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        com.example.core.PerformanceMonitor.markFirstFrameRendered()
        delay(800L)
        WorldSyncWorker.schedulePeriodic(context.applicationContext)
    }

    var activeInAppBanner by remember { mutableStateOf<DeepLinkPayload?>(null) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var showAccountSwitcher by remember { mutableStateOf(false) }
    var confirmFormatPhoneBackup by remember { mutableStateOf(false) }
    var exploreInitialQuery by remember { mutableStateOf("") }
    var exploreAutoFocusNonce by remember { mutableIntStateOf(0) }
    var savedReelIndex by rememberSaveable { mutableIntStateOf(0) }
    val preservedNavStates = remember { com.example.ui.navigation.PreservedNavigationStates() }

    val openBackupFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            viewModel.importBackupFromUri(context, uri)
        }
    }

    val openBackupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                )
            }
            com.example.data.PersistentBackupManager.saveSafTreeUri(context, uri.toString())
            viewModel.backupNow(context, themeModeId = selectedThemeMode.id)
        }
    }

    LaunchedEffect(currentUserId, userEmail) {
        viewModel.initializeWithBackupGuard(context) { restoredThemeId ->
            onSelectThemeMode(ThemeMode.fromId(restoredThemeId))
        }
    }

    LaunchedEffect(posts.size, stories.size, creatorProfiles.size, communities.size, promotions.size, selectedThemeMode) {
        if (posts.isNotEmpty() || stories.isNotEmpty() || creatorProfiles.size > 1) {
            viewModel.scheduleDebouncedBackup(context, themeModeId = selectedThemeMode.id)
        }
    }
    var promoteTargetPost by remember { mutableStateOf<CreatorPost?>(null) }
    var dismissedNotifOnboardingThisSession by remember { mutableStateOf(false) }
    var introPopupHandledThisSession by remember { mutableStateOf(false) }
    var promoBannerDismissedThisSession by remember { mutableStateOf(false) }
    var guestConflictCloudProfile by remember { mutableStateOf<PlayerProfile?>(null) }
    var guestMigrationChecked by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.markNotificationOnboardingSeen()
        dismissedNotifOnboardingThisSession = true
    }

    val isDarkTheme = (profileState as? UiState.Success)?.data?.darkMode ?: globalAdminConfig.defaultDarkTheme
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        realtimeVm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    LaunchedEffect(Unit) {
        adminVm.events.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    // Phase 2: Safe non-destructive Guest -> Google account migration check
    LaunchedEffect(pendingGuestSession, profileState) {
        if (pendingGuestSession != null && !guestMigrationChecked && profileState is UiState.Success) {
            guestMigrationChecked = true
            val cloudProfile = (profileState as UiState.Success<PlayerProfile>).data
            if (!cloudProfile.onboardingCompleted && cloudProfile.followerCount == 0L) {
                // Brand new Google account -> migrate Guest profile seamlessly
                val fields = GuestMigrationPlanner.buildMigrationFields(
                    guest = pendingGuestSession,
                    existingCloudProfile = null,
                    decision = GuestMigrationDecision.CREATE_NEW_CLOUD_FROM_GUEST
                )
                viewModel.applyGuestMigrationFields(fields)
                onClearGuestSession()
            } else {
                // Existing cloud account -> ask user safely before modifying anything
                guestConflictCloudProfile = cloudProfile
            }
        }
    }

    LaunchedEffect(Unit) {
        InAppNotificationBus.events.collect { payload ->
            activeInAppBanner = payload
        }
    }

    LaunchedEffect(activeInAppBanner) {
        if (activeInAppBanner != null) {
            delay(4_500L)
            activeInAppBanner = null
        }
    }

    val navStack = remember { mutableStateListOf<AppDestination>(AppDestination.Main(MainTab.HOME)) }
    val currentDest = navStack.last()

    fun navigateTo(dest: AppDestination) {
        if (dest is AppDestination.Main) {
            if (navStack.size == 1 && navStack.first() == dest) return
            navStack.clear()
            navStack.add(dest)
        } else {
            if (navStack.lastOrNull() == dest) return
            navStack.add(dest)
        }
    }

    fun handleDeepLink(destination: String) {
        val clean = destination.trim()
        when {
            clean.startsWith("chat:") -> {
                val personaId = clean.removePrefix("chat:")
                CelebrityCatalog.findById(personaId)?.let { persona ->
                    viewModel.openChat(persona)
                    navigateTo(AppDestination.ChatRoom(persona.id))
                } ?: navigateTo(AppDestination.DmInbox)
            }
            clean.startsWith("profile:") -> {
                val personaId = clean.removePrefix("profile:")
                navigateTo(AppDestination.PersonaProfile(personaId))
            }
            clean == "dm_inbox" -> navigateTo(AppDestination.DmInbox)
            clean == "live" -> navigateTo(AppDestination.GoLive)
            clean == "call_history" || clean == "calls" -> navigateTo(AppDestination.CallHistory)
            clean == "collaborations" -> navigateTo(AppDestination.Collaborations)
            clean == "dashboard" -> navigateTo(AppDestination.Dashboard)
            clean == "tasks" -> navigateTo(AppDestination.Tasks)
            clean == "reels" -> navigateTo(AppDestination.Main(MainTab.REELS))
            clean == "home" -> navigateTo(AppDestination.Main(MainTab.HOME))
            clean == "followers" -> navigateTo(AppDestination.Followers(0))
            clean == "premium" -> navigateTo(AppDestination.Premium)
            clean == "sandbox" -> navigateTo(AppDestination.Sandbox)
            clean == "wallet" || clean == "promotions" -> navigateTo(AppDestination.CoinWallet)
            clean == "communities" -> navigateTo(AppDestination.Communities)
            clean.startsWith("community:") -> {
                val cid = clean.removePrefix("community:")
                viewModel.openCommunity(cid)
                navigateTo(AppDestination.CommunityDetail(cid))
            }
            clean == "settings" -> navigateTo(AppDestination.Settings)
            clean == "notification_settings" -> navigateTo(AppDestination.NotificationSettings)
            else -> navigateTo(AppDestination.Notifications)
        }
    }

    LaunchedEffect(pendingDeepLink, pendingNotificationDocId, profileState) {
        if ((pendingDeepLink != null || pendingNotificationDocId != null) && profileState is UiState.Success) {
            pendingNotificationDocId?.let { docId ->
                viewModel.markNotificationOpened(docId)
            }
            pendingDeepLink?.let { dest ->
                handleDeepLink(dest)
            }
            onDeepLinkConsumed()
        }
    }

    fun navigateBack() {
        if (navStack.size > 1) {
            val popped = navStack.removeAt(navStack.lastIndex)
            if (popped is AppDestination.ChatRoom) {
                viewModel.closeChat()
            } else if (popped is AppDestination.GroupChatRoom) {
                realtimeVm.closeGroupChat()
            }
        } else if (currentDest is AppDestination.Main && currentDest.tab != MainTab.HOME) {
            navStack[0] = AppDestination.Main(MainTab.HOME)
        }
    }

    BackHandler(enabled = navStack.size > 1 || (currentDest is AppDestination.Main && currentDest.tab != MainTab.HOME)) {
        navigateBack()
    }

    FameGramTheme(themeMode = selectedThemeMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            when (val pState = profileState) {
                is UiState.Loading -> {
                    FeedSkeletonLoadingView(modifier = Modifier.fillMaxSize())
                }
                is UiState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Text("Couldn't sync your creator profile", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = pState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                Button(onClick = { viewModel.retryProfileInit() }) {
                                    Text("Retry Sync")
                                }
                                Button(
                                    onClick = {
                                        signOutWithCleanup(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onBeforeSignOut = { viewModel.deactivateFcmTokenNow(context) }
                                        ) {
                                            onSignedOutOrSwitchedAccount()
                                        }
                                    }
                                ) {
                                    Text("Sign Out")
                                }
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val profile = pState.data
                    LaunchedEffect(profile.activeProfileId) {
                        realtimeVm.syncActiveProfileId(profile.activeProfileId)
                    }
                    if (profile.accountSuspended) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(24.dp)
                            ) {
                                Text("Account Suspended", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = BrandCoral)
                                Text(
                                    text = profile.suspensionReason.ifBlank { "This FameGram account has been suspended by an administrator." },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        signOutWithCleanup(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onBeforeSignOut = { viewModel.deactivateFcmTokenNow(context) }
                                        ) {
                                            onSignedOutOrSwitchedAccount()
                                        }
                                    }
                                ) {
                                    Text("Sign Out / Switch Account")
                                }
                            }
                        }
                    } else if (dedicatedAdminMode) {
                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) }
                        ) { innerPadding ->
                            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                AdminDashboardDestinationHost(
                                    adminVm = adminVm,
                                    snackbarHostState = snackbarHostState,
                                    awaitSessionHydration = true,
                                    onBack = {
                                        onConsumeDedicatedAdminMode()
                                        if (profile.onboardingCompleted) {
                                            dedicatedAdminMode = false
                                        } else {
                                            adminVm.lockAdminSession {
                                                signOutWithCleanup(
                                                    credentialManager = credentialManager,
                                                    scope = scope,
                                                    onBeforeSignOut = { viewModel.deactivateFcmTokenNow(context) }
                                                ) {
                                                    onSignedOutOrSwitchedAccount()
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    } else if (!profile.onboardingCompleted) {
                        OnboardingScreen(
                            profile = profile,
                            selectedThemeMode = selectedThemeMode,
                            onSelectThemeMode = { mode ->
                                onSelectThemeMode(mode)
                                viewModel.toggleDarkMode(mode.isDark)
                            },
                            onSaveStep = { step, displayName, username, dobIso, gender, country, bio, interests, contentPrefs, avatarKey, privateAccount, completed ->
                                viewModel.saveOnboardingProgress(
                                    step = step.toLong(),
                                    displayName = displayName,
                                    username = username,
                                    dateOfBirth = dobIso,
                                    genderOptional = gender,
                                    countryRegion = country,
                                    bio = bio,
                                    avatarPreset = avatarKey,
                                    privateAccount = privateAccount,
                                    interests = interests,
                                    contentPreferences = contentPrefs,
                                    completed = completed
                                )
                            }
                        )
                    } else {
                    val showMainChrome = currentDest is AppDestination.Main
                    val activeTab = (currentDest as? AppDestination.Main)?.tab ?: MainTab.HOME
                    val unreadNotifCount = notifications.count { !it.readFlag }
                    val unreadDmCount = chatThreads.sumOf { it.unreadCount.toInt() }
                    val hasActivePremium = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
                    val shouldShowCompactPromoBanner = !hasActivePremium &&
                        !promoBannerDismissedThisSession &&
                        profile.premiumPromoDismissedCount in 1L..4L &&
                        (System.currentTimeMillis() - profile.premiumPromoLastShownEpochMs) >= 86_400_000L &&
                        activeCall == null &&
                        !activeLive.isLive

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 700.dp

                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (showMainChrome && !useRail) {
                                    val dockInitials = profile.displayName
                                        .split(" ")
                                        .filter { it.isNotBlank() }
                                        .take(2)
                                        .joinToString("") { it.first().uppercaseChar().toString() }
                                        .ifBlank { profile.username.take(2).uppercase() }
                                    val effectiveNavFrameId = remember(
                                        profile.equippedProfileFrameId,
                                        profile.subscriptionTier,
                                        profile.isPremium,
                                        profile.premiumSubscriptionStatus,
                                        profile.premiumExpiresAtEpochMs
                                    ) {
                                        ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(profile)
                                    }
                                    LiquidGlassBottomNavBar(
                                        activeRoute = activeTab.route,
                                        profileAvatarKey = profile.avatarPreset.ifBlank { null },
                                        profileInitials = dockInitials,
                                        profileFrameId = effectiveNavFrameId,
                                        unreadNotifications = unreadNotifCount,
                                        onSelectHome = { navigateTo(AppDestination.Main(MainTab.HOME)) },
                                        onSelectExplore = { navigateTo(AppDestination.Main(MainTab.EXPLORE)) },
                                        onLongPressSearch4s = {
                                            exploreAutoFocusNonce += 1
                                            navigateTo(AppDestination.Main(MainTab.EXPLORE))
                                        },
                                        onOpenCreateMenu = { showCreateMenu = true },
                                        onSelectReels = { navigateTo(AppDestination.Main(MainTab.REELS)) },
                                        onSelectProfile = { navigateTo(AppDestination.Main(MainTab.PROFILE)) },
                                        onLongPressProfile = { showAccountSwitcher = true }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                if (showMainChrome && useRail) {
                                    NavigationRail {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        MainTab.entries.forEach { tab ->
                                            val selected = activeTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = {
                                                    if (tab == MainTab.CREATE) {
                                                        showCreateMenu = true
                                                    } else {
                                                        navigateTo(AppDestination.Main(tab))
                                                    }
                                                },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label
                                                    )
                                                },
                                                label = { Text(tab.label) },
                                                modifier = Modifier.testTag("rail_${tab.route}")
                                            )
                                        }
                                    }
                                }

                                Box(modifier = Modifier.weight(1f)) {
                                    when (val dest = currentDest) {
                                        is AppDestination.Main -> {
                                            when (dest.tab) {
                                                MainTab.HOME -> HomeFeedScreen(
                                                    profile = profile,
                                                    posts = posts,
                                                    stories = stories,
                                                    unreadNotifications = unreadNotifCount,
                                                    unreadDms = unreadDmCount,
                                                    likedDirectoryPosts = likedDirPosts,
                                                    savedDirectoryPosts = savedDirPosts,
                                                    onOpenNotifications = { navigateTo(AppDestination.Notifications) },
                                                    onOpenDms = { navigateTo(AppDestination.DmInbox) },
                                                    onOpenTasks = { navigateTo(AppDestination.Tasks) },
                                                    onOpenCreateStory = { navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 2)) },
                                                    onOpenCreatePost = { navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 0)) },
                                                    onOpenOwnStory = { navigateTo(AppDestination.OwnStoryView(it.id)) },
                                                    onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                                    onOpenPersonaStory = { navigateTo(AppDestination.PersonaStoryView(it)) },
                                                    onLikeOwnPost = { viewModel.toggleLikeOwnPost(it) },
                                                    onSaveOwnPost = { viewModel.toggleSaveOwnPost(it) },
                                                    onShareOwnPost = { viewModel.shareOwnPost(it) },
                                                    onCommentOwnPost = { post, txt -> viewModel.addCommentToOwnPost(post, txt) },
                                                    onDeleteOwnPost = { viewModel.deleteOwnPost(it) },
                                                    onToggleLikeDirectoryPost = { viewModel.toggleLikeDirectoryPost(it) },
                                                    onToggleSaveDirectoryPost = { viewModel.toggleSaveDirectoryPost(it) },
                                                    onToggleFollowPersona = { viewModel.toggleFollowPersona(it) },
                                                    onOpenExplore = { navigateTo(AppDestination.Main(MainTab.EXPLORE)) },
                                                    onOpenReels = { navigateTo(AppDestination.Main(MainTab.REELS)) },
                                                    onOpenPremium = { navigateTo(AppDestination.Premium) },
                                                    onReportContent = { id, reason -> viewModel.reportContent(id, reason) },
                                                    onBlockAccount = { id, handle -> viewModel.toggleBlockAccount(id, handle) },
                                                    liveSessions = liveSessions,
                                                    onOpenGoLive = { navigateTo(AppDestination.GoLive) },
                                                    showPremiumPromoBanner = shouldShowCompactPromoBanner,
                                                    onDismissPremiumPromoBanner = {
                                                        promoBannerDismissedThisSession = true
                                                        viewModel.recordPremiumPromoDismissed()
                                                    },
                                                    onEditOwnPost = { postId, cap, loc, alt, aud, hideComments ->
                                                        realtimeVm.editOwnPost(postId, cap, loc, alt, aud, hideComments)
                                                    },
                                                    activePromotedPostIds = promotions.filter { it.status == "ACTIVE" }.map { it.contentId }.toSet(),
                                                    onPromoteOwnPost = { promoteTargetPost = it },
                                                    onNotInterested = { viewModel.markContentNotInterested(it) },
                                                    onOpenCoinWallet = { navigateTo(AppDestination.CoinWallet) },
                                                    onOpenCommunities = { navigateTo(AppDestination.Communities) },
                                                    communities = communities,
                                                    onOpenCommunity = { cid ->
                                                        viewModel.openCommunity(cid)
                                                        navigateTo(AppDestination.CommunityDetail(cid))
                                                    },
                                                    onToggleJoinCommunity = { comm ->
                                                        viewModel.toggleJoinCommunity(comm)
                                                    },
                                                    activeCloutWar = activeCloutWar,
                                                    onResolveCloutWar = { choice -> viewModel.resolveCloutWar(choice) },
                                                    onTriggerCloutWar = { viewModel.triggerCloutWar() },
                                                    globalAnnouncementText = globalAdminConfig.maintenanceAnnouncement,
                                                    officialAnnouncements = remember(adminAnnouncements) {
                                                        adminAnnouncements.take(10).map { ann ->
                                                            com.example.ui.screens.OfficialAnnouncementBannerItem(
                                                                id = ann.id.ifBlank { "${ann.createdAtEpochMs}_${ann.title}" },
                                                                title = ann.title,
                                                                message = ann.message,
                                                                category = ann.category,
                                                                priority = ann.priority,
                                                                deepLinkDestination = ann.deepLinkDestination,
                                                                timestampEpochMs = ann.createdAtEpochMs
                                                            )
                                                        }
                                                    },
                                                    onOpenAnnouncementDeepLink = { link ->
                                                        when (link.lowercase()) {
                                                            "wallet" -> navigateTo(AppDestination.CoinWallet)
                                                            "communities" -> navigateTo(AppDestination.Communities)
                                                            "dashboard" -> navigateTo(AppDestination.Dashboard)
                                                            "reels" -> navigateTo(AppDestination.Main(MainTab.REELS))
                                                            "premium" -> navigateTo(AppDestination.Premium)
                                                            else -> navigateTo(AppDestination.Notifications)
                                                        }
                                                    },
                                                    onOpenHashtag = { tag ->
                                                        exploreInitialQuery = tag
                                                        navigateTo(AppDestination.Main(MainTab.EXPLORE))
                                                    },
                                                    onEngageComment = { post, action ->
                                                        viewModel.boostPostFromCommentEngagement(post, action)
                                                    },
                                                    aiCharacters = aiCharacters,
                                                    followedAiIds = remember(userAiStates) {
                                                        userAiStates.filterValues { it.followed }.keys
                                                    },
                                                    chatThreads = chatThreads,
                                                    groupChats = groupChats,
                                                    onOpenChat = { persona ->
                                                        viewModel.openChat(persona)
                                                        navigateTo(AppDestination.ChatRoom(persona.id))
                                                    },
                                                    onOpenGroupChat = { group ->
                                                        realtimeVm.openGroupChat(group.id)
                                                        navigateTo(AppDestination.GroupChatRoom(group.id))
                                                    },
                                                    onCreateGroupChat = { name, members ->
                                                        realtimeVm.createGroupChat(name, members) { gid ->
                                                            navigateTo(AppDestination.GroupChatRoom(gid))
                                                        }
                                                    },
                                                    onOpenCallHistory = { navigateTo(AppDestination.CallHistory) },
                                                    onTogglePinThread = { cid, pinned -> viewModel.togglePinThread(cid, pinned) },
                                                    onToggleArchiveThread = { cid, archived -> viewModel.toggleArchiveThread(cid, archived) },
                                                    pendingCollabs = collaborations,
                                                    pendingSponsorships = sponsorships,
                                                    onAcceptCollab = { viewModel.acceptCollaboration(it) },
                                                    onAcceptSponsorship = { viewModel.acceptSponsorship(it) },
                                                    onNegotiateSponsorship = { navigateTo(AppDestination.Dashboard) },
                                                    preservedState = preservedNavStates.homeFeed,
                                                    onPreservedStateChanged = { preservedNavStates.homeFeed = it },
                                                    dmPreservedState = preservedNavStates.dmInbox,
                                                    onDmPreservedStateChanged = { preservedNavStates.dmInbox = it },
                                                    onAcceptRequest = { persona ->
                                                        viewModel.acceptMessageRequest(persona.id)
                                                        viewModel.openChat(persona)
                                                        navigateTo(AppDestination.ChatRoom(persona.id))
                                                    },
                                                    onDeclineRequest = { contactId ->
                                                        viewModel.declineMessageRequest(contactId)
                                                    },
                                                    onOpenPromotedProfile = { promotedPid ->
                                                        viewModel.switchCreatorProfile(promotedPid)
                                                        navigateTo(AppDestination.Main(MainTab.PROFILE))
                                                    }
                                                )

                                                MainTab.EXPLORE -> ExploreScreen(
                                                    profile = profile,
                                                    posts = posts,
                                                    initialQuery = exploreInitialQuery,
                                                    autoFocusSearchNonce = exploreAutoFocusNonce,
                                                    liveSessions = liveSessions,
                                                    communities = communities,
                                                    aiCharacters = aiCharacters,
                                                    userAiStates = userAiStates,
                                                    publicProfiles = publicProfiles,
                                                    searchProfileResults = searchProfileResults,
                                                    isSearchingProfiles = isSearchingProfiles,
                                                    searchError = searchError,
                                                    collaborations = collaborations,
                                                    onSearchPublicProfiles = { q -> viewModel.searchPublicProfiles(q) },
                                                    onRetrySearch = { viewModel.retryPublicProfileSearch() },
                                                    onOpenPublicProfile = { rec ->
                                                        navigateTo(AppDestination.PublicProfile(rec))
                                                    },
                                                    onToggleFollowPublicProfile = { rec ->
                                                        viewModel.toggleFollowPublicProfile(rec)
                                                    },
                                                    onOpenAiCharacterProfile = { ch ->
                                                        navigateTo(AppDestination.AiCharacterProfile(ch.characterId))
                                                    },
                                                    onToggleFollowAiCharacter = { ch ->
                                                        viewModel.toggleFollowAiCharacter(ch)
                                                    },
                                                    onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                                    onToggleFollowPersona = { viewModel.toggleFollowPersona(it) },
                                                    onMessagePersona = { persona ->
                                                        viewModel.openChat(persona)
                                                        navigateTo(AppDestination.ChatRoom(persona.id))
                                                    },
                                                    onOpenGoLive = { navigateTo(AppDestination.GoLive) },
                                                    onOpenCommunity = { cid ->
                                                        viewModel.openCommunity(cid)
                                                        navigateTo(AppDestination.CommunityDetail(cid))
                                                    },
                                                    onOpenCommunitiesHub = { navigateTo(AppDestination.Communities) },
                                                    onOpenReels = { navigateTo(AppDestination.Main(MainTab.REELS)) },
                                                    onSaveRecentSearch = { viewModel.saveRecentSearch(it) },
                                                    onClearRecentSearches = { viewModel.clearRecentSearches() },
                                                    onUpdateDiscoveryPreferences = { creatorPref, tags, boostCelebs, boostNew ->
                                                        viewModel.updateDiscoveryPreferences(
                                                            creatorPreference = creatorPref,
                                                            priorityTags = tags,
                                                            prioritizeCelebrities = boostCelebs,
                                                            prioritizeNewCreators = boostNew
                                                        )
                                                    },
                                                    onOpenPremium = { navigateTo(AppDestination.Premium) },
                                                    preservedState = preservedNavStates.explore,
                                                    onPreservedStateChanged = { preservedNavStates.explore = it }
                                                )

                                                MainTab.CREATE -> CreateContentScreen(
                                                    initialTab = dest.createInitialTab,
                                                    profile = profile,
                                                    followers = followers,
                                                    activeSponsorships = sponsorships,
                                                    isPublishing = isPublishing,
                                                    postPublishState = postPublishState,
                                                    onResetPublishState = { viewModel.resetPostPublishState() },
                                                    onPublishPostPayload = { payload ->
                                                        viewModel.publishPost(
                                                            mediaType = payload.mediaType,
                                                            mediaKey = payload.mediaKey,
                                                            caption = payload.caption,
                                                            hashtagsRaw = payload.hashtagsRaw,
                                                            location = payload.location,
                                                            taggedUsers = payload.taggedUsers,
                                                            audioTrack = payload.audioTrack,
                                                            sponsoredDealId = payload.sponsoredDealId,
                                                            videoUrl = payload.videoUrl,
                                                            mediaKeys = payload.mediaKeys,
                                                            altText = payload.altText,
                                                            audience = payload.audience,
                                                            filterPreset = payload.filterPreset,
                                                            brightnessAdj = payload.brightnessAdj,
                                                            contrastAdj = payload.contrastAdj,
                                                            saturationAdj = payload.saturationAdj,
                                                            trimStartSec = payload.trimStartSec,
                                                            trimEndSec = payload.trimEndSec,
                                                            scheduledForEpochMs = payload.scheduledForEpochMs,
                                                            collaboratorHandle = payload.collaboratorHandle,
                                                            collaboratorDisplayName = payload.collaboratorDisplayName,
                                                            collaboratorAvatarHex = payload.collaboratorAvatarHex,
                                                            keepOriginalAudio = payload.keepOriginalAudio,
                                                            promotedProfileId = payload.promotedProfileId,
                                                            promotedProfileHandle = payload.promotedProfileHandle,
                                                            promotedProfileDisplayName = payload.promotedProfileDisplayName,
                                                            submissionNonce = payload.submissionNonce
                                                        )
                                                    },
                                                    onPublishStoryPayload = { payload ->
                                                        viewModel.publishStory(
                                                            mediaType = payload.mediaType,
                                                            mediaKey = payload.mediaKey,
                                                            overlayText = payload.overlayText,
                                                            sticker = payload.sticker,
                                                            musicTrack = payload.musicTrack,
                                                            videoUrl = payload.videoUrl,
                                                            mentions = payload.mentions,
                                                            location = payload.location,
                                                            pollQuestion = payload.pollQuestion,
                                                            pollOptions = payload.pollOptions,
                                                            questionPrompt = payload.questionPrompt,
                                                            countdownTitle = payload.countdownTitle,
                                                            countdownEpochMs = payload.countdownEpochMs,
                                                            countdownTimezone = payload.countdownTimezone,
                                                            linkUrl = payload.linkUrl,
                                                            audience = payload.audience,
                                                            keepOriginalAudio = payload.keepOriginalAudio,
                                                            canvasElementsJson = payload.canvasElementsJson,
                                                            promotedProfileId = payload.promotedProfileId,
                                                            promotedProfileHandle = payload.promotedProfileHandle,
                                                            promotedProfileDisplayName = payload.promotedProfileDisplayName
                                                        )
                                                    },
                                                    onUpdateCloseFriends = { ids -> viewModel.updateCloseFriends(ids) },
                                                    onOpenGoLive = { navigateTo(AppDestination.GoLive) },
                                                    onOpenPremium = { navigateTo(AppDestination.Premium) },
                                                    onClose = {
                                                        viewModel.resetPostPublishState()
                                                        navigateBack()
                                                    },
                                                    onOpenAccountSwitcher = { showAccountSwitcher = true },
                                                    onNavigateAfterPublish = {
                                                        navigateTo(AppDestination.Main(MainTab.HOME))
                                                    },
                                                    creatorProfiles = creatorProfiles
                                                )

                                                MainTab.REELS -> {
                                                    val reelsAccess = AdminSecurityEngine.resolveFeatureAccess(
                                                        globalAdminConfig, AppFeatureKey.REELS, currentUserId
                                                    )
                                                    if (!reelsAccess.isAllowed) {
                                                        FeatureUnavailableGateScreen(
                                                            featureTitle = AppFeatureKey.REELS.displayName,
                                                            stateLabel = reelsAccess.effectiveState.label,
                                                            message = reelsAccess.bannerMessage,
                                                            onBack = { navigateTo(AppDestination.Main(MainTab.HOME)) }
                                                        )
                                                    } else {
                                                        ReelsScreen(
                                                            profile = profile,
                                                            posts = posts,
                                                            likedDirectoryPosts = likedDirPosts,
                                                            savedDirectoryPosts = savedDirPosts,
                                                            onCreateReel = { navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 1)) },
                                                            onLikeOwnReel = { viewModel.toggleLikeOwnPost(it) },
                                                            onSaveOwnReel = { viewModel.toggleSaveOwnPost(it) },
                                                            onShareOwnReel = { viewModel.shareOwnPost(it) },
                                                            onCommentOwnReel = { post, txt -> viewModel.addCommentToOwnPost(post, txt) },
                                                            onRecordReelWatchStats = { post, secs, pct -> viewModel.recordReelWatchStats(post, secs, pct) },
                                                            onToggleLikeDirectory = { viewModel.toggleLikeDirectoryPost(it) },
                                                            onToggleSaveDirectory = { viewModel.toggleSaveDirectoryPost(it) },
                                                            onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                                            onReportContent = { id, reason -> viewModel.reportContent(id, reason) },
                                                            onSwitchToFeed = { navigateTo(AppDestination.Main(MainTab.HOME)) },
                                                            initialReelIndex = savedReelIndex,
                                                            onReelIndexChanged = { savedReelIndex = it },
                                                            onOpenOwnProfile = { navigateTo(AppDestination.Main(MainTab.PROFILE)) },
                                                            onPromoteOwnReel = { promoteTargetPost = it },
                                                            onNotInterested = { viewModel.markContentNotInterested(it) },
                                                            activePromotedPostIds = promotions.filter { it.status == "ACTIVE" }.map { it.contentId }.toSet(),
                                                            aiCharacters = aiCharacters
                                                        )
                                                    }
                                                }

                                                MainTab.PROFILE -> ProfileScreen(
                                                    profile = profile,
                                                    posts = posts,
                                                    stories = stories,
                                                    savedDirectoryPostIds = savedDirPosts,
                                                    onOpenFollowers = { tabIdx -> navigateTo(AppDestination.Followers(tabIdx)) },
                                                    onOpenEditProfile = { preview -> navigateTo(AppDestination.EditProfile(preview)) },
                                                    onOpenDashboard = { navigateTo(AppDestination.Dashboard) },
                                                    onOpenTasks = { navigateTo(AppDestination.Tasks) },
                                                    onOpenSettings = { navigateTo(AppDestination.Settings) },
                                                    onOpenPremium = { navigateTo(AppDestination.Premium) },
                                                    onOpenStory = { navigateTo(AppDestination.OwnStoryView(it.id)) },
                                                    onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                                    onDeletePost = { viewModel.deleteOwnPost(it) },
                                                    onOpenGoLive = { navigateTo(AppDestination.GoLive) },
                                                    onOpenWallet = { navigateTo(AppDestination.CoinWallet) },
                                                    onOpenVerification = { navigateTo(AppDestination.Verification) },
                                                    onOpenCommunity = { cid ->
                                                        viewModel.openCommunity(cid)
                                                        navigateTo(AppDestination.CommunityDetail(cid))
                                                    },
                                                    communities = communities,
                                                    onOpenCategoryTag = { tag ->
                                                        exploreInitialQuery = tag
                                                        navigateTo(AppDestination.Main(MainTab.EXPLORE))
                                                    },
                                                    onFlexMilestone = { title ->
                                                        viewModel.flexMilestonePlaque(title)
                                                    },
                                                    onPromotePost = { promoteTargetPost = it },
                                                    creatorProfiles = creatorProfiles,
                                                    onSwitchProfile = { profileId ->
                                                        viewModel.switchCreatorProfile(profileId)
                                                    },
                                                    onOpenManageProfiles = { navigateTo(AppDestination.ManageProfiles) },
                                                    onSwitchGoogleAccount = {
                                                        signOutWithCleanup(
                                                            credentialManager = credentialManager,
                                                            scope = scope,
                                                            onBeforeSignOut = { viewModel.deactivateFcmTokenNow(context) }
                                                        ) {
                                                            onSignedOutOrSwitchedAccount()
                                                        }
                                                    },
                                                    onOpenFrameStudio = { navigateTo(AppDestination.ProfileFrameStudio) }
                                                )
                                            }
                                        }

                                        AppDestination.DmInbox -> DirectMessagesInboxScreen(
                                            profile = profile,
                                            threads = chatThreads,
                                            groupChats = groupChats,
                                            onBack = { navigateBack() },
                                            onOpenChat = { persona ->
                                                viewModel.openChat(persona)
                                                navigateTo(AppDestination.ChatRoom(persona.id))
                                            },
                                            onOpenGroupChat = { group ->
                                                realtimeVm.openGroupChat(group.id)
                                                navigateTo(AppDestination.GroupChatRoom(group.id))
                                            },
                                            onCreateGroupChat = { name, members ->
                                                realtimeVm.createGroupChat(name, members) { gid ->
                                                    navigateTo(AppDestination.GroupChatRoom(gid))
                                                }
                                            },
                                            onOpenCallHistory = { navigateTo(AppDestination.CallHistory) },
                                            onTogglePin = { id, pin -> viewModel.togglePinThread(id, pin) },
                                            onToggleArchive = { id, arch -> viewModel.toggleArchiveThread(id, arch) },
                                            onOpenPremium = { navigateTo(AppDestination.Premium) },
                                            pendingCollabs = collaborations,
                                            pendingSponsorships = sponsorships,
                                            onAcceptCollab = { viewModel.acceptCollaboration(it) },
                                            onAcceptSponsorship = { viewModel.acceptSponsorship(it) },
                                            onNegotiateSponsorship = { viewModel.negotiateSponsorshipDeal(it) },
                                            onAcceptRequest = { persona ->
                                                viewModel.acceptMessageRequest(persona.id)
                                                viewModel.openChat(persona)
                                                navigateTo(AppDestination.ChatRoom(persona.id))
                                            },
                                            onDeclineRequest = { contactId ->
                                                viewModel.declineMessageRequest(contactId)
                                            },
                                            onBlockContact = { contactId, handle ->
                                                viewModel.toggleBlockAccount(contactId, handle)
                                            },
                                            preservedState = preservedNavStates.dmInbox,
                                            onPreservedStateChanged = { preservedNavStates.dmInbox = it }
                                        )

                                        is AppDestination.ChatRoom -> {
                                            val aiChatAccess = AdminSecurityEngine.resolveFeatureAccess(
                                                globalAdminConfig, AppFeatureKey.AI_CHAT, currentUserId
                                            )
                                            if (!aiChatAccess.isAllowed) {
                                                FeatureUnavailableGateScreen(
                                                    featureTitle = AppFeatureKey.AI_CHAT.displayName,
                                                    stateLabel = aiChatAccess.effectiveState.label,
                                                    message = aiChatAccess.bannerMessage,
                                                    onBack = { navigateBack() }
                                                )
                                            } else {
                                                val persona = aiCharacters
                                                    .firstOrNull { it.characterId == dest.personaId }
                                                    ?.toDirectoryPersona()
                                                    ?: CelebrityCatalog.findById(dest.personaId)
                                                    ?: CelebrityCatalog.DIRECTORY.first()
                                                LaunchedEffect(persona.id) {
                                                    viewModel.syncActiveContact(persona)
                                                }
                                                val thread = chatThreads.firstOrNull { it.contactId == persona.id }
                                                DirectMessageRoomScreen(
                                                    persona = persona,
                                                    thread = thread,
                                                    messages = activeMessages,
                                                    aiState = aiChatState,
                                                    onBack = { navigateBack() },
                                                    onSendMessage = { msg, type, mediaUri, replyTo, voiceDurationSec ->
                                                        viewModel.sendAiMessage(
                                                            persona = persona,
                                                            rawMessage = msg,
                                                            messageType = type,
                                                            mediaUri = mediaUri,
                                                            replyToText = replyTo,
                                                            voiceDurationSec = voiceDurationSec
                                                        )
                                                    },
                                                    onRetryFailed = { msg -> viewModel.sendAiMessage(persona, msg, isRetry = true) },
                                                    onReactMessage = { msgId, emoji -> viewModel.reactToMessage(persona.id, msgId, emoji) },
                                                    onEditMessage = { msgId, newText -> viewModel.editChatMessage(persona.id, msgId, newText) },
                                                    onDeleteMessage = { msgId -> viewModel.deleteChatMessage(persona.id, msgId) },
                                                    onStartVoiceCall = { realtimeVm.startOutgoingCall(persona, "VOICE") },
                                                    onStartVideoCall = { realtimeVm.startOutgoingCall(persona, "VIDEO") },
                                                    onForwardMessageTo = { targetPersona, fwdText ->
                                                        viewModel.openChat(targetPersona)
                                                        viewModel.sendAiMessage(
                                                            persona = targetPersona,
                                                            rawMessage = "Forwarded: $fwdText"
                                                        )
                                                        navigateTo(AppDestination.ChatRoom(targetPersona.id))
                                                    },
                                                    onSubmitModerationAppeal = { blockedThread, explanation ->
                                                        viewModel.submitModerationAppeal(blockedThread, explanation)
                                                    },
                                                    onAcceptRequest = {
                                                        viewModel.acceptMessageRequest(persona.id)
                                                    },
                                                    onDeclineRequest = {
                                                        viewModel.declineMessageRequest(persona.id)
                                                        navigateBack()
                                                    },
                                                    onBlockContact = {
                                                        viewModel.toggleBlockAccount(persona.id, persona.handle)
                                                        navigateBack()
                                                    }
                                                )
                                            }
                                        }

                                        is AppDestination.GroupChatRoom -> {
                                            val groupsAccess = AdminSecurityEngine.resolveFeatureAccess(
                                                globalAdminConfig, AppFeatureKey.GROUPS, currentUserId
                                            )
                                            if (!groupsAccess.isAllowed) {
                                                FeatureUnavailableGateScreen(
                                                    featureTitle = AppFeatureKey.GROUPS.displayName,
                                                    stateLabel = groupsAccess.effectiveState.label,
                                                    message = groupsAccess.bannerMessage,
                                                    onBack = { navigateBack() }
                                                )
                                            } else {
                                                val group = groupChats.firstOrNull { it.id == dest.groupId }
                                                if (group == null) {
                                                    LaunchedEffect(dest.groupId) { navigateBack() }
                                                } else {
                                                    GroupChatRoomScreen(
                                                        group = group,
                                                        messages = activeGroupMessages,
                                                        aiState = activeGroupAiState,
                                                        onBack = { navigateBack() },
                                                        onSendGroupMessage = { txt, type, mediaUri, voiceDur ->
                                                            realtimeVm.sendGroupMessage(
                                                                group = group,
                                                                profile = profile,
                                                                text = txt,
                                                                messageType = type,
                                                                mediaUri = mediaUri,
                                                                voiceDurationSec = voiceDur
                                                            )
                                                        },
                                                        onRetryAiReply = { failedPrompt ->
                                                            realtimeVm.sendGroupMessage(
                                                                group = group,
                                                                profile = profile,
                                                                text = failedPrompt,
                                                                isRetry = true
                                                            )
                                                        },
                                                        onAddMember = { member -> realtimeVm.addMemberToGroup(group, member) },
                                                        onRemoveMember = { memberId -> realtimeVm.removeMemberFromGroup(group, memberId) }
                                                    )
                                                }
                                            }
                                        }

                                        AppDestination.GoLive -> {
                                            val liveAccess = AdminSecurityEngine.resolveFeatureAccess(
                                                globalAdminConfig, AppFeatureKey.LIVE_STREAMING, currentUserId
                                            )
                                            if (!liveAccess.isAllowed) {
                                                FeatureUnavailableGateScreen(
                                                    featureTitle = AppFeatureKey.LIVE_STREAMING.displayName,
                                                    stateLabel = liveAccess.effectiveState.label,
                                                    message = liveAccess.bannerMessage,
                                                    onBack = { navigateBack() }
                                                )
                                            } else {
                                                GoLiveScreen(
                                                    profile = profile,
                                                    liveState = activeLive,
                                                    liveChat = activeLiveChat,
                                                    communities = communities,
                                                    liveSessions = liveSessions,
                                                    onBack = { navigateBack() },
                                                    onStartLive = { title, cat, aud, cover, camOn, micOn, frontCam, commId, commName, commMembers, goalLabel, goalTarget ->
                                                        realtimeVm.startLiveStream(
                                                            profile = profile,
                                                            title = title,
                                                            category = cat,
                                                            audience = aud,
                                                            coverMediaKey = cover,
                                                            cameraEnabled = camOn,
                                                            micEnabled = micOn,
                                                            useFrontCamera = frontCam,
                                                            adminViewerCap = globalAdminConfig.defaultLiveViewerCap,
                                                            adminGrowthScaleFactor = globalAdminConfig.liveGrowthScaleFactor,
                                                            linkedCommunityId = commId,
                                                            linkedCommunityName = commName,
                                                            linkedCommunityMembers = commMembers,
                                                            initialGoalLabel = goalLabel,
                                                            initialGoalTarget = goalTarget
                                                        )
                                                    },
                                                    onToggleCamera = { realtimeVm.toggleLiveCamera() },
                                                    onToggleMic = { realtimeVm.toggleLiveMic() },
                                                    onFlipCamera = { realtimeVm.flipLiveCamera() },
                                                    onToggleSlowChat = { realtimeVm.toggleSlowChatMode() },
                                                    onSendComment = { text -> realtimeVm.sendLiveComment(profile, text) },
                                                    onQuickReaction = { reaction -> realtimeVm.sendLiveQuickReaction(reaction) },
                                                    onInviteGuest = { guest -> realtimeVm.inviteGuestToLive(guest) },
                                                    onRemoveGuest = { guestId -> realtimeVm.removeGuestFromLive(guestId) },
                                                    onMuteViewer = { handle -> realtimeVm.muteLiveViewer(handle) },
                                                    onPinComment = { text -> realtimeVm.pinLiveComment(text) },
                                                    onClearPinnedComment = { realtimeVm.clearPinnedLiveComment() },
                                                    onSetLiveGoal = { lbl, tgt -> realtimeVm.setLiveGoal(lbl, tgt) },
                                                    onStartLivePoll = { q, opts -> realtimeVm.startLivePoll(q, opts) },
                                                    onVoteLivePoll = { idx -> realtimeVm.voteLivePoll(idx) },
                                                    onCloseLivePoll = { realtimeVm.closeLivePoll() },
                                                    onEndLive = {
                                                        realtimeVm.endLiveStream { summary ->
                                                            viewModel.settleLiveStreamRewards(
                                                                settlementKey = summary.settlementKey,
                                                                streamTitle = summary.title,
                                                                newFollowersGained = summary.newFollowersGained,
                                                                newCommunityMembersGained = summary.newCommunityMembersGained,
                                                                linkedCommunityId = summary.linkedCommunityId,
                                                                confirmedCoins = summary.confirmedRevenueCoins
                                                            )
                                                        }
                                                    },
                                                    onDismissSummary = { realtimeVm.dismissPostLiveSummary() }
                                                )
                                            }
                                        }

                                        AppDestination.CallHistory -> {
                                            val videoAccess = AdminSecurityEngine.resolveFeatureAccess(
                                                globalAdminConfig, AppFeatureKey.VIDEO_CALLING, currentUserId
                                            )
                                            val voiceAccess = AdminSecurityEngine.resolveFeatureAccess(
                                                globalAdminConfig, AppFeatureKey.VOICE_CALLING, currentUserId
                                            )
                                            if (!videoAccess.isAllowed && !voiceAccess.isAllowed) {
                                                FeatureUnavailableGateScreen(
                                                    featureTitle = "Voice & Video Calling",
                                                    stateLabel = videoAccess.effectiveState.label,
                                                    message = videoAccess.bannerMessage,
                                                    onBack = { navigateBack() }
                                                )
                                            } else {
                                                CallHistoryScreen(
                                                    calls = callHistory,
                                                    onStartCall = { peer, callType ->
                                                        realtimeVm.startOutgoingCall(peer, callType)
                                                    },
                                                    onSimulateIncomingCall = { peer, callType ->
                                                        realtimeVm.simulateIncomingCall(peer, callType)
                                                    },
                                                    onBack = { navigateBack() }
                                                )
                                            }
                                        }

                                        AppDestination.Notifications -> NotificationsScreen(
                                            notifications = notifications,
                                            onBack = { navigateBack() },
                                            onMarkRead = { viewModel.markNotificationsRead() },
                                            onOpenNotificationSettings = { navigateTo(AppDestination.NotificationSettings) },
                                            onOpenNotificationTarget = { notif ->
                                                if (notif.id.isNotBlank()) {
                                                    viewModel.markNotificationOpened(notif.id)
                                                }
                                                val destStr = notif.deepLinkDestination.ifBlank {
                                                    when (notif.type.uppercase()) {
                                                        "DM", "CELEB", "AI_DM" -> if (notif.relatedConversationId.isNotBlank()) "chat:${notif.relatedConversationId}" else "dm_inbox"
                                                        "CALL" -> "call_history"
                                                        "LIVE" -> "live"
                                                        "COLLAB" -> "collaborations"
                                                        "BRAND", "MILESTONE" -> "dashboard"
                                                        "PROMOTION" -> "wallet"
                                                        "COMMUNITY" -> "communities"
                                                        "REEL", "VIRAL" -> "reels"
                                                        "FOLLOW" -> "followers"
                                                        else -> "home"
                                                    }
                                                }
                                                handleDeepLink(destStr)
                                            }
                                        )

                                        AppDestination.NotificationSettings -> NotificationSettingsScreen(
                                            preferences = notificationPrefs,
                                            onBack = { navigateBack() },
                                            onUpdatePreferences = { viewModel.updateNotificationPreferences(it) },
                                            onSendTestNotification = { viewModel.sendTestNotification(context) }
                                        )

                                        AppDestination.Collaborations -> CollaborationsAndEventsScreen(
                                            profile = profile,
                                            collaborations = collaborations,
                                            onBack = { navigateBack() },
                                            onScoutNewInvites = { viewModel.scoutCollaborationInvites() },
                                            onAcceptCollab = { viewModel.acceptCollaboration(it) },
                                            onNegotiateCollab = { viewModel.negotiateCollaboration(it) },
                                            onRejectCollab = { viewModel.rejectCollaboration(it) },
                                            onCompleteCollab = { viewModel.completeCollaboration(it) },
                                            onOpenPartnerChat = { persona ->
                                                viewModel.openChat(persona)
                                                navigateTo(AppDestination.ChatRoom(persona.id))
                                            }
                                        )

                                        AppDestination.Dashboard -> CreatorDashboardScreen(
                                            profile = profile,
                                            posts = posts,
                                            sponsorships = sponsorships,
                                            chatThreads = chatThreads,
                                            promotions = promotions,
                                            onBack = { navigateBack() },
                                            onAcceptDeal = { viewModel.acceptSponsorship(it) },
                                            onDeclineDeal = { viewModel.declineSponsorship(it) },
                                            onRefreshOffers = { viewModel.refreshBrandOffers() },
                                            onOpenChat = { persona ->
                                                viewModel.openChat(persona)
                                                navigateTo(AppDestination.ChatRoom(persona.id))
                                            },
                                            onOpenCollaborations = { navigateTo(AppDestination.Collaborations) },
                                            onOpenWallet = { navigateTo(AppDestination.CoinWallet) },
                                            onOpenVerification = { navigateTo(AppDestination.Verification) },
                                            onPromotePost = { promoteTargetPost = it },
                                            communities = communities,
                                            onExploreTrend = { trendQuery ->
                                                exploreInitialQuery = trendQuery
                                                navigateTo(AppDestination.Main(MainTab.EXPLORE))
                                            },
                                            liveSessions = liveSessions,
                                            claimedEcosystemMissionIds = claimedEcosystemMissionIds,
                                            onClaimEcosystemMission = { viewModel.claimEcosystemMission(it) },
                                            onOpenGoLive = { navigateTo(AppDestination.GoLive) },
                                            onFlexMilestone = { title -> viewModel.flexMilestonePlaque(title) }
                                        )

                                        AppDestination.Tasks -> TasksAndRewardsScreen(
                                            profile = profile,
                                            transactions = transactions,
                                            progressProvider = { taskId -> viewModel.calculateTaskProgress(taskId, profile) },
                                            onBack = { navigateBack() },
                                            onClaimDailyLogin = { viewModel.claimDailyLogin() },
                                            onClaimTask = { viewModel.claimChallengeReward(it) }
                                        )

                                        AppDestination.Settings -> SettingsAndSandboxScreen(
                                            profile = profile,
                                            userEmail = userEmail,
                                            billingState = billingState,
                                            isDeletingAccount = isDeletingAccount,
                                            chatThreads = chatThreads,
                                            moderationAppeals = moderationAppeals,
                                            profileSlotCount = creatorProfiles.size.coerceAtLeast(1),
                                            isAdminSessionActive = isAdminSessionActive,
                                            isAdminBusy = isAdminBusy,
                                            settingsSectionOrder = globalAdminConfig.settingsSectionOrder,
                                            selectedThemeMode = selectedThemeMode,
                                            onSelectThemeMode = { mode ->
                                                onSelectThemeMode(mode)
                                                viewModel.toggleDarkMode(mode.isDark)
                                            },
                                            onBack = { navigateBack() },
                                            onToggleDarkMode = { viewModel.toggleDarkMode(it) },
                                            onOpenPremium = { navigateTo(AppDestination.Premium) },
                                            onOpenSandbox = { navigateTo(AppDestination.Sandbox) },
                                            onOpenManageProfiles = { navigateTo(AppDestination.ManageProfiles) },
                                            onOpenAdminDashboard = { navigateTo(AppDestination.AdminDashboard) },
                                            onVerifyAdminAccess = { credential, onApproved, onError ->
                                                adminVm.verifyAdminCredential(credential, onApproved, onError)
                                            },
                                            onOpenNotificationSettings = { navigateTo(AppDestination.NotificationSettings) },
                                            onLaunchSandboxPurchase = {
                                                if (activity != null) {
                                                    billingManager.launchSandboxMonthlySubscription(activity)
                                                }
                                            },
                                            onRestorePurchases = { billingManager.restoreSubscriptions(silent = false) },
                                            onUnblockAccount = { id, handle -> viewModel.toggleBlockAccount(id, handle) },
                                            onSubmitSecretCode = { code, onErr -> viewModel.submitSandboxSecretCode(code, onErr) },
                                            onConfirmFollowerGenerator = { req -> viewModel.purchaseSandboxFollowers(req) },
                                            onSetWorldSpeedMultiplier = { mult -> viewModel.setWorldSpeedMultiplier(mult, isAdminAuthorized = isAdminSessionActive) },
                                            onFastForwardWorldHours = { hrs -> viewModel.fastForwardWorldHours(hrs, isAdminAuthorized = isAdminSessionActive) },
                                            onUpdateLiveAndStorySettings = { cap, topCount ->
                                                viewModel.updateLiveAndStorySettings(cap, topCount)
                                            },
                                            lastBackupEpochMs = lastBackupEpochMs,
                                            onBackupNow = { viewModel.backupNow(context, themeModeId = selectedThemeMode.id) },
                                            onImportBackupFile = {
                                                openBackupFileLauncher.launch(arrayOf("application/json", "application/octet-stream", "*/*"))
                                            },
                                            onSelectBackupFolder = {
                                                openBackupFolderLauncher.launch(null)
                                            },
                                            onOpenVerification = {
                                                navigateTo(AppDestination.Verification)
                                            },
                                            motionSettings = motionSettings,
                                            onUpdateMotionSettings = onUpdateMotionSettings,
                                            onOpenFrameStudio = {
                                                navigateTo(AppDestination.ProfileFrameStudio)
                                            },
                                            onSwitchGoogleAccount = {
                                                signOutWithCleanup(
                                                    credentialManager = credentialManager,
                                                    scope = scope,
                                                    onBeforeSignOut = { viewModel.deactivateFcmTokenNow(context) }
                                                ) {
                                                    onSignedOutOrSwitchedAccount()
                                                }
                                            },
                                            onSignOut = {
                                                signOutWithCleanup(
                                                    credentialManager = credentialManager,
                                                    scope = scope,
                                                    onBeforeSignOut = { viewModel.deactivateFcmTokenNow(context) }
                                                ) {
                                                    onSignedOutOrSwitchedAccount()
                                                }
                                            },
                                            onDeleteActiveProfileOnly = {
                                                val activeId = profile.activeProfileId.ifBlank { "primary" }
                                                viewModel.deleteSingleCreatorProfile(activeId)
                                            },
                                            accountDeletionState = accountDeletionState,
                                            onCreatePreDeletionBackup = { onResult ->
                                                scope.launch {
                                                    val res = viewModel.createPreDeletionBackup(
                                                        context = context,
                                                        themeModeId = selectedThemeMode.id
                                                    )
                                                    onResult(res.isSuccess)
                                                }
                                            },
                                            onDismissAccountDeletionError = {
                                                viewModel.dismissAccountDeletionError()
                                            },
                                            pendingAdminInvitation = ownAdminTeamAssignment?.takeIf {
                                                it.active && it.status.equals("INVITED", ignoreCase = true)
                                            },
                                            onAcceptAdminInvitation = {
                                                adminVm.acceptPendingInvitation()
                                            },
                                            onConfirmAccountDeletion = { backupCreated ->
                                                scope.launch {
                                                    val reauthResult = reauthenticateCurrentGoogleUser(context, credentialManager)
                                                    if (reauthResult.isFailure) {
                                                        snackbarHostState.showSnackbar(
                                                            reauthResult.exceptionOrNull()?.message
                                                                ?: "Google reauthentication is required before deleting your account."
                                                        )
                                                        return@launch
                                                    }
                                                    viewModel.deleteAccountAndData(
                                                        localFilesDir = context.filesDir,
                                                        backupCreated = backupCreated
                                                    ) {
                                                        signOutWithCleanup(credentialManager, scope) {
                                                            onRestartGameAfterSurrender()
                                                        }
                                                    }
                                                }
                                            },
                                            onDeleteAccount = {
                                                scope.launch {
                                                    val reauthResult = reauthenticateCurrentGoogleUser(context, credentialManager)
                                                    if (reauthResult.isFailure) {
                                                        snackbarHostState.showSnackbar(
                                                            reauthResult.exceptionOrNull()?.message
                                                                ?: "Google reauthentication is required before deleting your account."
                                                        )
                                                        return@launch
                                                    }
                                                    viewModel.deleteAccountAndData(
                                                        localFilesDir = context.filesDir,
                                                        backupCreated = false
                                                    ) {
                                                        signOutWithCleanup(credentialManager, scope) {
                                                            onRestartGameAfterSurrender()
                                                        }
                                                    }
                                                }
                                            }
                                        )

                                        AppDestination.ManageProfiles -> ManageProfilesScreen(
                                            activeProfile = profile,
                                            profiles = creatorProfiles,
                                            onBack = { navigateBack() },
                                            onCreateProfile = { name, handle, bio, category, switchImmediately ->
                                                viewModel.createCreatorProfile(name, handle, bio, category, switchImmediately)
                                            },
                                            onSwitchProfile = { profileId ->
                                                viewModel.switchCreatorProfile(profileId)
                                            },
                                            onDeleteProfile = { profileId, confirmUsername ->
                                                viewModel.deleteSingleCreatorProfile(profileId, confirmUsername)
                                            },
                                            onOpenUpgrade = { navigateTo(AppDestination.Premium) },
                                            locallyHiddenIds = locallyHiddenProfileIds,
                                            deletionState = identityDeletionState,
                                            onHideIdentityLocally = { viewModel.hideIdentityLocally(it) },
                                            onRestoreHiddenIdentity = { viewModel.restoreHiddenIdentity(it) },
                                            onClearDeletionError = { viewModel.clearIdentityDeletionError() },
                                            onCreateCelebrityProfile = { persona ->
                                                viewModel.createCelebrityProfile(persona)
                                            },
                                            globalConfig = globalAdminConfig,
                                            onPromoteProfile = { slot, plan, customCost, onDone ->
                                                viewModel.launchProfilePromotion(slot, plan, customCost, onDone)
                                            }
                                        )

                                        AppDestination.AdminDashboard -> AdminDashboardDestinationHost(
                                            adminVm = adminVm,
                                            snackbarHostState = snackbarHostState,
                                            onBack = { navigateBack() }
                                        )

                                        AppDestination.Verification -> com.example.ui.screens.VerificationApplicationScreen(
                                            profile = profile,
                                            applications = verificationApplications,
                                            isSubmitting = isSubmittingVerification,
                                            publishedPostCount = posts.size,
                                            onBack = { navigateBack() },
                                            onSubmitApplication = { knownAs, proof ->
                                                viewModel.submitVerificationApplication(knownAs, proof)
                                            }
                                        )

                                        AppDestination.CoinWallet -> CoinWalletAndPromotionsScreen(
                                            profile = profile,
                                            walletSummary = walletSummary,
                                            transactions = transactions,
                                            promotions = promotions,
                                            ownPosts = posts,
                                            onBack = { navigateBack() },
                                            onOpenTasks = { navigateTo(AppDestination.Tasks) },
                                            onOpenPromotePicker = { promoteTargetPost = it },
                                            availableProfiles = creatorProfiles,
                                            onSwitchProfile = { profileId -> viewModel.switchCreatorProfile(profileId) },
                                            ownStories = stories,
                                            onOpenPromoteStory = { story ->
                                                promoteTargetPost = CreatorPost(
                                                    id = story.id,
                                                    userId = story.userId,
                                                    profileId = story.profileId.ifBlank { profile.activeProfileId.ifBlank { "primary" } },
                                                    mediaType = "STORY",
                                                    mediaKey = story.mediaKey,
                                                    caption = story.overlayText.ifBlank { "Story Promotion" },
                                                    promotedCommunityId = story.promotedCommunityId,
                                                    promotedCommunityName = story.promotedCommunityName
                                                )
                                            },
                                            ownedCommunities = communities.filter { it.ownerUserId == profile.userId },
                                            onShareCommunityPromo = { comm, format ->
                                                viewModel.shareCommunityToFeed(comm, format)
                                            },
                                            onLaunchCommunityAd = { comm, plan ->
                                                viewModel.launchCommunityAdCampaign(comm, plan)
                                            },
                                            globalConfig = globalAdminConfig,
                                            onPromoteProfile = { slot, plan, customCost, onDone ->
                                                viewModel.launchProfilePromotion(slot, plan, customCost, onDone)
                                            }
                                        )

                                        AppDestination.Communities -> CommunitiesHubScreen(
                                            profile = profile,
                                            communities = communities,
                                            onBack = { navigateBack() },
                                            onOpenCommunity = { cid ->
                                                viewModel.openCommunity(cid)
                                                navigateTo(AppDestination.CommunityDetail(cid))
                                            },
                                            onToggleJoin = { viewModel.toggleJoinCommunity(it) },
                                            onCreateCommunity = { name, desc, cat, cover, isPriv, rules ->
                                                viewModel.createCommunity(name, desc, cat, cover, isPriv, rules) { cid ->
                                                    viewModel.openCommunity(cid)
                                                    navigateTo(AppDestination.CommunityDetail(cid))
                                                }
                                            },
                                            preservedState = preservedNavStates.communitiesHub,
                                            onPreservedStateChanged = { preservedNavStates.communitiesHub = it }
                                        )

                                        is AppDestination.CommunityDetail -> {
                                            LaunchedEffect(dest.communityId) {
                                                viewModel.openCommunity(dest.communityId)
                                            }
                                            val community = communities.firstOrNull { it.id == dest.communityId }
                                                ?: activeCommunity?.takeIf { it.id == dest.communityId }
                                            if (community == null) {
                                                Box(
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Column(
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        CircularProgressIndicator()
                                                        TextButton(onClick = { navigateBack() }) {
                                                            Text("Go Back")
                                                        }
                                                    }
                                                }
                                            } else {
                                                CommunityDetailScreen(
                                                    community = community,
                                                    posts = activeCommunityPosts,
                                                    profile = profile,
                                                    allCommunities = communities,
                                                    promotions = promotions,
                                                    onBack = { navigateBack() },
                                                    onToggleJoin = { viewModel.toggleJoinCommunity(community) },
                                                    onPublishPost = { type, text, media, pollQ, pollOpts, evTitle, evDate, pollHours ->
                                                        viewModel.publishCommunityPost(
                                                            communityId = community.id,
                                                            postType = type,
                                                            text = text,
                                                            mediaKey = media,
                                                            pollQuestion = pollQ,
                                                            pollOptions = pollOpts,
                                                            eventTitle = evTitle,
                                                            eventDateLabel = evDate,
                                                            pollDurationHours = pollHours
                                                        )
                                                    },
                                                    onToggleLike = { postId, liked ->
                                                        viewModel.toggleLikeCommunityPost(community.id, postId, liked)
                                                    },
                                                    onAddComment = { postId, txt ->
                                                        viewModel.commentOnCommunityPost(community.id, postId, txt)
                                                    },
                                                    onVotePoll = { post, idx ->
                                                        viewModel.voteCommunityPoll(community.id, post, idx)
                                                    },
                                                    onReportOrHidePost = { postId, hide ->
                                                        viewModel.reportOrHideCommunityPost(community.id, postId, hide)
                                                    },
                                                    onSetBioCommunity = { comm ->
                                                        viewModel.setBioCommunity(comm)
                                                    },
                                                    onShareCommunity = { comm, format ->
                                                        viewModel.shareCommunityToFeed(comm, format)
                                                    },
                                                    onUpdateCommunity = { cid, name, desc, rules, priv ->
                                                        viewModel.updateCommunityDetails(cid, name, desc, rules, priv)
                                                    },
                                                    onDeleteCommunity = { cid ->
                                                        viewModel.deleteCommunity(cid) { navigateBack() }
                                                    },
                                                    onOpenPromotions = { navigateTo(AppDestination.CoinWallet) },
                                                    onLaunchCommunityAd = { comm, plan ->
                                                        viewModel.launchCommunityAdCampaign(comm, plan)
                                                    },
                                                    onRespondJoinRequest = { requesterKey, approve ->
                                                        viewModel.respondToCommunityJoinRequest(community.id, requesterKey, approve)
                                                    },
                                                    onClaimReward = { rewardId, isMission, title, coins, rep ->
                                                        viewModel.claimCommunityReward(community.id, rewardId, isMission, title, coins, rep)
                                                    },
                                                    onOpenCommunity = { cid ->
                                                        viewModel.openCommunity(cid)
                                                        navigateTo(AppDestination.CommunityDetail(cid))
                                                    },
                                                    chatMessages = activeCommunityChat,
                                                    selectedChannel = selectedCommunityChannel,
                                                    onSelectChannel = { viewModel.selectCommunityChannel(it) },
                                                    onSendChatMessage = { ch, txt, rHandle, rSnippet ->
                                                        viewModel.sendCommunityChatMessage(community.id, ch, txt, rHandle, rSnippet)
                                                    },
                                                    onReactChat = { msgId, emoji ->
                                                        viewModel.reactToCommunityChat(community.id, msgId, emoji)
                                                    },
                                                    onTogglePinChat = { msgId, pinned ->
                                                        viewModel.togglePinCommunityChat(community.id, msgId, pinned)
                                                    },
                                                    onUpdateChannels = { updated ->
                                                        viewModel.updateCommunityChannels(community.id, updated)
                                                    },
                                                    onClaimEventReward = { evId, evTitle ->
                                                        viewModel.claimCommunityEventReward(community.id, evId, evTitle)
                                                    },
                                                    onPublishPost50 = { type, text, media, pollQ, pollOpts, evTitle, evDate, pollHours, chName, evType, evDurMin, evCoins, evRules, multiChoice ->
                                                        viewModel.publishCommunityPost(
                                                            communityId = community.id,
                                                            postType = type,
                                                            text = text,
                                                            mediaKey = media,
                                                            pollQuestion = pollQ,
                                                            pollOptions = pollOpts,
                                                            eventTitle = evTitle,
                                                            eventDateLabel = evDate,
                                                            pollDurationHours = pollHours,
                                                            channelName = chName,
                                                            eventType = evType,
                                                            eventDurationMinutes = evDurMin,
                                                            eventRewardCoins = evCoins,
                                                            eventRules = evRules,
                                                            allowMultipleChoice = multiChoice
                                                        )
                                                    }
                                                )
                                            }
                                        }

                                        AppDestination.Sandbox -> SandboxMembershipScreen(
                                            profile = profile,
                                            formattedSandboxPrice = billingState.sandboxFormattedPrice,
                                            isPlayStoreConnected = billingState.isPlayConnected,
                                            isGeneratingFollowers = isGeneratingSandboxFollowers,
                                            onNavigateBack = { navigateBack() },
                                            onSubscribeSandbox = {
                                                if (activity != null) {
                                                    billingManager.launchSandboxMonthlySubscription(activity)
                                                }
                                            },
                                            onRestorePurchases = { billingManager.restoreSubscriptions(silent = false) },
                                            onRedeemAccessCode = { code ->
                                                viewModel.submitSandboxSecretCode(code) { }
                                            },
                                            onGenerateSandboxFollowers = { amount ->
                                                viewModel.purchaseSandboxFollowers(amount)
                                            }
                                        )

                                        AppDestination.Premium -> PremiumMembershipScreen(
                                            profile = profile,
                                            billingState = billingState,
                                            onBack = { navigateBack() },
                                            onLaunchTierSubscription = { tier ->
                                                if (activity != null) {
                                                    billingManager.launchTierMonthlySubscription(activity, tier)
                                                }
                                            },
                                            onRestoreSubscription = { billingManager.restoreSubscriptions(silent = false) },
                                            onRedeemAccessCode = { code, onErr ->
                                                viewModel.redeemPremiumAccessCode(code, onErr)
                                            },
                                            onOpenFrameStudio = { navigateTo(AppDestination.ProfileFrameStudio) }
                                        )

                                        AppDestination.ProfileFrameStudio -> ProfileFrameStudioScreen(
                                            profile = profile,
                                            isEquipping = isEquippingFrame,
                                            equipError = frameEquipError,
                                            onDismissError = { viewModel.clearFrameEquipError() },
                                            onBack = { navigateBack() },
                                            onEquipFrame = { frameId, customColorHex, speed, intensity ->
                                                viewModel.equipProfileFrame(
                                                    frameId = frameId,
                                                    customColorHex = customColorHex,
                                                    animationSpeed = speed,
                                                    animationIntensity = intensity
                                                )
                                            },
                                            onRemoveFrame = { viewModel.removeProfileFrame() },
                                            onOpenUpgrade = { navigateTo(AppDestination.Premium) }
                                        )

                                        is AppDestination.Followers -> FollowersAndFollowingScreen(
                                            initialTab = dest.initialTab,
                                            profile = profile,
                                            persistedFollowers = followers,
                                            followedAiCharacters = aiCharacters.filter { ch ->
                                                userAiStates[ch.characterId]?.followed == true
                                            },
                                            onOpenAiCharacterProfile = { ch ->
                                                navigateTo(AppDestination.AiCharacterProfile(ch.characterId))
                                            },
                                            onToggleFollowAiCharacter = { ch ->
                                                viewModel.toggleFollowAiCharacter(ch)
                                            },
                                            onBack = { navigateBack() },
                                            onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                            onToggleFollowPersona = { viewModel.toggleFollowPersona(it) }
                                        )

                                        is AppDestination.PublicProfile -> {
                                            val rec = dest.record
                                            val followKey = "pub_${rec.ownerUserId}_${rec.profileId}"
                                            val isFollowingCreator = followKey in profile.followingIds || rec.profileId in profile.followingIds
                                            val isOwn = rec.ownerUserId == profile.userId &&
                                                rec.profileId == profile.activeProfileId.ifBlank { "primary" }
                                            com.example.ui.screens.PublicProfileScreen(
                                                record = rec,
                                                isFollowing = isFollowingCreator,
                                                isOwnProfile = isOwn,
                                                onBack = { navigateBack() },
                                                onToggleFollow = { viewModel.toggleFollowPublicProfile(rec) },
                                                onOpenCommunity = { cid ->
                                                    viewModel.openCommunity(cid)
                                                    navigateTo(AppDestination.CommunityDetail(cid))
                                                }
                                            )
                                        }

                                        is AppDestination.PersonaProfile -> {
                                            val persona = CelebrityCatalog.findById(dest.personaId)
                                                ?: CelebrityCatalog.DIRECTORY.first()
                                            PersonaProfileScreen(
                                                persona = persona,
                                                playerProfile = profile,
                                                onBack = { navigateBack() },
                                                onToggleFollow = { viewModel.toggleFollowPersona(persona) },
                                                onSendDm = {
                                                    viewModel.openChat(persona)
                                                    navigateTo(AppDestination.ChatRoom(persona.id))
                                                },
                                                onOpenStory = { navigateTo(AppDestination.PersonaStoryView(persona)) },
                                                onStartVoiceCall = { realtimeVm.startOutgoingCall(persona, "VOICE") },
                                                onStartVideoCall = { realtimeVm.startOutgoingCall(persona, "VIDEO") },
                                                onBlockAccount = { id, handle -> viewModel.toggleBlockAccount(id, handle) },
                                                onReportAccount = { id, reason -> viewModel.reportContent(id, reason) }
                                            )
                                        }

                                        is AppDestination.AiCharacterProfile -> {
                                            val character = aiCharacters.firstOrNull { it.characterId == dest.characterId }
                                                ?: AiWorldCatalog.findById(dest.characterId)
                                                ?: AiWorldCatalog.SEEDED_CHARACTERS.first()
                                            val threadMemory = chatThreads
                                                .firstOrNull { it.contactId == character.characterId }
                                                ?.memorySummary
                                                .orEmpty()
                                            AiCharacterProfileScreen(
                                                character = character,
                                                userState = userAiStates[character.characterId],
                                                threadMemorySummary = threadMemory,
                                                onBack = { navigateBack() },
                                                onToggleFollow = { viewModel.toggleFollowAiCharacter(character) },
                                                onToggleMute = { viewModel.toggleMuteAiCharacter(character) },
                                                onToggleMemory = { enabled ->
                                                    viewModel.setAiMemoryEnabled(character, enabled)
                                                },
                                                onClearConversationAndMemory = {
                                                    viewModel.clearAiConversationAndMemory(character)
                                                },
                                                onMessageAi = {
                                                    viewModel.openAiCharacterChat(character)
                                                    navigateTo(AppDestination.ChatRoom(character.characterId))
                                                }
                                            )
                                        }

                                        is AppDestination.EditProfile -> EditProfileAndPreviewScreen(
                                            profile = profile,
                                            postsCount = posts.size,
                                            startInPreview = dest.startPreview,
                                            onBack = { navigateBack() },
                                            onSave = { handle, name, bio, web, cat, av, theme, layout, verified, cover, coverOffsetY ->
                                                viewModel.saveProfileCustomization(
                                                    handle, name, bio, web, cat, av, theme, layout, verified, cover, coverOffsetY
                                                )
                                            },
                                            onOpenFrameStudio = { navigateTo(AppDestination.ProfileFrameStudio) }
                                        )

                                        is AppDestination.OwnStoryView,
                                        is AppDestination.PersonaStoryView -> StoryViewerDestinationHost(
                                            dest = dest,
                                            profile = profile,
                                            stories = stories,
                                            aiCharacters = aiCharacters,
                                            userAiStates = userAiStates,
                                            chatThreads = chatThreads,
                                            viewModel = viewModel,
                                            onNavigateBack = { navigateBack() },
                                            onNavigateTo = { navigateTo(it) }
                                        )
                                    }
                                }
                            }
                        }

                        // FameGram 4.0 Dynamic Live Activity Capsule Overlay (Animation 09)
                        DynamicActivityCapsuleOverlay(
                            event = activeActivityCapsule,
                            onDismiss = { viewModel.dismissActivityCapsule() },
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 56.dp, start = 16.dp, end = 16.dp)
                        )
                    }

                    // Global Rolling 24h Quota Limit Upgrade Prompt
                    quotaLimitPrompt?.let { status ->
                        QuotaLimitDialog(
                            status = status,
                            onDismiss = { viewModel.dismissQuotaLimitPrompt() },
                            onUpgrade = { navigateTo(AppDestination.Premium) }
                        )
                    }

                    // Celebratory Milestone Modal
                    celebrationMilestone?.let { ms ->
                        MilestoneCelebrationDialog(
                            milestone = ms,
                            onDismiss = { viewModel.dismissMilestoneCelebration() }
                        )
                    }

                    // Celebratory Unlimited Sandbox Unlocked Modal
                    if (sandboxUnlockedEvent) {
                        SandboxUnlockedDialog(
                            onDismiss = { viewModel.dismissSandboxUnlockedCelebration() }
                        )
                    }

                    // Celebratory FameGram Premium Unlocked Modal
                    if (premiumUnlockedEvent) {
                        PremiumUnlockedCelebrationDialog(
                            onDismiss = { viewModel.dismissPremiumUnlockedCelebration() }
                        )
                    }

                    // Modern 6-mode Creation Studio Menu Bottom Sheet
                    if (showCreateMenu) {
                        ModernCreateMenuSheet(
                            onDismiss = { showCreateMenu = false },
                            onSelectOption = { option ->
                                when (option) {
                                    CreateMenuOption.UPLOAD_IMAGE -> navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 0))
                                    CreateMenuOption.RECORD_VIDEO -> navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 0))
                                    CreateMenuOption.CREATE_REEL -> navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 1))
                                    CreateMenuOption.CREATE_STORY -> navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 2))
                                    CreateMenuOption.GO_LIVE -> navigateTo(AppDestination.GoLive)
                                    CreateMenuOption.CREATE_COMMUNITY -> navigateTo(AppDestination.Communities)
                                }
                            }
                        )
                    }

                    // Owner-Only Promote Post / Reel Bottom Sheet (150 / 200 / 250 Coins, Organic Boost)
                    promoteTargetPost?.let { targetPost ->
                        PromoteContentBottomSheet(
                            post = targetPost,
                            profile = profile,
                            globalConfig = globalAdminConfig,
                            isLaunching = isLaunchingPromotion,
                            onDismiss = { promoteTargetPost = null },
                            onConfirmPromote = { plan, cost ->
                                viewModel.launchPromotion(
                                    post = targetPost,
                                    plan = plan,
                                    customCostOverride = cost
                                ) { success, _ ->
                                    if (success) promoteTargetPost = null
                                }
                            }
                        )
                    }

                    // First-run Non-Nagging Notification Permission Onboarding Dialog
                    val shouldShowNotifOnboarding = !notificationPrefs.permissionOnboardingSeen &&
                        !dismissedNotifOnboardingThisSession &&
                        !NotificationChannels.hasNotificationPermission(context) &&
                        activeCall == null
                    if (shouldShowNotifOnboarding) {
                        AlertDialog(
                            onDismissRequest = {
                                dismissedNotifOnboardingThisSession = true
                                viewModel.markNotificationOnboardingSeen()
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = BrandAmber
                                )
                            },
                            title = { Text("Stay connected with FameGram") },
                            text = {
                                Text(
                                    "Stay connected with FameGram. Get notified when someone likes your posts, follows you, comments, sends a message or starts a live stream."
                                )
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            viewModel.markNotificationOnboardingSeen()
                                            dismissedNotifOnboardingThisSession = true
                                        }
                                    },
                                    modifier = Modifier.testTag("notif_onboarding_continue")
                                ) {
                                    Text("Continue")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        dismissedNotifOnboardingThisSession = true
                                        viewModel.markNotificationOnboardingSeen()
                                    },
                                    modifier = Modifier.testTag("notif_onboarding_skip")
                                ) {
                                    Text("Skip")
                                }
                            }
                        )
                    }

                    // Animated Foreground In-App Notification Banner Overlay
                    Box(modifier = Modifier.fillMaxSize()) {
                        AnimatedVisibility(
                            visible = activeInAppBanner != null,
                            enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                            exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            activeInAppBanner?.let { banner ->
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.2.dp, BrandAmber.copy(alpha = 0.7f)),
                                    shadowElevation = 12.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            activeInAppBanner = null
                                            if (banner.notificationId.isNotBlank()) {
                                                viewModel.markNotificationOpened(banner.notificationId)
                                            }
                                            handleDeepLink(banner.destination)
                                        }
                                        .testTag("foreground_notif_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.NotificationsActive,
                                            contentDescription = null,
                                            tint = BrandAmber,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = banner.title,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = banner.body,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        IconButton(onClick = { activeInAppBanner = null }) {
                                            Icon(Icons.Default.Close, contentDescription = "Dismiss notification")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showAccountSwitcher) {
                        val visibleSwitcherProfiles = remember(creatorProfiles, locallyHiddenProfileIds, profile.activeProfileId) {
                            com.example.engine.IdentityDeletionCoordinator.filterVisibleIdentities(
                                allProfiles = creatorProfiles,
                                locallyHiddenIds = locallyHiddenProfileIds,
                                activeProfileId = profile.activeProfileId.ifBlank { "primary" }
                            )
                        }
                        AccountSwitcherBottomSheet(
                            profiles = visibleSwitcherProfiles,
                            activeProfileId = profile.activeProfileId.ifBlank { "primary" },
                            onSelectProfile = { profileId ->
                                viewModel.switchCreatorProfile(profileId)
                            },
                            onAddAccount = {
                                navigateTo(AppDestination.ManageProfiles)
                            },
                            onManageAccounts = {
                                navigateTo(AppDestination.ManageProfiles)
                            },
                            onDismiss = { showAccountSwitcher = false }
                        )
                    }

                    // (Phone / Cloud Backup Restore dialog is rendered at Surface root so it works even while Loading on fresh install)

                    // Phase 3: Post-Onboarding Premium Introduction Pop-Up (NO PRICES on first presentation)
                    val shouldShowPremiumIntroPopup = !hasActivePremium &&
                        !introPopupHandledThisSession &&
                        profile.premiumPromoDismissedCount == 0L &&
                        profile.premiumPromoLastShownEpochMs == 0L &&
                        activeCall == null &&
                        !activeLive.isLive &&
                        currentDest is AppDestination.Main
                    if (shouldShowPremiumIntroPopup) {
                        PremiumIntroPopup(
                            onExplorePremium = {
                                introPopupHandledThisSession = true
                                viewModel.recordPremiumPromoDismissed()
                                navigateTo(AppDestination.Premium)
                            },
                            onMaybeLater = {
                                introPopupHandledThisSession = true
                                viewModel.recordPremiumPromoDismissed()
                            }
                        )
                    }

                    // Phase 2: Guest-to-Google Migration Conflict Dialog (Never overwrites existing cloud data silently)
                    if (guestConflictCloudProfile != null && pendingGuestSession != null) {
                        val existingCloud = guestConflictCloudProfile!!
                        AlertDialog(
                            onDismissRequest = {
                                guestConflictCloudProfile = null
                                onClearGuestSession()
                            },
                            title = { Text("Existing Cloud Account Found", fontWeight = FontWeight.Bold) },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        "Your Google account ($userEmail) already has an active FameGram profile (@${existingCloud.username})."
                                    )
                                    Text(
                                        "Choose whether to keep your existing cloud account untouched or merge your Guest profile details (@${pendingGuestSession.username}) into it.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            confirmButton = {
                                Button(
                                    onClick = {
                                        guestConflictCloudProfile = null
                                        onClearGuestSession()
                                    },
                                    modifier = Modifier.testTag("guest_conflict_keep_cloud")
                                ) {
                                    Text("Keep Cloud Account")
                                }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        val fields = GuestMigrationPlanner.buildMigrationFields(
                                            guest = pendingGuestSession,
                                            existingCloudProfile = existingCloud,
                                            decision = GuestMigrationDecision.MERGE_GUEST_PROFILE_INTO_CLOUD
                                        )
                                        viewModel.applyGuestMigrationFields(fields)
                                        guestConflictCloudProfile = null
                                        onClearGuestSession()
                                    },
                                    modifier = Modifier.testTag("guest_conflict_merge")
                                ) {
                                    Text("Merge Guest Profile")
                                }
                            }
                        )
                    }

                    // Full-screen Active / Incoming Voice & Video Call Overlay
                    activeCall?.let { call ->
                        LiveCallScreen(
                            profile = profile,
                            callState = call,
                            onAcceptCall = { realtimeVm.acceptIncomingCall() },
                            onDeclineOrEnd = { realtimeVm.declineOrEndCall() },
                            onToggleMic = { realtimeVm.toggleCallMic() },
                            onToggleCamera = { realtimeVm.toggleCallCamera() },
                            onFlipCamera = { realtimeVm.flipCallCamera() },
                            onToggleSpeaker = { realtimeVm.toggleCallSpeaker() }
                        )
                    }
                    } // end onboardingCompleted else
                }
            }

            // Fresh-Install Overwrite Guard Dialog: rendered outside profileState so it shows BEFORE any blank profile is created
            detectedPhoneBackup?.let { backupSummary ->
                AlertDialog(
                    onDismissRequest = { confirmFormatPhoneBackup = false },
                    title = {
                        Text(
                            text = if (confirmFormatPhoneBackup) "Confirm Format & Start Fresh?" else "Previous Save File Found",
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        if (confirmFormatPhoneBackup) {
                            Text(
                                "This permanently deletes the local backup for ${backupSummary.linkedEmail.ifBlank { "this device" }}. Are you sure you want to start fresh?"
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Linked Gmail: ${backupSummary.linkedEmail.ifBlank { "Local Backup" }}")
                                Text(
                                    "Profiles (${backupSummary.profileSummaries.size}): " +
                                        backupSummary.profileSummaries.joinToString(", ") {
                                            "@${it.username} (${formatCompactCount(it.followerCount)})"
                                        }
                                )
                                Text("File: ${backupSummary.fileName}")
                            }
                        }
                    },
                    confirmButton = {
                        if (confirmFormatPhoneBackup) {
                            Button(
                                onClick = {
                                    confirmFormatPhoneBackup = false
                                    viewModel.formatAndStartFresh(context, backupSummary)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandCoral),
                                modifier = Modifier.testTag("confirm_format_backup_btn")
                            ) { Text("Yes, Format Save", color = Color.White) }
                        } else {
                            Button(
                                onClick = {
                                    viewModel.restoreFromBackup(context, backupSummary) { restoredThemeId ->
                                        onSelectThemeMode(ThemeMode.fromId(restoredThemeId))
                                    }
                                },
                                modifier = Modifier.testTag("restore_backup_btn")
                            ) { Text("Restore Save") }
                        }
                    },
                    dismissButton = {
                        if (confirmFormatPhoneBackup) {
                            TextButton(onClick = { confirmFormatPhoneBackup = false }) {
                                Text("Back")
                            }
                        } else {
                            TextButton(
                                onClick = { confirmFormatPhoneBackup = true },
                                modifier = Modifier.testTag("format_backup_btn")
                            ) {
                                Text("Format / Start Fresh")
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun AdminDashboardDestinationHost(
    adminVm: AdminViewModel,
    snackbarHostState: SnackbarHostState,
    awaitSessionHydration: Boolean = false,
    onBack: () -> Unit
) {
    val isAdminSessionActive by adminVm.isAdminSessionActive.collectAsStateWithLifecycle()
    val globalAdminConfig by adminVm.globalConfig.collectAsStateWithLifecycle()
    val adminSession by adminVm.adminSession.collectAsStateWithLifecycle()
    val adminUsers by adminVm.users.collectAsStateWithLifecycle()
    val adminAuditLogs by adminVm.auditLogs.collectAsStateWithLifecycle()
    val adminTeamMembers by adminVm.teamMembers.collectAsStateWithLifecycle()
    val adminAnnouncements by adminVm.announcements.collectAsStateWithLifecycle()
    val adminNotifDiagnostics by adminVm.notificationDiagnostics.collectAsStateWithLifecycle()
    val adminActiveUserTokens by adminVm.activeUserTokens.collectAsStateWithLifecycle()
    val adminRegisteredUsers by adminVm.registeredUserResults.collectAsStateWithLifecycle()
    val isSearchingAdminUsers by adminVm.isSearchingRegisteredUsers.collectAsStateWithLifecycle()
    val isAdminBusy by adminVm.isBusy.collectAsStateWithLifecycle()
    val adminSystemStats by adminVm.systemStats.collectAsStateWithLifecycle()
    val selectedStatsWindow by adminVm.selectedStatsWindow.collectAsStateWithLifecycle()
    val isLoadingStats by adminVm.isLoadingStats.collectAsStateWithLifecycle()
    val statsError by adminVm.statsError.collectAsStateWithLifecycle()
    val lastTeamInviteOutcome by adminVm.lastTeamInviteOutcome.collectAsStateWithLifecycle()
    val founderSecurityStatus by adminVm.founderSecurityStatus.collectAsStateWithLifecycle()
    val issuedRecoveryCodes by adminVm.issuedRecoveryCodes.collectAsStateWithLifecycle()
    val recoveryCodesWarning by adminVm.recoveryCodesWarning.collectAsStateWithLifecycle()

    var hydrationGraceDone by remember(awaitSessionHydration) { mutableStateOf(!awaitSessionHydration) }
    LaunchedEffect(awaitSessionHydration, isAdminSessionActive) {
        if (awaitSessionHydration && !isAdminSessionActive) {
            kotlinx.coroutines.delay(2_500L)
            hydrationGraceDone = true
        }
    }

    if (!isAdminSessionActive && !hydrationGraceDone) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
    } else if (!isAdminSessionActive) {
        LaunchedEffect(Unit) {
            snackbarHostState.showSnackbar("Admin session expired. Re-verify in Settings → Admin Access.")
            onBack()
        }
    } else {
        AdminDashboardScreen(
            config = globalAdminConfig,
            session = adminSession,
            users = adminUsers,
            auditLogs = adminAuditLogs,
            teamMembers = adminTeamMembers,
            announcements = adminAnnouncements,
            notificationDiagnostics = adminNotifDiagnostics,
            activeUserTokens = adminActiveUserTokens,
            registeredUserResults = adminRegisteredUsers,
            isSearchingRegisteredUsers = isSearchingAdminUsers,
            isBusy = isAdminBusy,
            systemStats = adminSystemStats,
            selectedStatsWindow = selectedStatsWindow,
            isLoadingStats = isLoadingStats,
            statsError = statsError,
            lastTeamInviteOutcome = lastTeamInviteOutcome,
            founderSecurityStatus = founderSecurityStatus,
            issuedRecoveryCodes = issuedRecoveryCodes,
            recoveryCodesWarning = recoveryCodesWarning,
            onBack = onBack,
            onLockSession = { adminVm.lockAdminSession { onBack() } },
            onRefreshUsers = {
                adminVm.refreshUsers()
                adminVm.refreshSystemStatistics()
                adminVm.refreshMyDeviceTokens()
            },
            onSelectStatsWindow = { window -> adminVm.refreshSystemStatistics(window) },
            onClearTeamInviteOutcome = { adminVm.clearTeamInviteOutcome() },
            onSearchRegisteredUsers = { adminVm.searchRegisteredUsers(it) },
            onClearRegisteredUserSearch = { adminVm.clearRegisteredUserSearch() },
            onUpdateFeatureFlag = { feat, state, msg, rollout ->
                adminVm.updateFeatureFlag(feat, state, msg, rollout)
            },
            onMoveFeatureOrder = { from, to -> adminVm.moveFeatureOrder(from, to) },
            onMoveSettingsOrder = { from, to -> adminVm.moveSettingsSectionOrder(from, to) },
            onUpdateSystemConfig = { cap, scale, darkDefault, announcement ->
                adminVm.updateSystemConfiguration(cap, scale, darkDefault, announcement)
            },
            onUpdateEconomyConfig = { s, m, l, daily, firstPost, profBonus, globalPush ->
                adminVm.updateEconomyAndPricing(s, m, l, daily, firstPost, profBonus, globalPush)
            },
            onInviteTeamMember = { targetUid, email, name, username, preset, customRole, perms, sendPwd, existingRole ->
                adminVm.inviteOrUpdateTeamMember(
                    targetUid = targetUid,
                    email = email,
                    displayName = name,
                    username = username,
                    rolePreset = preset,
                    customRoleName = customRole,
                    permissions = perms,
                    sendPasswordSetupEmail = sendPwd,
                    existingTargetRole = existingRole
                )
            },
            onSuspendTeamMember = { memberId, email -> adminVm.suspendTeamMember(memberId, email) },
            onRevokeTeamMember = { memberId, email -> adminVm.revokeTeamMember(memberId, email) },
            onReactivateTeamMember = { memberId, email -> adminVm.reactivateTeamMember(memberId, email) },
            onRevokeTeamMemberSessions = { memberId, email -> adminVm.revokeTeamMemberSessions(memberId, email) },
            onSendAnnouncement = { title, body, cat, prio, aud, targetVal, link, expHrs ->
                adminVm.sendAdminAnnouncement(title, body, cat, prio, aud, targetVal, link, expHrs)
            },
            onToggleSuspendUser = { uid, suspend, reason, durationHours ->
                adminVm.toggleUserSuspension(uid, suspend, reason, durationHours)
            },
            onOverrideSubscription = { uid, tier, sandbox, reason ->
                adminVm.overrideUserSubscription(uid, tier, sandbox, reason)
            },
            onLoadFounderSecurityStatus = { adminVm.loadFounderSecurityStatus() },
            onConfigureBackupOwner = { email, clear -> adminVm.configureFounderBackupOwner(email, clear) },
            onGenerateFounderRecoveryCodes = { adminVm.generateFounderRecoveryCodes() },
            onClearIssuedRecoveryCodes = { adminVm.clearDisplayedRecoveryCodes() },
            onRevokeFounderRecoveryCodes = { adminVm.revokeFounderRecoveryCodes() },
            onRevokeAllOtherAdminSessions = { adminVm.revokeAllOtherAdminSessions() }
        )
    }
}

@Composable
private fun StoryViewerDestinationHost(
    dest: AppDestination,
    profile: PlayerProfile,
    stories: List<com.example.model.CreatorStory>,
    aiCharacters: List<com.example.model.AiCharacter>,
    userAiStates: Map<String, com.example.model.UserAiCharacterState>,
    chatThreads: List<com.example.model.ChatThread>,
    viewModel: GameViewModel,
    onNavigateBack: () -> Unit,
    onNavigateTo: (AppDestination) -> Unit
) {
    val activeStories = remember(stories) {
        com.example.engine.StorySequenceEngine.eligibleActiveOwnStories(stories)
    }
    val followedAiIds = remember(userAiStates) {
        userAiStates.filterValues { it.followed }.keys
    }
    val explicitTargetPersona = (dest as? AppDestination.PersonaStoryView)?.persona
    val storyDecks: List<StoryAccountDeck> = remember(
        activeStories,
        profile.activeProfileId,
        profile.followingIds,
        profile.blockedAccountIds,
        aiCharacters,
        followedAiIds,
        explicitTargetPersona?.id
    ) {
        val orderedAccounts = com.example.engine.StorySequenceEngine.buildViewerSequence(
            profile = profile,
            activeOwnStories = activeStories,
            allPersonas = CelebrityCatalog.DIRECTORY,
            aiCharacters = aiCharacters,
            followedAiIds = followedAiIds,
            explicitTargetPersona = explicitTargetPersona
        )
        orderedAccounts.map { acct ->
            if (acct.isOwner) {
                StoryAccountDeck(
                    accountKey = acct.accountKey,
                    isOwner = true,
                    handle = acct.handle,
                    displayName = acct.displayName,
                    initials = acct.initials,
                    avatarColorHex = acct.avatarColorHex,
                    avatarMediaKey = acct.avatarMediaKey,
                    verified = acct.verified,
                    persona = null,
                    segments = activeStories.map { s ->
                        StorySegmentItem(
                            id = s.id,
                            mediaKey = s.mediaKey,
                            videoUrl = s.videoUrl,
                            overlayText = s.overlayText,
                            sticker = s.sticker,
                            musicTrack = s.musicTrack,
                            location = s.location,
                            pollQuestion = s.pollQuestion,
                            pollOptions = s.pollOptions,
                            pollVotes = s.pollVotes,
                            pollVoterHandles = s.pollVoterHandles,
                            questionPrompt = s.questionPrompt,
                            countdownTitle = s.countdownTitle,
                            countdownEpochMs = s.countdownEpochMs,
                            countdownTimezone = s.countdownTimezone,
                            audience = s.audience,
                            canvasElementsJson = s.canvasElementsJson,
                            timeLabel = formatRelativeTime(s.createdAt),
                            viewsCount = s.viewsCount,
                            reactionsCount = s.reactionsCount,
                            viewers = s.viewers,
                            replies = s.replies,
                            highlightTitle = s.highlightTitle,
                            promotedCommunityId = s.promotedCommunityId,
                            promotedCommunityName = s.promotedCommunityName,
                            linkUrl = s.linkUrl
                        )
                    }
                )
            } else {
                val p = acct.persona!!
                StoryAccountDeck(
                    accountKey = acct.accountKey,
                    isOwner = false,
                    handle = acct.handle,
                    displayName = acct.displayName,
                    initials = acct.initials,
                    avatarColorHex = acct.avatarColorHex,
                    avatarMediaKey = acct.avatarMediaKey,
                    verified = acct.verified,
                    persona = p,
                    segments = listOf(
                        StorySegmentItem(
                            id = "persona_story_${p.id}",
                            mediaKey = p.samplePostMediaKey,
                            videoUrl = p.sampleVideoUrl,
                            overlayText = p.sampleStoryText,
                            sticker = p.role.label.uppercase(),
                            musicTrack = "Trending Creator Audio",
                            timeLabel = "2h",
                            viewsCount = (p.simulatedFollowers / 25L).coerceAtLeast(150L),
                            reactionsCount = (p.simulatedFollowers / 200L).coerceAtLeast(24L)
                        )
                    )
                )
            }
        }
    }

    val initialAccountIdx = when (dest) {
        is AppDestination.OwnStoryView -> storyDecks.indexOfFirst { it.isOwner }.coerceAtLeast(0)
        is AppDestination.PersonaStoryView -> storyDecks.indexOfFirst { it.accountKey == dest.persona.id }.coerceAtLeast(0)
        else -> 0
    }
    val initialSegmentIdx = when (dest) {
        is AppDestination.OwnStoryView -> {
            val ownerDeck = storyDecks.getOrNull(initialAccountIdx)
            ownerDeck?.segments?.indexOfFirst { it.id == dest.storyId }?.coerceAtLeast(0) ?: 0
        }
        else -> 0
    }

    if (dest is AppDestination.OwnStoryView && activeStories.isEmpty()) {
        LaunchedEffect(dest.storyId) { onNavigateBack() }
    } else {
        InteractiveStoryViewerScreen(
            decks = storyDecks,
            initialAccountIndex = initialAccountIdx,
            initialSegmentIndex = initialSegmentIdx,
            ownerProfile = profile,
            chatThreads = chatThreads,
            onUpdateTopViewersLimit = { newLimit ->
                viewModel.updateLiveAndStorySettings(profile.liveViewerCap, newLimit)
            },
            onClose = onNavigateBack,
            onPinToHighlight = { id, title -> viewModel.pinStoryToHighlight(id, title) },
            onDeleteOwnStory = { id -> viewModel.deleteOwnStory(id) },
            onSendStoryReply = { persona, summary, reply ->
                viewModel.sendStoryReplyOrReaction(persona, summary, reply)
            },
            onOpenPersonaProfile = { persona ->
                onNavigateBack()
                onNavigateTo(AppDestination.PersonaProfile(persona.id))
            },
            onOpenPersonaChat = { persona ->
                viewModel.openChat(persona)
                onNavigateBack()
                onNavigateTo(AppDestination.ChatRoom(persona.id))
            },
            onReportStory = { storyId, reason -> viewModel.reportContent(storyId, reason) },
            onVoteStoryPoll = { storyId, optionIdx -> viewModel.voteOnStoryPoll(storyId, optionIdx) },
            onCountdownExpired = { storyId, title -> viewModel.notifyCountdownCompleted(storyId, title) },
            onOpenCommunity = { cid ->
                onNavigateBack()
                viewModel.openCommunity(cid)
                onNavigateTo(AppDestination.CommunityDetail(cid))
            }
        )
    }
}
