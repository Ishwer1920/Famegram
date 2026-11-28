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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.billing.PlayBillingManager
import com.example.core.configureAppCheck
import com.example.core.formatRelativeTime
import com.example.data.AiChatRepository
import com.example.data.GameRepository
import com.example.data.RealtimeSocialRepository
import com.example.engine.CelebrityCatalog
import com.example.model.DirectoryPersona
import com.example.model.UiState
import com.example.notifications.AppVisibilityTracker
import com.example.notifications.DeepLinkPayload
import com.example.notifications.InAppNotificationBus
import com.example.notifications.NotificationChannels
import com.example.notifications.WorldSyncWorker
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutWithCleanup
import com.example.ui.components.CreateMenuOption
import com.example.ui.components.FeedSkeletonLoadingView
import com.example.ui.components.FloatingEditorialBottomDock
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.components.ModernCreateMenuSheet
import com.example.ui.components.PremiumUnlockedCelebrationDialog
import com.example.ui.components.SandboxUnlockedDialog
import com.example.ui.screens.CallHistoryScreen
import com.example.ui.screens.CollaborationsAndEventsScreen
import com.example.ui.screens.CreateContentScreen
import com.example.ui.screens.CreatorDashboardScreen
import com.example.ui.screens.DirectMessageRoomScreen
import com.example.ui.screens.DirectMessagesInboxScreen
import com.example.ui.screens.EditProfileAndPreviewScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FollowersAndFollowingScreen
import com.example.ui.screens.GoLiveScreen
import com.example.ui.screens.GroupChatRoomScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.InteractiveStoryViewerScreen
import com.example.ui.screens.LiveCallScreen
import com.example.ui.screens.NotificationSettingsScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PersonaProfileScreen
import com.example.ui.screens.PremiumMembershipScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.QuotaLimitDialog
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SettingsAndSandboxScreen
import com.example.ui.screens.StoryAccountDeck
import com.example.ui.screens.StorySegmentItem
import com.example.ui.screens.TasksAndRewardsScreen
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.FameGramTheme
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

