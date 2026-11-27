package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.configureAppCheck
import com.example.data.AiChatRepository
import com.example.data.GameRepository
import com.example.engine.CelebrityCatalog
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.UiState
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutWithCleanup
import com.example.ui.components.MilestoneCelebrationDialog
import com.example.ui.components.SandboxUnlockedDialog
import com.example.ui.screens.CreateContentScreen
import com.example.ui.screens.CreatorDashboardScreen
import com.example.ui.screens.DirectMessageRoomScreen
import com.example.ui.screens.DirectMessagesInboxScreen
import com.example.ui.screens.EditProfileAndPreviewScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.FollowersAndFollowingScreen
import com.example.ui.screens.HomeFeedScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.PersonaProfileScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReelsScreen
import com.example.ui.screens.SettingsAndSandboxScreen
import com.example.ui.screens.StoryViewerScreen
import com.example.ui.screens.TasksAndRewardsScreen
import com.example.ui.theme.FameGramTheme
import com.example.viewmodel.GameViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent BEFORE UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            AppRoot()
        }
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
    data object Notifications : AppDestination
    data object Dashboard : AppDestination
    data object Tasks : AppDestination
    data object Settings : AppDestination
    data class Followers(val initialTab: Int) : AppDestination
    data class PersonaProfile(val personaId: String) : AppDestination
    data class EditProfile(val startPreview: Boolean) : AppDestination
    data class OwnStoryView(val story: CreatorStory) : AppDestination
    data class PersonaStoryView(val persona: DirectoryPersona) : AppDestination
}

@Composable
private fun AppRoot() {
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
                userEmail = user.email ?: "creator@famegram.app"
            )
        }
    }
}

