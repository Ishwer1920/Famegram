package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GuestSessionData
import com.example.data.GuestSessionManager
import com.example.ui.components.FloatingEditorialBottomDock
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCopper
import com.example.ui.theme.FameGramTheme
import kotlinx.coroutines.launch

private enum class GuestTab(val route: String) {
    HOME("home"),
    EXPLORE("explore"),
    REELS("reels"),
    PROFILE("profile")
}

/**
 * Full local Guest Mode shell (Phase 2) without requiring Gmail or `signInAnonymously()`.
 * Allows onboarding, browsing Home/Explore/Reels/Profile, and safe upgrade to Google Sign-In.
 */
@Composable
fun GuestModeFameGramApp(
    guestSession: GuestSessionData,
    guestManager: GuestSessionManager,
    onRequestLinkGoogleAccount: () -> Unit,
    onExitGuestToSignIn: () -> Unit
) {
    val profile = remember(guestSession) { guestSession.toPlayerProfile() }
    var activeTab by remember { mutableStateOf(GuestTab.HOME) }
    var upgradePromptFeature by remember { mutableStateOf<String?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    FameGramTheme(darkTheme = guestSession.darkMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            if (!guestSession.onboardingCompleted) {
                OnboardingScreen(
                    profile = profile,
                    onSaveStep = { step, displayName, username, _, _, country, bio, interests, contentPrefs, avatarKey, privateAccount, completed ->
                        guestManager.updateGuestProfile(
                            displayName = displayName,
                            username = username,
                            bio = bio,
                            avatarPreset = avatarKey,
                            countryRegion = country,
                            privateAccount = privateAccount,
                            interests = interests,
                            contentPreferences = contentPrefs,
                            onboardingStep = step.toLong(),
                            onboardingCompleted = completed
                        )
                    }
                )
            } else {
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    topBar = {
                        Surface(
                            color = BrandCopper.copy(alpha = 0.22f),
                            border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onRequestLinkGoogleAccount)
                                .testTag("guest_mode_upgrade_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CloudUpload,
                                        contentDescription = null,
                                        tint = BrandAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Guest Mode • Progress saved locally",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Link Google",
                                    color = BrandAmber,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    },
                    bottomBar = {
                        val dockItems = listOf(
                            Triple(
                                GuestTab.HOME.route,
                                if (activeTab == GuestTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                                activeTab == GuestTab.HOME
                            ),
                            Triple(
                                GuestTab.EXPLORE.route,
                                if (activeTab == GuestTab.EXPLORE) Icons.Filled.Search else Icons.Outlined.Search,
                                activeTab == GuestTab.EXPLORE
                            ),
                            Triple(
                                GuestTab.REELS.route,
                                if (activeTab == GuestTab.REELS) Icons.Filled.Movie else Icons.Outlined.Movie,
                                activeTab == GuestTab.REELS
                            ),
                            Triple(
                                GuestTab.PROFILE.route,
                                if (activeTab == GuestTab.PROFILE) Icons.Filled.Person else Icons.Outlined.Person,
                                activeTab == GuestTab.PROFILE
                            )
                        )
                        FloatingEditorialBottomDock(
                            items = dockItems,
                            onSelectRoute = { route ->
                                activeTab = GuestTab.entries.firstOrNull { it.route == route } ?: GuestTab.HOME
                            },
                            onOpenCreateMenu = {
                                upgradePromptFeature = "Publishing Posts, Stories & Going Live"
                            }
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        when (activeTab) {
                            GuestTab.HOME -> HomeFeedScreen(
                                profile = profile,
                                posts = emptyList(),
                                stories = emptyList(),
                                unreadNotifications = 0,
                                unreadDms = 0,
                                likedDirectoryPosts = emptySet(),
                                savedDirectoryPosts = emptySet(),
                                onOpenNotifications = { upgradePromptFeature = "Cloud Notifications" },
                                onOpenDms = { upgradePromptFeature = "AI Direct Messages & Group Chats" },
                                onOpenTasks = { upgradePromptFeature = "Creator Tasks & Rewards" },
                                onOpenCreateStory = { upgradePromptFeature = "Creating Stories" },
                                onOpenCreatePost = { upgradePromptFeature = "Publishing Posts" },
                                onOpenOwnStory = {},
                                onOpenPersonaProfile = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Viewing @${it.handle} — Link Google to DM or call creators.")
                                    }
                                },
                                onOpenPersonaStory = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Link Google to interact with stories & cloud replies.")
                                    }
                                },
                                onLikeOwnPost = {},
                                onSaveOwnPost = {},
                                onShareOwnPost = {},
                                onCommentOwnPost = { _, _ -> },
                                onDeleteOwnPost = {},
                                onToggleLikeDirectoryPost = {
                                    scope.launch { snackbarHostState.showSnackbar("Liked in Guest preview.") }
                                },
                                onToggleSaveDirectoryPost = {
                                    scope.launch { snackbarHostState.showSnackbar("Sign in with Google to sync saved posts.") }
                                },
                                onToggleFollowPersona = { persona ->
                                    guestManager.toggleGuestFollow(persona.id)
                                },
                                onOpenExplore = { activeTab = GuestTab.EXPLORE },
                                onOpenReels = { activeTab = GuestTab.REELS },
                                onOpenPremium = { upgradePromptFeature = "FameGram Monthly Plans & Cloud Sync" },
                                onReportContent = { _, _ -> },
                                onBlockAccount = { _, _ -> },
                                onOpenGoLive = { upgradePromptFeature = "Go Live Broadcasting" }
                            )

                            GuestTab.EXPLORE -> ExploreScreen(
                                profile = profile,
                                posts = emptyList(),
                                liveSessions = emptyList(),
                                onOpenPersonaProfile = {
                                    scope.launch { snackbarHostState.showSnackbar("Sign in with Google to view full creator profiles & DM.") }
                                },
                                onToggleFollowPersona = { persona -> guestManager.toggleGuestFollow(persona.id) },
                                onMessagePersona = { upgradePromptFeature = "AI Direct Messages" },
                                onOpenGoLive = { upgradePromptFeature = "Go Live Broadcasting" },
                                onUpdateDiscoveryPreferences = { _, _, _, _ -> },
                                onOpenPremium = { upgradePromptFeature = "FameGram Monthly Plans" }
                            )

                            GuestTab.REELS -> ReelsScreen(
                                profile = profile,
                                posts = emptyList(),
                                likedDirectoryPosts = emptySet(),
                                savedDirectoryPosts = emptySet(),
                                onCreateReel = { upgradePromptFeature = "Creating Reels" },
                                onLikeOwnReel = {},
                                onSaveOwnReel = {},
                                onShareOwnReel = {},
                                onCommentOwnReel = { _, _ -> },
                                onRecordReelWatchStats = { _, _, _ -> },
                                onToggleLikeDirectory = {
                                    scope.launch { snackbarHostState.showSnackbar("Liked Reel in Guest preview.") }
                                },
                                onToggleSaveDirectory = {
                                    scope.launch { snackbarHostState.showSnackbar("Sign in with Google to save Reels.") }
                                },
                                onOpenPersonaProfile = {
                                    scope.launch { snackbarHostState.showSnackbar("Sign in with Google to interact with @${it.handle}.") }
                                },
                                onReportContent = { _, _ -> },
                                onSwitchToFeed = { activeTab = GuestTab.HOME }
                            )

                            GuestTab.PROFILE -> ProfileScreen(
                                profile = profile,
                                posts = emptyList(),
                                stories = emptyList(),
                                savedDirectoryPostIds = emptySet(),
                                onOpenFollowers = { upgradePromptFeature = "Follower Analytics" },
                                onOpenEditProfile = { upgradePromptFeature = "Full Cloud Profile Customization" },
                                onOpenDashboard = { upgradePromptFeature = "Creator Studio Dashboard" },
                                onOpenTasks = { upgradePromptFeature = "Tasks & Rewards" },
                                onOpenSettings = { onRequestLinkGoogleAccount() },
                                onOpenPremium = { upgradePromptFeature = "FameGram Monthly Plans" },
                                onOpenStory = {},
                                onOpenPersonaProfile = {},
                                onDeletePost = {},
                                onOpenGoLive = { upgradePromptFeature = "Go Live Broadcasting" }
                            )
                        }
                    }
                }
            }
        }

        upgradePromptFeature?.let { featureName ->
            AlertDialog(
                onDismissRequest = { upgradePromptFeature = null },
                title = { Text("Link Google Account", fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("$featureName requires a Google account so your creator profile, posts, messages, and purchases sync safely to the cloud.")
                        Text(
                            text = "Your local Guest profile (@${guestSession.username}) will be preserved for migration when you sign in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            upgradePromptFeature = null
                            onRequestLinkGoogleAccount()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = BrandAmber),
                        modifier = Modifier.testTag("guest_upgrade_confirm_button")
                    ) {
                        Text("Sign In with Google", color = Color(0xFF141008), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        upgradePromptFeature = null
                    }) {
                        Text("Keep Exploring as Guest")
                    }
                }
            )
        }
    }
}