class MainActivity : ComponentActivity() {
    private val _pendingDeepLink = MutableStateFlow<String?>(null)
    private val pendingDeepLink: StateFlow<String?> = _pendingDeepLink.asStateFlow()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)

        // Mandatory Firebase App Check wiring with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)

        // Initialize all 7 Android Notification Channels & schedule battery-aware background world sync
        NotificationChannels.ensureChannelsCreated(this)
        WorldSyncWorker.schedulePeriodic(this)
        NotificationChannels.extractDeepLinkFromIntent(intent)?.let { _pendingDeepLink.value = it }

        enableEdgeToEdge()

        setContent {
            AppRoot(
                pendingDeepLinkFlow = pendingDeepLink,
                onDeepLinkConsumed = { _pendingDeepLink.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        NotificationChannels.extractDeepLinkFromIntent(intent)?.let { _pendingDeepLink.value = it }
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
    data object Premium : AppDestination
    data class Followers(val initialTab: Int) : AppDestination
    data class PersonaProfile(val personaId: String) : AppDestination
    data class EditProfile(val startPreview: Boolean) : AppDestination
    data class OwnStoryView(val storyId: String) : AppDestination
    data class PersonaStoryView(val persona: DirectoryPersona) : AppDestination
}

@Composable
private fun AppRoot(
    pendingDeepLinkFlow: StateFlow<String?>,
    onDeepLinkConsumed: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        FameGramTheme(darkTheme = true) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val user = currentUser!!
        val uid = user.uid
        // Key composition and ViewModel by uid so sign-out / account switch cleanly resets listeners
        key(uid) {
            AuthenticatedFameGramApp(
                currentUserId = uid,
                userDisplayName = user.displayName ?: "New Creator",
                userEmail = user.email ?: "creator@famegram.app",
                pendingDeepLinkFlow = pendingDeepLinkFlow,
                onDeepLinkConsumed = onDeepLinkConsumed
            )
        }
    }
}

@Composable
private fun AuthenticatedFameGramApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    pendingDeepLinkFlow: StateFlow<String?>,
    onDeepLinkConsumed: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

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
                    defaultUsername = defaultHandle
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

    val billingManager = remember(context, viewModel) {
        PlayBillingManager(
            context = context,
            onSubscriptionTokenReadyForServerVerification = { _, token, autoRenewing ->
                viewModel.submitPendingMonthlySubscription(token, autoRenewing)
            },
            onSandboxTokenReadyForServerVerification = { _, token ->
                viewModel.submitPendingSandboxPurchase(token)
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
                viewModel.registerFcmToken(token)
            }
        }
    }

    // Trigger real-world offline catch-up whenever the user resumes FameGram from background
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncOfflineWorldNow()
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
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val chatThreads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val sponsorships by viewModel.sponsorships.collectAsStateWithLifecycle()
    val collaborations by viewModel.collaborations.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val notificationPrefs by viewModel.notificationPreferences.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()
    val isDeletingAccount by viewModel.isDeletingAccount.collectAsStateWithLifecycle()
    val celebrationMilestone by viewModel.celebrationMilestone.collectAsStateWithLifecycle()
    val sandboxUnlockedEvent by viewModel.sandboxUnlockedEvent.collectAsStateWithLifecycle()
    val premiumUnlockedEvent by viewModel.premiumUnlockedEvent.collectAsStateWithLifecycle()
    val quotaLimitPrompt by viewModel.quotaLimitPrompt.collectAsStateWithLifecycle()
    val likedDirPosts by viewModel.likedDirectoryPosts.collectAsStateWithLifecycle()
    val savedDirPosts by viewModel.savedDirectoryPosts.collectAsStateWithLifecycle()
    val pendingDeepLink by pendingDeepLinkFlow.collectAsStateWithLifecycle()

    // v4.0.0 Realtime Social state (Go Live, Voice/Video Calling, Call History, Group Chats)
    val liveSessions by realtimeVm.liveSessions.collectAsStateWithLifecycle()
    val activeLive by realtimeVm.activeLive.collectAsStateWithLifecycle()
    val activeLiveChat by realtimeVm.activeLiveChat.collectAsStateWithLifecycle()
    val activeCall by realtimeVm.activeCall.collectAsStateWithLifecycle()
    val callHistory by realtimeVm.callHistory.collectAsStateWithLifecycle()
    val groupChats by realtimeVm.groupChats.collectAsStateWithLifecycle()
    val activeGroupMessages by realtimeVm.activeGroupMessages.collectAsStateWithLifecycle()

    var activeInAppBanner by remember { mutableStateOf<DeepLinkPayload?>(null) }
    var showCreateMenu by remember { mutableStateOf(false) }
    var dismissedNotifOnboardingThisSession by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        viewModel.markNotificationOnboardingSeen()
        dismissedNotifOnboardingThisSession = true
    }

    val isDarkTheme = (profileState as? UiState.Success)?.data?.darkMode ?: true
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
            navStack.clear()
            navStack.add(dest)
        } else {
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
            clean == "settings" -> navigateTo(AppDestination.Settings)
            clean == "notification_settings" -> navigateTo(AppDestination.NotificationSettings)
            else -> navigateTo(AppDestination.Notifications)
        }
    }

    LaunchedEffect(pendingDeepLink, profileState) {
        if (pendingDeepLink != null && profileState is UiState.Success) {
            handleDeepLink(pendingDeepLink!!)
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

    FameGramTheme(darkTheme = isDarkTheme) {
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
                                        signOutWithCleanup(credentialManager, scope)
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
                    val showMainChrome = currentDest is AppDestination.Main
                    val activeTab = (currentDest as? AppDestination.Main)?.tab ?: MainTab.HOME
                    val unreadNotifCount = notifications.count { !it.readFlag }
                    val unreadDmCount = chatThreads.sumOf { it.unreadCount.toInt() }

                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 700.dp

                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (showMainChrome && !useRail) {
                                    val dockItems = listOf(
                                        Triple(
                                            MainTab.HOME.route,
                                            if (activeTab == MainTab.HOME) MainTab.HOME.selectedIcon else MainTab.HOME.unselectedIcon,
                                            activeTab == MainTab.HOME
                                        ),
                                        Triple(
                                            MainTab.EXPLORE.route,
                                            if (activeTab == MainTab.EXPLORE) MainTab.EXPLORE.selectedIcon else MainTab.EXPLORE.unselectedIcon,
                                            activeTab == MainTab.EXPLORE
                                        ),
                                        Triple(
                                            MainTab.REELS.route,
                                            if (activeTab == MainTab.REELS) MainTab.REELS.selectedIcon else MainTab.REELS.unselectedIcon,
                                            activeTab == MainTab.REELS
                                        ),
                                        Triple(
                                            MainTab.PROFILE.route,
                                            if (activeTab == MainTab.PROFILE) MainTab.PROFILE.selectedIcon else MainTab.PROFILE.unselectedIcon,
                                            activeTab == MainTab.PROFILE
                                        )
                                    )
                                    FloatingEditorialBottomDock(
                                        items = dockItems,
                                        onSelectRoute = { route ->
                                            val target = MainTab.entries.firstOrNull { it.route == route } ?: MainTab.HOME
                                            navigateTo(AppDestination.Main(target))
                                        },
                                        onOpenCreateMenu = { showCreateMenu = true }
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
                                                    onOpenCreateStory = { navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 3)) },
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
                                                    onEditOwnPost = { postId, cap, loc, alt, aud, hideComments ->
                                                        realtimeVm.editOwnPost(postId, cap, loc, alt, aud, hideComments)
                                                    }
                                                )

                                                MainTab.EXPLORE -> ExploreScreen(
                                                    profile = profile,
                                                    posts = posts,
                                                    liveSessions = liveSessions,
                                                    onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                                    onToggleFollowPersona = { viewModel.toggleFollowPersona(it) },
                                                    onMessagePersona = { persona ->
                                                        viewModel.openChat(persona)
                                                        navigateTo(AppDestination.ChatRoom(persona.id))
                                                    },
                                                    onOpenGoLive = { navigateTo(AppDestination.GoLive) }
                                                )

                                                MainTab.CREATE -> CreateContentScreen(
                                                    initialTab = dest.createInitialTab,
                                                    profile = profile,
                                                    activeSponsorships = sponsorships,
                                                    isPublishing = isPublishing,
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
                                                            scheduledForEpochMs = payload.scheduledForEpochMs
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
                                                            linkUrl = payload.linkUrl,
                                                            audience = payload.audience
                                                        )
                                                    },
                                                    onOpenGoLive = { navigateTo(AppDestination.GoLive) },
                                                    onOpenPremium = { navigateTo(AppDestination.Premium) },
                                                    onNavigateAfterPublish = {
                                                        navigateTo(AppDestination.Main(MainTab.HOME))
                                                    }
                                                )

                                                MainTab.REELS -> ReelsScreen(
                                                    profile = profile,
                                                    posts = posts,
                                                    likedDirectoryPosts = likedDirPosts,
                                                    savedDirectoryPosts = savedDirPosts,
                                                    onCreateReel = { navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 2)) },
                                                    onLikeOwnReel = { viewModel.toggleLikeOwnPost(it) },
                                                    onSaveOwnReel = { viewModel.toggleSaveOwnPost(it) },
                                                    onShareOwnReel = { viewModel.shareOwnPost(it) },
                                                    onCommentOwnReel = { post, txt -> viewModel.addCommentToOwnPost(post, txt) },
                                                    onRecordReelWatchStats = { post, secs, pct -> viewModel.recordReelWatchStats(post, secs, pct) },
                                                    onToggleLikeDirectory = { viewModel.toggleLikeDirectoryPost(it) },
                                                    onToggleSaveDirectory = { viewModel.toggleSaveDirectoryPost(it) },
                                                    onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                                    onReportContent = { id, reason -> viewModel.reportContent(id, reason) },
                                                    onSwitchToFeed = { navigateTo(AppDestination.Main(MainTab.HOME)) }
                                                )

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
                                                    onOpenGoLive = { navigateTo(AppDestination.GoLive) }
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
                                            onOpenPremium = { navigateTo(AppDestination.Premium) }
                                        )

                                        is AppDestination.ChatRoom -> {
                                            val persona = CelebrityCatalog.findById(dest.personaId)
                                                ?: CelebrityCatalog.DIRECTORY.first()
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
                                                }
                                            )
                                        }

                                        is AppDestination.GroupChatRoom -> {
                                            val group = groupChats.firstOrNull { it.id == dest.groupId }
                                            if (group == null) {
                                                LaunchedEffect(dest.groupId) { navigateBack() }
                                            } else {
                                                GroupChatRoomScreen(
                                                    group = group,
                                                    messages = activeGroupMessages,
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
                                                    onAddMember = { member -> realtimeVm.addMemberToGroup(group, member) },
                                                    onRemoveMember = { memberId -> realtimeVm.removeMemberFromGroup(group, memberId) }
                                                )
                                            }
                                        }

                                        AppDestination.GoLive -> GoLiveScreen(
                                            profile = profile,
                                            liveState = activeLive,
                                            chatMessages = activeLiveChat,
                                            onStartLive = { title, cat, aud, cover, camOn, micOn, frontCam ->
                                                realtimeVm.startLiveStream(
                                                    profile = profile,
                                                    title = title,
                                                    category = cat,
                                                    audience = aud,
                                                    coverMediaKey = cover,
                                                    cameraEnabled = camOn,
                                                    micEnabled = micOn,
                                                    useFrontCamera = frontCam
                                                )
                                            },
                                            onToggleCamera = { realtimeVm.toggleLiveCamera() },
                                            onToggleMic = { realtimeVm.toggleLiveMic() },
                                            onFlipCamera = { realtimeVm.flipLiveCamera() },
                                            onSendComment = { text -> realtimeVm.sendLiveComment(profile, text) },
                                            onSendHeart = { realtimeVm.sendLiveHeartReaction() },
                                            onInviteGuest = { guest -> realtimeVm.inviteGuestToLive(guest) },
                                            onRemoveGuest = { guestId -> realtimeVm.removeGuestFromLive(guestId) },
                                            onMuteViewer = { handle -> realtimeVm.muteLiveViewer(handle) },
                                            onEndLive = { realtimeVm.endLiveStream() },
                                            onShareLive = {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(
                                                        Intent.EXTRA_TEXT,
                                                        "Watch @${profile.username} live on FameGram: ${activeLive.title.ifBlank { "Creator Live Studio" }}"
                                                    )
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share Live Stream"))
                                            },
                                            onBack = { navigateBack() }
                                        )

                                        AppDestination.CallHistory -> CallHistoryScreen(
                                            calls = callHistory,
                                            onStartCall = { peer, callType ->
                                                realtimeVm.startOutgoingCall(peer, callType)
                                            },
                                            onSimulateIncomingCall = { peer, callType ->
                                                realtimeVm.simulateIncomingCall(peer, callType)
                                            },
                                            onBack = { navigateBack() }
                                        )

                                        AppDestination.Notifications -> NotificationsScreen(
                                            notifications = notifications,
                                            onBack = { navigateBack() },
                                            onMarkRead = { viewModel.markNotificationsRead() },
                                            onOpenNotificationSettings = { navigateTo(AppDestination.NotificationSettings) },
                                            onOpenNotificationTarget = { notif ->
                                                val destStr = notif.deepLinkDestination.ifBlank {
                                                    when (notif.type.uppercase()) {
                                                        "DM", "CELEB", "AI_DM" -> if (notif.relatedConversationId.isNotBlank()) "chat:${notif.relatedConversationId}" else "dm_inbox"
                                                        "CALL" -> "call_history"
                                                        "LIVE" -> "live"
                                                        "COLLAB" -> "collaborations"
                                                        "BRAND", "MILESTONE" -> "dashboard"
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
                                            onBack = { navigateBack() },
                                            onAcceptDeal = { viewModel.acceptSponsorship(it) },
                                            onDeclineDeal = { viewModel.declineSponsorship(it) },
                                            onRefreshOffers = { viewModel.refreshBrandOffers() },
                                            onOpenChat = { persona ->
                                                viewModel.openChat(persona)
                                                navigateTo(AppDestination.ChatRoom(persona.id))
                                            },
                                            onOpenCollaborations = { navigateTo(AppDestination.Collaborations) }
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
                                            onBack = { navigateBack() },
                                            onToggleDarkMode = { viewModel.toggleDarkMode(it) },
                                            onOpenPremium = { navigateTo(AppDestination.Premium) },
                                            onOpenNotificationSettings = { navigateTo(AppDestination.NotificationSettings) },
                                            onLaunchSandboxPurchase = {
                                                if (activity != null) {
                                                    billingManager.launchSandboxLifetimePurchase(activity)
                                                }
                                            },
                                            onRestorePurchases = { billingManager.restoreSubscriptions(silent = false) },
                                            onUnblockAccount = { id, handle -> viewModel.toggleBlockAccount(id, handle) },
                                            onSubmitSecretCode = { code, onErr -> viewModel.submitSandboxSecretCode(code, onErr) },
                                            onConfirmFollowerGenerator = { req -> viewModel.purchaseSandboxFollowers(req) },
                                            onSetWorldSpeedMultiplier = { mult -> viewModel.setWorldSpeedMultiplier(mult) },
                                            onFastForwardWorldHours = { hrs -> viewModel.fastForwardWorldHours(hrs) },
                                            onSignOut = {
                                                signOutWithCleanup(credentialManager, scope)
                                            },
                                            onDeleteAccount = {
                                                viewModel.deleteAccountAndData {
                                                    signOutWithCleanup(credentialManager, scope)
                                                }
                                            }
                                        )

                                        AppDestination.Premium -> PremiumMembershipScreen(
                                            profile = profile,
                                            billingState = billingState,
                                            onBack = { navigateBack() },
                                            onLaunchSubscription = {
                                                if (activity != null) {
                                                    billingManager.launchMonthlySubscription(activity)
                                                }
                                            },
                                            onRestoreSubscription = { billingManager.restoreSubscriptions(silent = false) },
                                            onRedeemAccessCode = { code, onErr ->
                                                viewModel.redeemPremiumAccessCode(code, onErr)
                                            }
                                        )

                                        is AppDestination.Followers -> FollowersAndFollowingScreen(
                                            initialTab = dest.initialTab,
                                            profile = profile,
                                            persistedFollowers = followers,
                                            onBack = { navigateBack() },
                                            onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                            onToggleFollowPersona = { viewModel.toggleFollowPersona(it) }
                                        )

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

                                        is AppDestination.EditProfile -> EditProfileAndPreviewScreen(
                                            profile = profile,
                                            postsCount = posts.size,
                                            startInPreview = dest.startPreview,
                                            onBack = { navigateBack() },
                                            onSave = { handle, name, bio, web, cat, av, theme, layout, verified, cover ->
                                                viewModel.saveProfileCustomization(
                                                    handle, name, bio, web, cat, av, theme, layout, verified, cover
                                                )
                                            }
                                        )

                                        is AppDestination.OwnStoryView,
                                        is AppDestination.PersonaStoryView -> {
                                            val activeStories = remember(stories) {
                                                val nowMs = System.currentTimeMillis()
                                                stories.filter { it.expiresAtEpochMs == 0L || it.expiresAtEpochMs > nowMs }
                                                    .ifEmpty { stories }
                                            }
                                            val storyDecks: List<StoryAccountDeck> = remember(activeStories, profile, profile.blockedAccountIds) {
                                                buildList<StoryAccountDeck> {
                                                    if (activeStories.isNotEmpty()) {
                                                        add(
                                                            StoryAccountDeck(
                                                                accountKey = "owner",
                                                                isOwner = true,
                                                                handle = profile.username,
                                                                displayName = profile.displayName,
                                                                initials = profile.displayName.take(2),
                                                                avatarColorHex = "#E8A23B",
                                                                avatarMediaKey = profile.avatarPreset.ifBlank { null },
                                                                verified = profile.verifiedBadge,
                                                                persona = null,
                                                                segments = activeStories.map { s ->
                                                                    StorySegmentItem(
                                                                        id = s.id,
                                                                        mediaKey = s.mediaKey,
                                                                        videoUrl = s.videoUrl,
                                                                        overlayText = s.overlayText,
                                                                        sticker = s.sticker,
                                                                        musicTrack = s.musicTrack,
                                                                        timeLabel = formatRelativeTime(s.createdAt),
                                                                        viewsCount = s.viewsCount,
                                                                        reactionsCount = s.reactionsCount,
                                                                        viewers = s.viewers,
                                                                        replies = s.replies,
                                                                        highlightTitle = s.highlightTitle
                                                                    )
                                                                }
                                                            )
                                                        )
                                                    }
                                                    CelebrityCatalog.DIRECTORY
                                                        .filter { it.id !in profile.blockedAccountIds }
                                                        .forEach { p ->
                                                            add(
                                                                StoryAccountDeck(
                                                                    accountKey = p.id,
                                                                    isOwner = false,
                                                                    handle = p.handle,
                                                                    displayName = p.name,
                                                                    initials = p.initials,
                                                                    avatarColorHex = p.avatarColorHex,
                                                                    avatarMediaKey = null,
                                                                    verified = p.verifiedSimulated,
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
                                                LaunchedEffect(dest.storyId) { navigateBack() }
                                            } else {
                                                InteractiveStoryViewerScreen(
                                                    decks = storyDecks,
                                                    initialAccountIndex = initialAccountIdx,
                                                    initialSegmentIndex = initialSegmentIdx,
                                                    onClose = { navigateBack() },
                                                    onPinToHighlight = { id, title -> viewModel.pinStoryToHighlight(id, title) },
                                                    onDeleteOwnStory = { id -> viewModel.deleteOwnStory(id) },
                                                    onSendStoryReply = { persona, summary, reply ->
                                                        viewModel.sendStoryReplyOrReaction(persona, summary, reply)
                                                    },
                                                    onOpenPersonaProfile = { persona ->
                                                        navigateBack()
                                                        navigateTo(AppDestination.PersonaProfile(persona.id))
                                                    },
                                                    onOpenPersonaChat = { persona ->
                                                        viewModel.openChat(persona)
                                                        navigateBack()
                                                        navigateTo(AppDestination.ChatRoom(persona.id))
                                                    },
                                                    onReportStory = { storyId, reason ->
                                                        viewModel.reportContent(storyId, reason)
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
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
                                    CreateMenuOption.RECORD_VIDEO -> navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 1))
                                    CreateMenuOption.CREATE_REEL -> navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 2))
                                    CreateMenuOption.CREATE_STORY -> navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 3))
                                    CreateMenuOption.GO_LIVE -> navigateTo(AppDestination.GoLive)
                                    CreateMenuOption.SCHEDULE_POST -> navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 4))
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
                }
            }
        }
    }
}