@Composable
private fun AuthenticatedFameGramApp(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String
) {
    val context = LocalContext.current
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

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val posts by viewModel.posts.collectAsStateWithLifecycle()
    val stories by viewModel.stories.collectAsStateWithLifecycle()
    val followers by viewModel.followers.collectAsStateWithLifecycle()
    val chatThreads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val aiChatState by viewModel.aiChatState.collectAsStateWithLifecycle()
    val sponsorships by viewModel.sponsorships.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val notifications by viewModel.notifications.collectAsStateWithLifecycle()
    val isPublishing by viewModel.isPublishing.collectAsStateWithLifecycle()
    val celebrationMilestone by viewModel.celebrationMilestone.collectAsStateWithLifecycle()
    val sandboxUnlockedEvent by viewModel.sandboxUnlockedEvent.collectAsStateWithLifecycle()
    val likedDirPosts by viewModel.likedDirectoryPosts.collectAsStateWithLifecycle()
    val savedDirPosts by viewModel.savedDirectoryPosts.collectAsStateWithLifecycle()

    val isDarkTheme = (profileState as? UiState.Success)?.data?.darkMode ?: true
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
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

    fun navigateBack() {
        if (navStack.size > 1) {
            val popped = navStack.removeAt(navStack.lastIndex)
            if (popped is AppDestination.ChatRoom) {
                viewModel.closeChat()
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
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator()
                            Text("Loading your FameGram studio...", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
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
                                Button(
                                    onClick = { viewModel.retryProfileInit() }
                                ) {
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

                    androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val useRail = maxWidth >= 700.dp

                        Scaffold(
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (showMainChrome && !useRail) {
                                    NavigationBar {
                                        MainTab.entries.forEach { tab ->
                                            val selected = activeTab == tab
                                            NavigationBarItem(
                                                selected = selected,
                                                onClick = { navigateTo(AppDestination.Main(tab)) },
                                                icon = {
                                                    Icon(
                                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                        contentDescription = tab.label,
                                                        modifier = Modifier.size(24.dp)
                                                    )
                                                },
                                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                                modifier = Modifier.testTag("nav_${tab.route}")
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
                                if (showMainChrome && useRail) {
                                    NavigationRail {
                                        Spacer(modifier = Modifier.height(12.dp))
                                        MainTab.entries.forEach { tab ->
                                            val selected = activeTab == tab
                                            NavigationRailItem(
                                                selected = selected,
                                                onClick = { navigateTo(AppDestination.Main(tab)) },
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
                                                    onOpenOwnStory = { navigateTo(AppDestination.OwnStoryView(it)) },
                                                    onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                                    onOpenPersonaStory = { navigateTo(AppDestination.PersonaStoryView(it)) },
                                                    onLikeOwnPost = { viewModel.toggleLikeOwnPost(it) },
                                                    onSaveOwnPost = { viewModel.toggleSaveOwnPost(it) },
                                                    onShareOwnPost = { viewModel.shareOwnPost(it) },
                                                    onCommentOwnPost = { post, txt -> viewModel.addCommentToOwnPost(post, txt) },
                                                    onDeleteOwnPost = { viewModel.deleteOwnPost(it) },
                                                    onToggleLikeDirectoryPost = { viewModel.toggleLikeDirectoryPost(it) },
                                                    onToggleSaveDirectoryPost = { viewModel.toggleSaveDirectoryPost(it) },
                                                    onToggleFollowPersona = { viewModel.toggleFollowPersona(it) }
                                                )

                                                MainTab.EXPLORE -> ExploreScreen(
                                                    profile = profile,
                                                    onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) },
                                                    onToggleFollowPersona = { viewModel.toggleFollowPersona(it) },
                                                    onMessagePersona = { persona ->
                                                        viewModel.openChat(persona)
                                                        navigateTo(AppDestination.ChatRoom(persona.id))
                                                    }
                                                )

                                                MainTab.CREATE -> CreateContentScreen(
                                                    initialTab = dest.createInitialTab,
                                                    activeSponsorships = sponsorships,
                                                    isPublishing = isPublishing,
                                                    onPublishPost = { type, key, cap, tags, loc, tagged, audio, dealId ->
                                                        viewModel.publishPost(type, key, cap, tags, loc, tagged, audio, dealId)
                                                    },
                                                    onPublishStory = { type, key, text, sticker, music ->
                                                        viewModel.publishStory(type, key, text, sticker, music)
                                                    },
                                                    onNavigateAfterPublish = {
                                                        navigateTo(AppDestination.Main(MainTab.HOME))
                                                    }
                                                )

                                                MainTab.REELS -> ReelsScreen(
                                                    profile = profile,
                                                    posts = posts,
                                                    likedDirectoryPosts = likedDirPosts,
                                                    savedDirectoryPosts = savedDirPosts,
                                                    onCreateReel = { navigateTo(AppDestination.Main(MainTab.CREATE, createInitialTab = 1)) },
                                                    onLikeOwnReel = { viewModel.toggleLikeOwnPost(it) },
                                                    onSaveOwnReel = { viewModel.toggleSaveOwnPost(it) },
                                                    onShareOwnReel = { viewModel.shareOwnPost(it) },
                                                    onToggleLikeDirectory = { viewModel.toggleLikeDirectoryPost(it) },
                                                    onToggleSaveDirectory = { viewModel.toggleSaveDirectoryPost(it) },
                                                    onOpenPersonaProfile = { navigateTo(AppDestination.PersonaProfile(it.id)) }
                                                )

                                                MainTab.PROFILE -> ProfileScreen(
                                                    profile = profile,
                                                    posts = posts,
                                                    stories = stories,
                                                    onOpenFollowers = { tabIdx -> navigateTo(AppDestination.Followers(tabIdx)) },
                                                    onOpenEditProfile = { preview -> navigateTo(AppDestination.EditProfile(preview)) },
                                                    onOpenDashboard = { navigateTo(AppDestination.Dashboard) },
                                                    onOpenTasks = { navigateTo(AppDestination.Tasks) },
                                                    onOpenSettings = { navigateTo(AppDestination.Settings) },
                                                    onOpenStory = { navigateTo(AppDestination.OwnStoryView(it)) }
                                                )
                                            }
                                        }

                                        AppDestination.DmInbox -> DirectMessagesInboxScreen(
                                            threads = chatThreads,
                                            onBack = { navigateBack() },
                                            onOpenChat = { persona ->
                                                viewModel.openChat(persona)
                                                navigateTo(AppDestination.ChatRoom(persona.id))
                                            }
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
                                                onSendMessage = { msg -> viewModel.sendAiMessage(persona, msg) },
                                                onRetryFailed = { msg -> viewModel.sendAiMessage(persona, msg, isRetry = true) }
                                            )
                                        }

                                        AppDestination.Notifications -> NotificationsScreen(
                                            notifications = notifications,
                                            onBack = { navigateBack() },
                                            onMarkRead = { viewModel.markNotificationsRead() }
                                        )

                                        AppDestination.Dashboard -> CreatorDashboardScreen(
                                            profile = profile,
                                            posts = posts,
                                            sponsorships = sponsorships,
                                            onBack = { navigateBack() },
                                            onAcceptDeal = { viewModel.acceptSponsorship(it) },
                                            onDeclineDeal = { viewModel.declineSponsorship(it) },
                                            onRefreshOffers = { viewModel.refreshBrandOffers() }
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
                                            onBack = { navigateBack() },
                                            onToggleDarkMode = { viewModel.toggleDarkMode(it) },
                                            onSubmitSecretCode = { code, onErr -> viewModel.submitSandboxSecretCode(code, onErr) },
                                            onConfirmFollowerGenerator = { req -> viewModel.purchaseSandboxFollowers(req) },
                                            onSignOut = {
                                                signOutWithCleanup(credentialManager, scope)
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
                                                onOpenStory = { navigateTo(AppDestination.PersonaStoryView(persona)) }
                                            )
                                        }

                                        is AppDestination.EditProfile -> EditProfileAndPreviewScreen(
                                            profile = profile,
                                            postsCount = posts.size,
                                            startInPreview = dest.startPreview,
                                            onBack = { navigateBack() },
                                            onSave = { handle, name, bio, web, cat, av, theme, layout, verified ->
                                                viewModel.saveProfileCustomization(
                                                    handle, name, bio, web, cat, av, theme, layout, verified
                                                )
                                            }
                                        )

                                        is AppDestination.OwnStoryView -> StoryViewerScreen(
                                            handle = profile.username,
                                            initials = profile.displayName.take(2),
                                            avatarColorHex = "#E1306C",
                                            mediaKey = dest.story.mediaKey,
                                            overlayText = dest.story.overlayText,
                                            sticker = dest.story.sticker,
                                            musicTrack = dest.story.musicTrack,
                                            viewsCount = dest.story.viewsCount,
                                            reactionsCount = dest.story.reactionsCount,
                                            replies = dest.story.replies,
                                            ownStoryId = dest.story.id,
                                            highlightTitle = dest.story.highlightTitle,
                                            onClose = { navigateBack() },
                                            onPinToHighlight = { id, title -> viewModel.pinStoryToHighlight(id, title) }
                                        )

                                        is AppDestination.PersonaStoryView -> StoryViewerScreen(
                                            handle = dest.persona.handle,
                                            initials = dest.persona.initials,
                                            avatarColorHex = dest.persona.avatarColorHex,
                                            mediaKey = dest.persona.samplePostMediaKey,
                                            overlayText = dest.persona.sampleStoryText,
                                            sticker = "SIMULATED STORY",
                                            musicTrack = "Trending Creator Audio",
                                            viewsCount = (dest.persona.simulatedFollowers / 25L).coerceAtLeast(150L),
                                            reactionsCount = (dest.persona.simulatedFollowers / 200L).coerceAtLeast(24L),
                                            replies = listOf("its_riya|So inspiring!", "rohan.vlogs|Love this drop!"),
                                            ownStoryId = null,
                                            highlightTitle = "",
                                            onClose = { navigateBack() }
                                        )
                                    }
                                }
                            }
                        }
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
                }
            }
        }
    }
}
