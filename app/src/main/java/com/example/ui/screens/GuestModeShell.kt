package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddBox
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FlashHighlightItem
import com.example.data.GuestSessionData
import com.example.data.GuestSessionManager
import com.example.data.PromoCodeStore
import com.example.data.PromoRedeemOutcome
import com.example.engine.CreatorDifficultyEngine
import com.example.engine.DecayOutcome
import com.example.engine.DifficultyMode
import com.example.engine.EngagementRatioEngine
import com.example.engine.FollowerEvent
import com.example.engine.HateWaveResponse
import com.example.engine.MetricSnapshot
import com.example.engine.PerformanceAnalyticsEngine
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.ui.components.FloatingPrismBottomDock
import com.example.ui.components.HateWaveActionDialog
import com.example.ui.components.MediaArtwork
import com.example.ui.components.MomentumMeterGlassCard
import com.example.ui.components.WhileYouWereAwayGlassCard
import com.example.data.BusinessEmpireStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.WorkOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.runtime.rememberUpdatedState
import com.example.core.formatRelativeTime
import com.example.data.CreatorLifeStore
import com.example.data.LocalChatMessage
import com.example.data.LocalFeedStore
import com.example.data.LocalInboxThread
import com.example.data.LocalNotificationItem
import com.example.data.ScheduledLiveItem
import com.example.data.VerificationStatus
import com.example.engine.CreatorLifeEngine
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandGold
import com.example.ui.theme.BrandInstagramBlue
import com.example.ui.theme.CrystalPrismBackdrop
import com.example.ui.theme.FameGramTheme
import com.example.ui.theme.GlassVariant
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.PrismCyan
import com.example.ui.theme.PrismRose
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.pow

private enum class LocalTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "Pulse", Icons.Filled.Home, Icons.Outlined.Home),
    EXPLORE("explore", "Discover", Icons.Filled.Search, Icons.Outlined.Search),
    CREATE("create", "Create", Icons.Filled.AddBox, Icons.Outlined.AddBox),
    REELS("reels", "Motion", Icons.Filled.Movie, Icons.Outlined.Movie),
    PROFILE("profile", "Persona", Icons.Filled.Person, Icons.Outlined.Person)
}

private enum class LocalOverlay {
    NONE,
    PRO_REDEEM,
    SETTINGS,
    PROMO_ADMIN,
    FRAME_STUDIO,
    BUSINESS,
    ANALYTICS_SANDBOX,
    CONNECTIONS,
    NOTIFICATIONS,
    INBOX,
    LIVE_STUDIO,
    CREATOR_HUB
}

/**
 * Full local-first FameGram game shell — zero Google Sign-In, zero real-money payments.
 * Supports Instagram-style Home feed, Explore, Create (Post/Story/Reel), Reels playback,
 * Profile, Redeem Code Pro unlock (`famegramlife` + custom promo codes), and the minimal
 * DOB-gated Promo Code Admin Panel.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GuestModeFameGramApp(
    guestSession: GuestSessionData,
    guestManager: GuestSessionManager,
    @Suppress("UNUSED_PARAMETER") onRequestLinkGoogleAccount: () -> Unit = {},
    onExitGuestToSignIn: () -> Unit = {}
) {
    val context = LocalContext.current
    val promoStore = remember(context) { PromoCodeStore(context) }
    val businessStore = remember(context) { BusinessEmpireStore(context) }
    val feedStore = remember(context) { LocalFeedStore(context) }
    val lifeStore = remember(context) { CreatorLifeStore(context) }
    val wave2Store = remember(context) { com.example.data.CreatorExpansionWave2Store(context) }
    val wave3Store = remember(context) { com.example.data.CreatorExpansionWave3Store(context) }
    val businessState by businessStore.state.collectAsState()
    val lifeState by lifeStore.state.collectAsState()
    val wave2State by wave2Store.state.collectAsState()
    val wave3State by wave3Store.state.collectAsState()
    val profile = remember(guestSession) { guestSession.toPlayerProfile() }

    LaunchedEffect(guestSession.numberDisplayMode) {
        com.example.core.NumberDisplayFormatter.setModeById(guestSession.numberDisplayMode)
    }

    var activeTab by remember { mutableStateOf(LocalTab.HOME) }
    var createInitialTab by remember { mutableIntStateOf(0) }
    var overlay by remember { mutableStateOf(LocalOverlay.NONE) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showEditProfileDialog by remember { mutableStateOf(false) }
    var activeStoryViewerId by remember { mutableStateOf<String?>(null) }

    val localPosts = remember(feedStore) {
        mutableStateListOf<CreatorPost>().apply { addAll(feedStore.loadPosts()) }
    }
    val localStories = remember(feedStore) {
        mutableStateListOf<CreatorStory>().apply { addAll(feedStore.loadStories()) }
    }
    val flashHighlights = remember(feedStore) {
        mutableStateListOf<FlashHighlightItem>().apply { addAll(feedStore.loadHighlights()) }
    }
    var activePromotedPostIds by remember(feedStore) {
        mutableStateOf(feedStore.loadPromotedIds())
    }
    val notifications = remember(feedStore) {
        mutableStateListOf<LocalNotificationItem>().apply { addAll(feedStore.loadNotifications()) }
    }
    val inboxThreads = remember(feedStore) {
        mutableStateListOf<LocalInboxThread>().apply { addAll(feedStore.loadThreads()) }
    }
    val scheduledLives = remember(feedStore) {
        mutableStateListOf<ScheduledLiveItem>().apply { addAll(feedStore.loadScheduledLives()) }
    }

    val pushNotification: (String, String, String) -> Unit = { category, title, body ->
        val item = feedStore.makeNotification(category, title, body)
        notifications.add(0, item)
        if (notifications.size > 80) notifications.removeAt(notifications.lastIndex)
        feedStore.saveNotifications(notifications)
    }

    val maybeSpawnDmRequest: (Long) -> Unit = { followers ->
        val existingHandles = inboxThreads.map { it.handle }.toSet()
        val candidate = when {
            followers >= 100_000L && "kai.visuals" !in existingHandles ->
                LocalInboxThread(
                    id = "dm_kai_${UUID.randomUUID().toString().take(6)}",
                    handle = "kai.visuals",
                    displayName = "Kai Vale",
                    isVerified = true,
                    isRequest = true,
                    avatarColorHex = "#38BDF8",
                    messages = listOf(
                        LocalChatMessage(
                            id = "m_${UUID.randomUUID().toString().take(6)}",
                            senderHandle = "kai.visuals",
                            isFromPlayer = false,
                            text = "Yo! Loved your latest drop — down to collab on a Motion reel this week?",
                            timestampEpochMs = System.currentTimeMillis()
                        )
                    )
                )
            followers >= 1_000_000L && "elena.lux" !in existingHandles ->
                LocalInboxThread(
                    id = "dm_elena_${UUID.randomUUID().toString().take(6)}",
                    handle = "elena.lux",
                    displayName = "Elena Lux",
                    isVerified = true,
                    isRequest = true,
                    avatarColorHex = "#F59E0B",
                    messages = listOf(
                        LocalChatMessage(
                            id = "m_${UUID.randomUUID().toString().take(6)}",
                            senderHandle = "elena.lux",
                            isFromPlayer = false,
                            text = "Huge congrats on 1M+ Connections! Our brand team wants to sponsor your next launch.",
                            timestampEpochMs = System.currentTimeMillis()
                        )
                    )
                )
            followers >= 50L && "rohan.daily" !in existingHandles ->
                LocalInboxThread(
                    id = "dm_rohan_${UUID.randomUUID().toString().take(6)}",
                    handle = "rohan.daily",
                    displayName = "Rohan Sharma",
                    isVerified = false,
                    isRequest = true,
                    avatarColorHex = "#A78BFA",
                    messages = listOf(
                        LocalChatMessage(
                            id = "m_${UUID.randomUUID().toString().take(6)}",
                            senderHandle = "rohan.daily",
                            isFromPlayer = false,
                            text = "Big fan of your content! How do you edit your photos so clean?",
                            timestampEpochMs = System.currentTimeMillis()
                        )
                    )
                )
            followers >= 500L && "ananya.vlogs" !in existingHandles ->
                LocalInboxThread(
                    id = "dm_ananya_${UUID.randomUUID().toString().take(6)}",
                    handle = "ananya.vlogs",
                    displayName = "Ananya Verma",
                    isVerified = false,
                    isRequest = true,
                    avatarColorHex = "#34D399",
                    messages = listOf(
                        LocalChatMessage(
                            id = "m_${UUID.randomUUID().toString().take(6)}",
                            senderHandle = "ananya.vlogs",
                            isFromPlayer = false,
                            text = "Hey! Been watching since day one — please go On Air soon!",
                            timestampEpochMs = System.currentTimeMillis()
                        )
                    )
                )
            else -> null
        }
        if (candidate != null) {
            inboxThreads.add(0, candidate)
            feedStore.saveThreads(inboxThreads)
            val tag = if (candidate.isVerified) "Verified Request" else "Fan Request"
            pushNotification("Social", "$tag from @${candidate.handle}", candidate.messages.firstOrNull()?.text.orEmpty())
        }
    }

    var promoteTargetPost by remember { mutableStateOf<CreatorPost?>(null) }
    var likedDirPosts by remember { mutableStateOf(setOf<String>()) }
    var savedDirPosts by remember { mutableStateOf(setOf<String>()) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val difficultyMode = remember(guestSession.difficultyMode) {
        DifficultyMode.fromId(guestSession.difficultyMode)
    }
    val recentEvents = remember(guestSession.recentEventsJson) {
        FollowerEvent.decodeList(guestSession.recentEventsJson)
    }
    var lastDelta by remember { mutableLongStateOf(0L) }
    var lastReason by remember { mutableStateOf("") }
    var showDeltaPill by remember { mutableStateOf(false) }
    var pendingDecayOutcome by remember { mutableStateOf<DecayOutcome?>(null) }
    var pendingHateWave by remember { mutableStateOf<Pair<Long, List<String>>?>(null) }

    val triggerDeltaFeedback: (Long, String) -> Unit = { delta, reason ->
        lastDelta = delta
        lastReason = reason
        showDeltaPill = true
    }

    LaunchedEffect(showDeltaPill, lastDelta) {
        if (showDeltaPill) {
            delay(3200)
            showDeltaPill = false
        }
    }

    // Evaluate real inactivity decay when launching or resuming after a break
    LaunchedEffect(guestSession.guestId, guestSession.onboardingCompleted) {
        if (!guestSession.onboardingCompleted) return@LaunchedEffect
        val now = System.currentTimeMillis()
        if (guestSession.lastPostEpochMs <= 0L && guestSession.lastDecayCheckEpochMs <= 0L) {
            guestManager.touchDecayCheck(now)
            return@LaunchedEffect
        }
        val outcome = CreatorDifficultyEngine.evaluateInactivityDecay(
            currentFollowers = guestSession.followerCount,
            currentMomentum = guestSession.momentumScore,
            lastPostEpochMs = guestSession.lastPostEpochMs,
            lastDecayCheckEpochMs = guestSession.lastDecayCheckEpochMs,
            nowEpochMs = now,
            difficulty = difficultyMode
        )
        if (outcome != null) {
            guestManager.applyFollowerOutcome(
                newFollowerCount = outcome.newFollowerCount,
                newMomentumScore = outcome.newMomentumScore,
                lastDecayCheckEpochMs = now,
                event = outcome.event
            )
            guestManager.recordMetricEvent(
                connectionsDelta = -outcome.lostFollowers,
                isNegative = true,
                timestampEpochMs = now
            )
            triggerDeltaFeedback(-outcome.lostFollowers, outcome.headline)
            pushNotification("Backlash", outcome.headline, "Lost ${outcome.lostFollowers} Connections while inactive.")
            pendingDecayOutcome = outcome
        } else {
            guestManager.touchDecayCheck(now)
        }
    }

    // Live + catch-up growth ticker: fresh 0-stat Moments/Motion/Flashes climb realistically.
    // Celebrity pacing: 1M+ creators surge visibly in real time and catch up ~50% within 1 hour of closing/reopening.
    val currentFollowers by rememberUpdatedState(guestSession.followerCount)
    val currentPromotedIds by rememberUpdatedState(activePromotedPostIds)
    LaunchedEffect(guestSession.guestId, guestSession.onboardingCompleted) {
        if (!guestSession.onboardingCompleted) return@LaunchedEffect
        var tickCount = 0
        while (true) {
            val now = System.currentTimeMillis()
            val followers = currentFollowers
            val promotedSnapshot = currentPromotedIds
            var totalConnGain = 0L
            var totalSparksGain = 0L
            var totalEchoesGain = 0L
            var totalAmplifyGain = 0L
            var totalReachGain = 0L
            var postsDirty = false
            var storiesDirty = false

            fun computeStep(remaining: Long, elapsedSec: Long, isPromoted: Boolean, isViews: Boolean): Long {
                if (remaining <= 0L) return 0L
                val effSec = elapsedSec.coerceIn(4L, 86_400L)
                val frac = if (effSec >= 60L) {
                    val halfLifeSec = when {
                        isPromoted -> 1_800.0
                        followers >= 500_000L -> 3_600.0 // 50% in ~1 hour!
                        followers >= 50_000L -> 5_400.0
                        else -> 7_200.0
                    }
                    1.0 - 0.5.pow(effSec.toDouble() / halfLifeSec)
                } else {
                    val base = when {
                        followers >= 500_000L -> 0.014
                        followers >= 50_000L -> 0.012
                        followers >= 1_000L -> 0.010
                        else -> 0.08
                    }
                    (base * (effSec / 4.0) * if (isPromoted) 2.6 else 1.0).coerceAtMost(0.45)
                }
                val raw = (remaining * frac).toLong()
                return when {
                    followers < 500L -> minOf(remaining, maxOf(1L, raw.coerceAtMost(if (isPromoted) 16L else if (isViews) 5L else 2L)))
                    else -> minOf(remaining, maxOf(1L, raw))
                }
            }

            for (i in localPosts.indices) {
                val post = localPosts[i]
                val isPromoted = post.id in promotedSnapshot
                val remViews = (post.targetViews - post.viewsCount).coerceAtLeast(0L)
                val remLikes = (post.targetLikes - post.likesCount).coerceAtLeast(0L)
                val remComments = (post.targetComments - post.commentsCount).coerceAtLeast(0L)
                val remShares = (post.targetShares - post.sharesCount).coerceAtLeast(0L)
                val remFollowers = post.targetFollowers.coerceAtLeast(0L)
                if (remViews == 0L && remLikes == 0L && remComments == 0L && remShares == 0L && remFollowers == 0L) continue

                val anchor = if (post.lastSimulatedEpochMs > 0L) post.lastSimulatedEpochMs else post.publishedEpochMs
                val elapsedSec = if (anchor > 0L) ((now - anchor) / 1_000L).coerceAtLeast(4L) else 4L

                val dv = computeStep(remViews, elapsedSec, isPromoted, isViews = true)
                val nextViews = post.viewsCount + dv
                val dl = if (remLikes > 0L && nextViews >= 2L) computeStep(remLikes, elapsedSec, isPromoted, isViews = false) else 0L
                val dc = if (remComments > 0L && nextViews >= 3L) computeStep(remComments, elapsedSec, isPromoted, isViews = false) else 0L
                val ds = if (remShares > 0L && nextViews >= 4L) computeStep(remShares, elapsedSec, isPromoted, isViews = false) else 0L
                val df = if (remFollowers > 0L && (isPromoted || nextViews >= 5L)) computeStep(remFollowers, elapsedSec, isPromoted, isViews = false) else 0L

                val nextComments = if (dc > 0L && post.sampleComments.size < 6) {
                    val starterPool = listOf(
                        "@aria_lens: Clean shot!",
                        "@dev_frames: Nice vibe on this one.",
                        "@mira.travels: Loving the aesthetic!",
                        "@kai.visuals: Instant classic drop!",
                        "@nova.studio: The lighting hits hard.",
                        "@rohan.daily: Huge W for this drop!"
                    )
                    (post.sampleComments + starterPool.filterNot { it in post.sampleComments }.take(dc.coerceAtMost(2L).toInt())).take(8)
                } else {
                    post.sampleComments
                }

                localPosts[i] = post.copy(
                    viewsCount = nextViews,
                    likesCount = post.likesCount + dl,
                    commentsCount = post.commentsCount + dc,
                    sharesCount = post.sharesCount + ds,
                    targetFollowers = (post.targetFollowers - df).coerceAtLeast(0L),
                    sampleComments = nextComments,
                    lastSimulatedEpochMs = now
                )
                totalReachGain += dv
                totalSparksGain += dl
                totalEchoesGain += dc
                totalAmplifyGain += ds
                totalConnGain += df
                postsDirty = true
            }

            // Story / Flash growth — NO 120L cap! Scales smoothly with Connections.
            for (i in localStories.indices) {
                val st = localStories[i]
                val desiredViews = when {
                    followers <= 0L -> 3L
                    followers < 1_000L -> maxOf(4L, followers / 2L)
                    else -> maxOf(10L, (followers * 0.48).toLong())
                }
                if (st.viewsCount < desiredViews) {
                    val rem = desiredViews - st.viewsCount
                    val dv = computeStep(rem, 4L, isPromoted = false, isViews = true)
                    val dl = if (dv > 0L && st.reactionsCount < (st.viewsCount + dv) / 2L) {
                        maxOf(1L, (dv * 0.28).toLong())
                    } else 0L
                    val nextViewers = if (st.viewers.size < 16) {
                        (st.viewers + EngagementRatioEngine.pickSampleViewers(1)).distinct()
                    } else st.viewers
                    localStories[i] = st.copy(
                        viewsCount = st.viewsCount + dv,
                        reactionsCount = (st.reactionsCount + dl).coerceAtMost(st.viewsCount + dv),
                        viewers = nextViewers
                    )
                    totalReachGain += dv
                    totalSparksGain += dl
                    storiesDirty = true
                }
            }

            if (postsDirty) feedStore.savePosts(localPosts)
            if (storiesDirty) feedStore.saveStories(localStories)

            if (totalConnGain > 0L) {
                guestManager.addFollowers(totalConnGain)
                triggerDeltaFeedback(totalConnGain, "Organic Growth")
            }
            if (totalReachGain > 0L || totalSparksGain > 0L || totalEchoesGain > 0L || totalAmplifyGain > 0L || totalConnGain > 0L) {
                guestManager.recordMetricEvent(
                    connectionsDelta = totalConnGain,
                    sparksDelta = totalSparksGain,
                    echoesDelta = totalEchoesGain,
                    amplifyDelta = totalAmplifyGain,
                    reachDelta = totalReachGain,
                    timestampEpochMs = now
                )
            }

            tickCount++
            if (tickCount == 2 || tickCount % 18 == 0) {
                maybeSpawnDmRequest(followers)
            }
            // Creator Life heartbeat: auto-publish due queued posts, tick stock market, advance deal deliverables & trophies
            if (tickCount % 3 == 0) {
                val curLife = lifeStore.state.value
                val duePosts = curLife.scheduledPosts.filter { !it.published && it.publishAtEpochMs <= now }
                if (duePosts.isNotEmpty()) {
                    duePosts.forEach { sp ->
                        val recentCnt = PerformanceAnalyticsEngine.countRecentPosts24h(guestSession.recentPostTimestampsCsv, now)
                        val tgs = EngagementRatioEngine.computeOrganicGrowthTargets(followers, isReel = sp.mediaType == "REEL", isViral = true, recentPostsCount24h = recentCnt)
                        localPosts.add(0, CreatorPost(
                            id = "sched_${UUID.randomUUID().toString().take(8)}",
                            userId = profile.userId,
                            mediaType = sp.mediaType,
                            mediaKey = sp.mediaKey,
                            caption = sp.caption,
                            targetLikes = tgs.targetLikes,
                            targetComments = tgs.targetComments,
                            targetShares = tgs.targetShares,
                            targetViews = tgs.targetViews,
                            targetFollowers = tgs.targetFollowers,
                            authorHandle = profile.username,
                            authorDisplayName = profile.displayName,
                            publishedEpochMs = now,
                            lastSimulatedEpochMs = now
                        ))
                        pushNotification("Growth", "Scheduled Moment Live", sp.caption.take(50))
                    }
                    feedStore.savePosts(localPosts)
                }
                val netWorth = CreatorLifeEngine.computeNetWorth(guestSession.coins, curLife)
                lifeStore.update { s ->
                    val nextStocks = if (tickCount % 6 == 0) CreatorLifeEngine.tickStocks(s.stocks, difficultyMode) else s.stocks
                    val nextDeals = if (totalReachGain > 0L) s.deals.map { d ->
                        if (d.status == "ACTIVE") d.copy(progressViews = (d.progressViews + totalReachGain).coerceAtMost(d.targetViews)) else d
                    } else s.deals
                    val nextTrophies = CreatorLifeEngine.evaluateTrophies(
                        trophies = s.trophies,
                        followers = followers,
                        coins = guestSession.coins,
                        netWorth = netWorth,
                        posts = s.totalPostsTracked,
                        lives = s.totalLivesTracked,
                        dealsCompleted = s.totalDealsCompleted,
                        staffCount = s.staff.size,
                        estatesOwned = s.estates.count { it.owned },
                        vehiclesOwned = s.vehicles.count { it.owned },
                        isVerified = s.verificationStatus == VerificationStatus.VERIFIED,
                        level = s.level,
                        streakDays = maxOf(guestSession.streakDays, s.dailyStreak)
                    )
                    val nextEnergy = if (tickCount % 9 == 0) (s.energy + if (QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)) 3 else 1).coerceAtMost(100) else s.energy
                    s.copy(
                        stocks = nextStocks,
                        deals = nextDeals,
                        scheduledPosts = if (duePosts.isNotEmpty()) s.scheduledPosts.map { p -> if (duePosts.any { it.id == p.id }) p.copy(published = true) else p } else s.scheduledPosts,
                        trophies = nextTrophies,
                        energy = nextEnergy,
                        isBurnedOut = if (nextEnergy >= 35) false else s.isBurnedOut,
                        lastTickEpochMs = now
                    )
                }
            }
            // Automatic Business Hub live Views, Showcase Hype & Auto-Sales every tick!
            val isProTick = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
            val bizTick = businessStore.tickBusinessEmpire(followerCount = followers, isPro = isProTick)
            if (bizTick.earnedCoins > 0L) {
                guestManager.addCoins(bizTick.earnedCoins)
            }
            if (bizTick.bonusFollowers > 0L) {
                guestManager.addFollowers(bizTick.bonusFollowers)
            }
            bizTick.soldOutNames.forEach { name ->
                pushNotification("Business", "Product Sold Out!", "$name sold out — restock or enable Unlimited Stock!")
            }
            // Wave 2 passive market, rental & pop-up store tick
            if (tickCount % 3 == 0) {
                val (nextWave2, passiveCoins) = com.example.engine.CreatorExpansionWave2Engine.stepMarketAndRentals(wave2Store.state.value)
                wave2Store.update { nextWave2 }
                if (passiveCoins > 0L) {
                    guestManager.addCoins(passiveCoins)
                }
            }
            delay(4_000L)
        }
    }

    val themeMode = if (guestSession.darkMode) ThemeMode.OBSIDIAN_BLACK else ThemeMode.EDITORIAL_WHITE

    val handleRedeemCode: (String, (String) -> Unit) -> Unit = { code, onErr ->
        when (val outcome = promoStore.redeem(code, profile.userId, profile.premiumExpiresAtEpochMs)) {
            is PromoRedeemOutcome.Success -> {
                guestManager.unlockPro(outcome.expiresAtEpochMs, "REDEEM_CODE")
                scope.launch { snackbarHostState.showSnackbar(outcome.message) }
            }
            is PromoRedeemOutcome.Failure -> {
                onErr(outcome.message)
            }
        }
    }

    FameGramTheme(themeMode = themeMode) {
        CrystalPrismBackdrop(
            modifier = Modifier.fillMaxSize()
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
                BackHandler(enabled = overlay != LocalOverlay.NONE) {
                    overlay = if (overlay == LocalOverlay.PROMO_ADMIN) LocalOverlay.SETTINGS else LocalOverlay.NONE
                }

                when (overlay) {
                    LocalOverlay.PRO_REDEEM -> {
                        PremiumMembershipScreen(
                            profile = profile,
                            onBack = { overlay = LocalOverlay.NONE },
                            onRedeemAccessCode = handleRedeemCode,
                            onOpenFrameStudio = { overlay = LocalOverlay.FRAME_STUDIO },
                            onOpenPromoAdmin = { overlay = LocalOverlay.PROMO_ADMIN }
                        )
                    }

                    LocalOverlay.PROMO_ADMIN -> {
                        PromoCodeAdminScreen(
                            promoStore = promoStore,
                            onBack = { overlay = LocalOverlay.SETTINGS }
                        )
                    }

                    LocalOverlay.BUSINESS -> {
                        BusinessEmpireScreen(
                            businessState = businessState,
                            businessStore = businessStore,
                            coins = guestSession.coins,
                            followerCount = guestSession.followerCount,
                            isPro = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile),
                            onCoinsDelta = { delta -> guestManager.addCoins(delta) },
                            onFollowersDelta = { delta ->
                                guestManager.addFollowers(delta)
                                triggerDeltaFeedback(delta, "Brand Growth")
                            },
                            onOpenProRedeem = { overlay = LocalOverlay.PRO_REDEEM },
                            onPromoteToFeed = { product ->
                                val now = System.currentTimeMillis()
                                val recentCount = PerformanceAnalyticsEngine.countRecentPosts24h(guestSession.recentPostTimestampsCsv, now)
                                val targets = EngagementRatioEngine.computeOrganicGrowthTargets(
                                    followerCount = guestSession.followerCount,
                                    isViral = true,
                                    isSponsored = true,
                                    recentPostsCount24h = recentCount
                                )
                                val captionText = if (product.isPreLaunch && product.launchDateLabel.isNotBlank()) {
                                    "Pre-order hype: ${product.name} (${product.category.displayName}) — Launching ${product.launchDateLabel}! Reserve early at ${product.retailPrice} coins. #preorder #launch #brand #famegram"
                                } else {
                                    "Official drop live now: ${product.name} (${product.category.displayName}) — ${product.retailPrice} coins! #brand #drop #famegram"
                                }
                                val promoPost = CreatorPost(
                                    id = "promo_${UUID.randomUUID().toString().take(8)}",
                                    userId = profile.userId,
                                    mediaType = "PHOTO",
                                    mediaKey = product.resolvedImageKey(),
                                    caption = captionText,
                                    sponsoredBrand = product.name,
                                    likesCount = 0L,
                                    commentsCount = 0L,
                                    sharesCount = 0L,
                                    viewsCount = 0L,
                                    targetLikes = targets.targetLikes,
                                    targetComments = targets.targetComments,
                                    targetShares = targets.targetShares,
                                    targetViews = targets.targetViews,
                                    targetFollowers = targets.targetFollowers,
                                    sampleComments = emptyList(),
                                    authorHandle = profile.username,
                                    authorDisplayName = profile.displayName,
                                    publishedEpochMs = now,
                                    lastSimulatedEpochMs = now
                                )
                                localPosts.add(0, promoPost)
                                feedStore.savePosts(localPosts)
                                guestManager.recordPostPublished(now)
                                pushNotification(
                                    "Business",
                                    if (product.isPreLaunch) "Teaser Live: ${product.name}" else "Drop Promoted: ${product.name}",
                                    if (product.isPreLaunch) "Launching ${product.launchDateLabel} — posted to Pulse!" else "Featured on your Pulse feed!"
                                )
                                overlay = LocalOverlay.NONE
                                activeTab = LocalTab.HOME
                                scope.launch {
                                    snackbarHostState.showSnackbar("Sponsored Moment for ${product.name} published! Reach will grow live.")
                                }
                            },
                            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            onBack = { overlay = LocalOverlay.NONE }
                        )
                    }

                    LocalOverlay.CONNECTIONS -> {
                        FollowersAndFollowingScreen(
                            initialTab = 0,
                            profile = profile,
                            persistedFollowers = emptyList(),
                            onBack = { overlay = LocalOverlay.NONE },
                            onOpenPersonaProfile = { persona ->
                                scope.launch { snackbarHostState.showSnackbar("@${persona.handle}") }
                            },
                            onToggleFollowPersona = { persona ->
                                guestManager.toggleGuestFollow(persona.id)
                            }
                        )
                    }

                    LocalOverlay.NOTIFICATIONS -> {
                        LocalNotificationsScreen(
                            notifications = notifications,
                            onMarkAllRead = {
                                for (i in notifications.indices) {
                                    notifications[i] = notifications[i].copy(read = true)
                                }
                                feedStore.saveNotifications(notifications)
                            },
                            onClearAll = {
                                notifications.clear()
                                feedStore.saveNotifications(notifications)
                            },
                            onBack = {
                                overlay = LocalOverlay.NONE
                                activeTab = LocalTab.HOME
                            }
                        )
                    }

                    LocalOverlay.INBOX -> {
                        LocalInboxScreen(
                            threads = inboxThreads,
                            onAcceptRequest = { threadId ->
                                val idx = inboxThreads.indexOfFirst { it.id == threadId }
                                if (idx >= 0) {
                                    inboxThreads[idx] = inboxThreads[idx].copy(isRequest = false)
                                    feedStore.saveThreads(inboxThreads)
                                }
                            },
                            onDeclineRequest = { threadId ->
                                inboxThreads.removeAll { it.id == threadId }
                                feedStore.saveThreads(inboxThreads)
                            },
                            onSendReply = { threadId, text ->
                                val idx = inboxThreads.indexOfFirst { it.id == threadId }
                                if (idx >= 0 && text.isNotBlank()) {
                                    val t = inboxThreads[idx]
                                    val nextMsgs = t.messages + LocalChatMessage(
                                        id = "m_${UUID.randomUUID().toString().take(8)}",
                                        senderHandle = profile.username,
                                        isFromPlayer = true,
                                        text = text.trim(),
                                        timestampEpochMs = System.currentTimeMillis()
                                    )
                                    inboxThreads[idx] = t.copy(isRequest = false, messages = nextMsgs)
                                    feedStore.saveThreads(inboxThreads)
                                }
                            },
                            onBack = {
                                overlay = LocalOverlay.NONE
                                activeTab = LocalTab.HOME
                            }
                        )
                    }

                    LocalOverlay.LIVE_STUDIO -> {
                        LocalLiveStudioScreen(
                            displayName = profile.displayName.ifBlank { "Creator" },
                            username = profile.username.ifBlank { "creator" },
                            followerCount = guestSession.followerCount,
                            scheduledLives = scheduledLives,
                            onScheduleLive = { item ->
                                scheduledLives.add(0, item)
                                feedStore.saveScheduledLives(scheduledLives)
                                pushNotification("Live", "Live Scheduled: ${item.title}", "Set for ${item.dateLabel}. Promote on Pulse to build hype!")
                                scope.launch { snackbarHostState.showSnackbar("Scheduled \"${item.title}\" for ${item.dateLabel}!") }
                            },
                            onPromoteScheduledLive = { item ->
                                val idx = scheduledLives.indexOfFirst { it.id == item.id }
                                if (idx >= 0) {
                                    scheduledLives[idx] = scheduledLives[idx].copy(
                                        promotedOnFeed = true,
                                        hypeMultiplier = (scheduledLives[idx].hypeMultiplier + 0.45f).coerceAtMost(2.2f)
                                    )
                                    feedStore.saveScheduledLives(scheduledLives)
                                }
                                val now = System.currentTimeMillis()
                                val recentCount = PerformanceAnalyticsEngine.countRecentPosts24h(guestSession.recentPostTimestampsCsv, now)
                                val targets = EngagementRatioEngine.computeOrganicGrowthTargets(
                                    followerCount = guestSession.followerCount,
                                    isViral = true,
                                    recentPostsCount24h = recentCount
                                )
                                localPosts.add(
                                    0,
                                    CreatorPost(
                                        id = "livepromo_${UUID.randomUUID().toString().take(8)}",
                                        userId = profile.userId,
                                        mediaType = "PHOTO",
                                        mediaKey = "avatar_studio_01",
                                        caption = "Going ON AIR: \"${item.title}\" on ${item.dateLabel}! Set your reminder & tap in live. #onair #live #famegram",
                                        likesCount = 0L,
                                        commentsCount = 0L,
                                        sharesCount = 0L,
                                        viewsCount = 0L,
                                        targetLikes = targets.targetLikes,
                                        targetComments = targets.targetComments,
                                        targetShares = targets.targetShares,
                                        targetViews = targets.targetViews,
                                        targetFollowers = targets.targetFollowers,
                                        authorHandle = profile.username,
                                        authorDisplayName = profile.displayName,
                                        publishedEpochMs = now,
                                        lastSimulatedEpochMs = now
                                    )
                                )
                                feedStore.savePosts(localPosts)
                                guestManager.recordPostPublished(now)
                                pushNotification("Live", "Hype Posted: ${item.title}", "Crowd multiplier boosted! Going live ${item.dateLabel}.")
                                scope.launch { snackbarHostState.showSnackbar("Live announcement posted to Pulse! Crowd hype boosted.") }
                            },
                            onLiveEnded = { peakViewers, newConnections, earnedCoins, earnedSparks, title ->
                                val now = System.currentTimeMillis()
                                if (newConnections > 0L) {
                                    guestManager.addFollowers(newConnections)
                                    triggerDeltaFeedback(newConnections, "Live Broadcast")
                                }
                                if (earnedCoins > 0L) {
                                    guestManager.addCoins(earnedCoins)
                                }
                                guestManager.recordMetricEvent(
                                    connectionsDelta = newConnections,
                                    sparksDelta = earnedSparks,
                                    reachDelta = peakViewers,
                                    timestampEpochMs = now
                                )
                                lifeStore.update { s ->
                                    val base = s.copy(
                                        totalLivesTracked = s.totalLivesTracked + 1L,
                                        energy = (s.energy - 8).coerceAtLeast(0),
                                        isBurnedOut = s.energy - 8 <= 10
                                    )
                                    val withLedger = if (earnedCoins > 0L) lifeStore.addLedgerAndLog(base, "Live", "Live broadcast: $title", earnedCoins, "Hosted Live: $title", "Peak $peakViewers viewers") else base
                                    lifeStore.grantXp(lifeStore.advanceQuest(withLedger, "LIVE"), 60)
                                }
                                pushNotification(
                                    "Live",
                                    "Live Ended: $title",
                                    "Peak $peakViewers viewers • +$newConnections Connections • +$earnedCoins coins • +$earnedSparks Sparks"
                                )
                                overlay = LocalOverlay.NONE
                                activeTab = LocalTab.HOME
                                scope.launch {
                                    snackbarHostState.showSnackbar("On Air wrapped! Peak $peakViewers viewers, +$earnedCoins coins.")
                                }
                            },
                            onBack = { overlay = LocalOverlay.NONE }
                        )
                    }

                    LocalOverlay.CREATOR_HUB -> {
                        val isProActive = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
                        CreatorHubScreen(
                            profile = profile,
                            coins = guestSession.coins,
                            followerCount = guestSession.followerCount,
                            streakDays = guestSession.streakDays,
                            difficulty = difficultyMode,
                            isPro = isProActive,
                            lifeState = lifeState,
                            lifeStore = lifeStore,
                            wave2State = wave2State,
                            wave2Store = wave2Store,
                            wave3State = wave3State,
                            wave3Store = wave3Store,
                            businessLifetimeRev = businessState.lifetimeRevenue,
                            posts = localPosts,
                            onSetNumberDisplayMode = { modeId ->
                                guestManager.setNumberDisplayMode(modeId)
                            },
                            onCoinsDelta = { delta, category, desc ->
                                guestManager.addCoins(delta)
                                lifeStore.update { s -> lifeStore.addLedgerAndLog(s, category, desc, delta) }
                            },
                            onFollowersDelta = { delta, reason ->
                                guestManager.addFollowers(delta)
                                triggerDeltaFeedback(delta, reason)
                                guestManager.recordMetricEvent(connectionsDelta = delta, isNegative = delta < 0L)
                            },
                            onPublishMoment = { caption, mediaType, mediaKey, isViral ->
                                val now = System.currentTimeMillis()
                                val recentCount = PerformanceAnalyticsEngine.countRecentPosts24h(guestSession.recentPostTimestampsCsv, now)
                                val tgs = EngagementRatioEngine.computeOrganicGrowthTargets(
                                    followerCount = guestSession.followerCount,
                                    isReel = mediaType == "REEL",
                                    isViral = isViral,
                                    recentPostsCount24h = recentCount
                                )
                                val boostMult = CreatorLifeEngine.teamReachMultiplier(lifeState.staff, lifeState.gear)
                                localPosts.add(0, CreatorPost(
                                    id = "hub_${UUID.randomUUID().toString().take(8)}",
                                    userId = profile.userId,
                                    mediaType = mediaType,
                                    mediaKey = mediaKey,
                                    caption = caption,
                                    targetLikes = (tgs.targetLikes * boostMult).toLong(),
                                    targetComments = (tgs.targetComments * boostMult).toLong(),
                                    targetShares = (tgs.targetShares * boostMult).toLong(),
                                    targetViews = (tgs.targetViews * boostMult).toLong(),
                                    targetFollowers = (tgs.targetFollowers * boostMult).toLong(),
                                    viralBoost = isViral,
                                    authorHandle = profile.username,
                                    authorDisplayName = profile.displayName,
                                    publishedEpochMs = now,
                                    lastSimulatedEpochMs = now
                                ))
                                feedStore.savePosts(localPosts)
                                guestManager.recordPostPublished(now)
                                lifeStore.update { s ->
                                    val next = s.copy(totalPostsTracked = s.totalPostsTracked + 1L, energy = (s.energy - 5).coerceAtLeast(0))
                                    lifeStore.grantXp(lifeStore.advanceQuest(next, "POST"), 25)
                                }
                            },
                            onOpenLiveStudio = { overlay = LocalOverlay.LIVE_STUDIO },
                            onOpenProRedeem = { overlay = LocalOverlay.PRO_REDEEM },
                            onOpenCreateStory = {
                                overlay = LocalOverlay.NONE
                                createInitialTab = 2
                                activeTab = LocalTab.CREATE
                            },
                            onMessage = { msg -> scope.launch { snackbarHostState.showSnackbar(msg) } },
                            onBack = { overlay = LocalOverlay.NONE }
                        )
                    }

                    LocalOverlay.ANALYTICS_SANDBOX -> {
                        val shortId = remember(profile.userId) {
                            val digits = kotlin.math.abs(profile.userId.hashCode()) % 900_000 + 100_000
                            "FG-$digits"
                        }
                        val totalSparks = remember(localPosts.size, localPosts.sumOf { it.likesCount }) {
                            localPosts.sumOf { it.likesCount }
                        }
                        val metricSnapshots = remember(guestSession.metricsHistoryJson) {
                            MetricSnapshot.decodeList(guestSession.metricsHistoryJson)
                        }
                        val recentPosts24h = remember(guestSession.recentPostTimestampsCsv) {
                            PerformanceAnalyticsEngine.countRecentPosts24h(guestSession.recentPostTimestampsCsv)
                        }
                        val isProActive = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
                        CreatorAnalyticsSandboxScreen(
                            creatorId = shortId,
                            followerCount = guestSession.followerCount,
                            coins = guestSession.coins,
                            lastDelta = lastDelta,
                            lastReason = lastReason,
                            showDeltaPill = showDeltaPill,
                            momentumScore = guestSession.momentumScore,
                            streakDays = guestSession.streakDays,
                            hoursSinceLastPost = CreatorDifficultyEngine.hoursSince(
                                guestSession.lastPostEpochMs,
                                System.currentTimeMillis()
                            ),
                            difficultyMode = difficultyMode,
                            recentEvents = recentEvents,
                            momentsCount = localPosts.size,
                            totalSparks = totalSparks,
                            homeRegion = profile.countryRegion.ifBlank { "Global" },
                            isPro = isProActive,
                            onOpenProRedeem = { overlay = LocalOverlay.PRO_REDEEM },
                            metricSnapshots = metricSnapshots,
                            recentPostsCount24h = recentPosts24h,
                            onOpenFrameStudio = { overlay = LocalOverlay.FRAME_STUDIO },
                            onSelectDifficulty = { mode ->
                                guestManager.setDifficultyMode(mode.id)
                                scope.launch {
                                    snackbarHostState.showSnackbar("Switched to ${mode.displayName} mode")
                                }
                            },
                            onSandboxAddFollowers = { amt, label ->
                                if (!isProActive) {
                                    overlay = LocalOverlay.PRO_REDEEM
                                    return@CreatorAnalyticsSandboxScreen
                                }
                                val now = System.currentTimeMillis()
                                val nextFol = (guestSession.followerCount + amt).coerceAtLeast(0L)
                                val ev = FollowerEvent(
                                    id = "sb_$now",
                                    delta = amt,
                                    reason = label,
                                    type = com.example.engine.FollowerEventType.GAIN,
                                    timestampEpochMs = now
                                )
                                guestManager.applyFollowerOutcome(
                                    newFollowerCount = nextFol,
                                    newMomentumScore = (guestSession.momentumScore + 12).coerceIn(0, 100),
                                    event = ev
                                )
                                guestManager.recordMetricEvent(connectionsDelta = amt, timestampEpochMs = now)
                                triggerDeltaFeedback(amt, label)
                                scope.launch { snackbarHostState.showSnackbar("+$amt Connections ($label)!") }
                            },
                            onSandboxAddCoins = { amt ->
                                if (!isProActive) {
                                    overlay = LocalOverlay.PRO_REDEEM
                                    return@CreatorAnalyticsSandboxScreen
                                }
                                guestManager.addCoins(amt)
                                scope.launch { snackbarHostState.showSnackbar("+$amt coins added to your wallet!") }
                            },
                            onSimulateIdleDrop = {
                                if (!isProActive) {
                                    overlay = LocalOverlay.PRO_REDEEM
                                    return@CreatorAnalyticsSandboxScreen
                                }
                                val now = System.currentTimeMillis()
                                val simulatedAnchor = now - ((difficultyMode.graceHours + 2) * 3_600_000L)
                                val outcome = CreatorDifficultyEngine.evaluateInactivityDecay(
                                    currentFollowers = guestSession.followerCount.coerceAtLeast(25L),
                                    currentMomentum = guestSession.momentumScore,
                                    lastPostEpochMs = simulatedAnchor,
                                    lastDecayCheckEpochMs = simulatedAnchor,
                                    nowEpochMs = now,
                                    difficulty = difficultyMode
                                )
                                if (outcome != null) {
                                    guestManager.applyFollowerOutcome(
                                        newFollowerCount = outcome.newFollowerCount,
                                        newMomentumScore = outcome.newMomentumScore,
                                        lastDecayCheckEpochMs = now,
                                        event = outcome.event
                                    )
                                    guestManager.recordMetricEvent(
                                        connectionsDelta = -outcome.lostFollowers,
                                        isNegative = true,
                                        timestampEpochMs = now
                                    )
                                    triggerDeltaFeedback(-outcome.lostFollowers, outcome.headline)
                                    pendingDecayOutcome = outcome
                                }
                            },
                            onOpenBusinessHub = { overlay = LocalOverlay.BUSINESS },
                            onBack = { overlay = LocalOverlay.NONE }
                        )
                    }

                    LocalOverlay.FRAME_STUDIO -> {
                        ProfileFrameStudioScreen(
                            profile = profile,
                            isEquipping = false,
                            equipError = null,
                            onDismissError = {},
                            onBack = { overlay = LocalOverlay.NONE },
                            onEquipFrame = { frameId, tintHex, speed, intensity ->
                                guestManager.updateEquippedFrame(
                                    frameId = frameId,
                                    customTintHex = tintHex,
                                    speed = speed,
                                    intensity = intensity
                                )
                                scope.launch { snackbarHostState.showSnackbar("Profile frame equipped!") }
                            },
                            onRemoveFrame = {
                                guestManager.updateEquippedFrame("")
                                scope.launch { snackbarHostState.showSnackbar("Frame removed.") }
                            },
                            onOpenUpgrade = { overlay = LocalOverlay.PRO_REDEEM }
                        )
                    }

                    LocalOverlay.SETTINGS -> {
                        val isProActive = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
                        Scaffold(
                            containerColor = Color.Transparent,
                            topBar = {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = Color.Transparent,
                                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                                        navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                                        actionIconContentColor = MaterialTheme.colorScheme.onBackground
                                    ),
                                    title = { Text("Settings", fontWeight = FontWeight.Bold) },
                                    navigationIcon = {
                                        IconButton(
                                            onClick = { overlay = LocalOverlay.NONE },
                                            modifier = Modifier.testTag("local_settings_back")
                                        ) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                                        }
                                    }
                                )
                            }
                        ) { innerPadding ->
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = BrandGold.copy(alpha = 0.10f),
                                        border = BorderStroke(1.dp, BrandGold.copy(alpha = 0.40f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("local_storage_notice_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                text = "Progress Saved on This Device",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Text(
                                                text = "Your profile, posts, stories, followers, and unlocked Pro stay saved on this phone only. Uninstalling the app or clearing app data will permanently erase your old data.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                item {
                                    LocalSettingsCard(
                                        icon = Icons.Default.Key,
                                        iconTint = if (isProActive) BrandEmerald else BrandGold,
                                        title = "FameGram Pro (Redeem Code)",
                                        subtitle = if (isProActive) "Pro Active • Tap to view perks" else "Enter a redeem code to unlock Pro",
                                        badge = if (isProActive) "PRO" else "REDEEM",
                                        badgeColor = if (isProActive) BrandEmerald else BrandGold,
                                        testTag = "local_settings_pro_redeem",
                                        onClick = { overlay = LocalOverlay.PRO_REDEEM }
                                    )
                                }
                                item {
                                    LiquidGlassCard(
                                        variant = GlassVariant.SETTINGS,
                                        contentPadding = PaddingValues(16.dp)
                                    ) {
                                        Text("Game Difficulty", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        Text(
                                            text = difficultyMode.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            DifficultyMode.entries.forEach { mode ->
                                                val selected = mode == difficultyMode
                                                val tint = if (mode == DifficultyMode.HARDCORE) PrismRose else PrismCyan
                                                Surface(
                                                    onClick = { guestManager.setDifficultyMode(mode.id) },
                                                    shape = RoundedCornerShape(50),
                                                    color = if (selected) tint.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                    border = BorderStroke(
                                                        width = if (selected) 1.5.dp else 1.dp,
                                                        color = if (selected) tint else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("settings_difficulty_${mode.id.lowercase()}")
                                                ) {
                                                    Box(
                                                        modifier = Modifier.padding(vertical = 12.dp),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Text(
                                                            text = mode.displayName,
                                                            fontWeight = FontWeight.ExtraBold,
                                                            color = if (selected) tint else MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    LiquidGlassCard(
                                        variant = GlassVariant.SETTINGS,
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                Icon(Icons.Default.DarkMode, contentDescription = null, tint = BrandInstagramBlue)
                                                Column {
                                                    Text("Dark Mode", fontWeight = FontWeight.SemiBold)
                                                    Text(
                                                        text = if (guestSession.darkMode) "Dark Liquid Glass" else "Crystal Prism Light",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Switch(
                                                checked = guestSession.darkMode,
                                                onCheckedChange = { guestManager.toggleGuestDarkMode(it) }
                                            )
                                        }
                                    }
                                }
                                item {
                                    val currentNumMode = com.example.core.NumberDisplayMode.fromId(guestSession.numberDisplayMode)
                                    LiquidGlassCard(
                                        variant = GlassVariant.SETTINGS,
                                        contentPadding = PaddingValues(16.dp)
                                    ) {
                                        Text("Number Display Mode", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                        Text(
                                            text = "Applies everywhere — Connections, Views, Sparks, Echoes, Amplify & Coins.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            com.example.core.NumberDisplayMode.entries.forEach { mode ->
                                                val selected = mode == currentNumMode
                                                val tint = if (mode == com.example.core.NumberDisplayMode.DIGITAL) PrismCyan else BrandGold
                                                Surface(
                                                    onClick = { guestManager.setNumberDisplayMode(mode.id) },
                                                    shape = RoundedCornerShape(16.dp),
                                                    color = if (selected) tint.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                                    border = BorderStroke(
                                                        width = if (selected) 1.5.dp else 1.dp,
                                                        color = if (selected) tint else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .testTag("settings_number_mode_${mode.id.lowercase()}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            text = mode.displayName,
                                                            fontWeight = FontWeight.Black,
                                                            color = if (selected) tint else MaterialTheme.colorScheme.onSurface
                                                        )
                                                        Text(
                                                            text = "${mode.sampleMillion} • ${mode.sampleLakh}",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    LocalSettingsCard(
                                        icon = Icons.Rounded.WorkOutline,
                                        iconTint = PrismCyan,
                                        title = "Business Hub & Empire",
                                        subtitle = "Launch Shorts, Shoes, Websites, Apps & Agencies",
                                        badge = "NEW",
                                        badgeColor = PrismCyan,
                                        testTag = "local_settings_business_hub",
                                        onClick = { overlay = LocalOverlay.BUSINESS }
                                    )
                                }
                                item {
                                    LocalSettingsCard(
                                        icon = Icons.Rounded.AutoAwesome,
                                        iconTint = BrandGold,
                                        title = "Creator Hub (130+ Features)",
                                        subtitle = "Viral, Wealth, Fame, Life, Tools, Empire+ & Lab+ Growth Tools",
                                        badge = "LV ${lifeState.level}",
                                        badgeColor = BrandGold,
                                        testTag = "local_settings_creator_hub",
                                        onClick = { overlay = LocalOverlay.CREATOR_HUB }
                                    )
                                }
                                item {
                                    LocalSettingsCard(
                                        icon = Icons.Rounded.Insights,
                                        iconTint = BrandEmerald,
                                        title = "Insights & Pro Sandbox",
                                        subtitle = if (isProActive) "24h–1y analytics • Sandbox unlocked" else "24h–1y analytics • Sandbox requires Promo Code",
                                        badge = if (isProActive) "PRO" else null,
                                        badgeColor = BrandEmerald,
                                        testTag = "local_settings_analytics_sandbox",
                                        onClick = { overlay = LocalOverlay.ANALYTICS_SANDBOX }
                                    )
                                }
                                item {
                                    LocalSettingsCard(
                                        icon = Icons.Default.AdminPanelSettings,
                                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        title = "Promo Code Admin",
                                        subtitle = "Create & manage redeem codes (passcode & DOB gated)",
                                        testTag = "local_settings_promo_admin",
                                        onClick = { overlay = LocalOverlay.PROMO_ADMIN }
                                    )
                                }
                                item {
                                    LocalSettingsCard(
                                        icon = Icons.Default.DeleteOutline,
                                        iconTint = MaterialTheme.colorScheme.error,
                                        title = "Reset Local Progress",
                                        subtitle = "Start over with a fresh creator profile",
                                        testTag = "local_settings_reset_game",
                                        onClick = { showResetConfirm = true }
                                    )
                                }
                            }
                        }
                    }

                    LocalOverlay.NONE -> {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentWindowInsets = WindowInsets.safeDrawing,
                            snackbarHost = { SnackbarHost(snackbarHostState) },
                            bottomBar = {
                                if (activeTab != LocalTab.CREATE) {
                                    val initials = profile.displayName
                                        .trim()
                                        .split(" ")
                                        .filter { it.isNotBlank() }
                                        .take(2)
                                        .joinToString("") { it.take(1).uppercase() }
                                        .ifBlank { "FG" }
                                    FloatingPrismBottomDock(
                                        activeRoute = activeTab.route,
                                        profileInitials = initials,
                                        onSelectHome = { activeTab = LocalTab.HOME },
                                        onSelectExplore = { activeTab = LocalTab.EXPLORE },
                                        onOpenCreateMenu = {
                                            createInitialTab = 0
                                            activeTab = LocalTab.CREATE
                                        },
                                        onSelectReels = { activeTab = LocalTab.REELS },
                                        onSelectProfile = { activeTab = LocalTab.PROFILE },
                                        onLongPressProfile = { overlay = LocalOverlay.SETTINGS }
                                    )
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(top = innerPadding.calculateTopPadding())
                            ) {
                                when (activeTab) {
                                    LocalTab.HOME -> HomeFeedScreen(
                                        profile = profile,
                                        posts = localPosts,
                                        stories = localStories,
                                        unreadNotifications = notifications.count { !it.read },
                                        unreadDms = inboxThreads.count { it.isRequest },
                                        likedDirectoryPosts = likedDirPosts,
                                        savedDirectoryPosts = savedDirPosts,
                                        onOpenNotifications = {
                                            overlay = LocalOverlay.NOTIFICATIONS
                                        },
                                        onOpenDms = {
                                            overlay = LocalOverlay.INBOX
                                        },
                                        onOpenTasks = {
                                            overlay = LocalOverlay.PRO_REDEEM
                                        },
                                        onOpenCreateStory = {
                                            createInitialTab = 2
                                            activeTab = LocalTab.CREATE
                                        },
                                        onOpenCreatePost = {
                                            createInitialTab = 0
                                            activeTab = LocalTab.CREATE
                                        },
                                        onOpenOwnStory = {
                                            val firstStory = localStories.firstOrNull()
                                            if (firstStory != null) {
                                                activeStoryViewerId = firstStory.id
                                            } else {
                                                createInitialTab = 2
                                                activeTab = LocalTab.CREATE
                                            }
                                        },
                                        onOpenPersonaProfile = { persona ->
                                            scope.launch { snackbarHostState.showSnackbar("@${persona.handle}") }
                                        },
                                        onOpenPersonaStory = { persona ->
                                            scope.launch { snackbarHostState.showSnackbar("Viewing @${persona.handle}'s story") }
                                        },
                                        onLikeOwnPost = { post ->
                                            val idx = localPosts.indexOfFirst { it.id == post.id }
                                            if (idx >= 0) {
                                                val nextLiked = !post.likedByPlayer
                                                localPosts[idx] = post.copy(
                                                    likedByPlayer = nextLiked,
                                                    likesCount = (post.likesCount + if (nextLiked) 1 else -1).coerceAtLeast(0L)
                                                )
                                                feedStore.savePosts(localPosts)
                                            }
                                        },
                                        onSaveOwnPost = { post ->
                                            val idx = localPosts.indexOfFirst { it.id == post.id }
                                            if (idx >= 0) {
                                                localPosts[idx] = post.copy(savedByPlayer = !post.savedByPlayer)
                                                feedStore.savePosts(localPosts)
                                            }
                                        },
                                        onShareOwnPost = { post ->
                                            val idx = localPosts.indexOfFirst { it.id == post.id }
                                            if (idx >= 0) {
                                                localPosts[idx] = post.copy(
                                                    sharesCount = post.sharesCount + 1L,
                                                    viewsCount = post.viewsCount + 2L
                                                )
                                                feedStore.savePosts(localPosts)
                                                guestManager.recordMetricEvent(amplifyDelta = 1L, reachDelta = 2L)
                                            }
                                            scope.launch { snackbarHostState.showSnackbar("Moment amplified!") }
                                        },
                                        onCommentOwnPost = { post, text ->
                                            val idx = localPosts.indexOfFirst { it.id == post.id }
                                            if (idx >= 0 && text.isNotBlank()) {
                                                localPosts[idx] = post.copy(
                                                    commentsCount = post.commentsCount + 1,
                                                    sampleComments = (listOf("@${profile.username}: $text") + post.sampleComments).take(10)
                                                )
                                                feedStore.savePosts(localPosts)
                                                guestManager.recordMetricEvent(echoesDelta = 1L)
                                            }
                                        },
                                        onDeleteOwnPost = { post ->
                                            localPosts.removeAll { it.id == post.id }
                                            activePromotedPostIds = activePromotedPostIds - post.id
                                            feedStore.savePosts(localPosts)
                                            feedStore.savePromotedIds(activePromotedPostIds)
                                        },
                                        onEditOwnPost = { postId, caption, location, _, _, _ ->
                                            val idx = localPosts.indexOfFirst { it.id == postId }
                                            if (idx >= 0) {
                                                localPosts[idx] = localPosts[idx].copy(caption = caption, location = location)
                                                feedStore.savePosts(localPosts)
                                            }
                                        },
                                        activePromotedPostIds = activePromotedPostIds,
                                        onPromoteOwnPost = { post ->
                                            promoteTargetPost = post
                                        },
                                        onToggleLikeDirectoryPost = { id ->
                                            likedDirPosts = if (id in likedDirPosts) likedDirPosts - id else likedDirPosts + id
                                        },
                                        onToggleSaveDirectoryPost = { id ->
                                            savedDirPosts = if (id in savedDirPosts) savedDirPosts - id else savedDirPosts + id
                                        },
                                        onToggleFollowPersona = { persona ->
                                            guestManager.toggleGuestFollow(persona.id)
                                        },
                                        onOpenExplore = { activeTab = LocalTab.EXPLORE },
                                        onOpenReels = { activeTab = LocalTab.REELS },
                                        onOpenPremium = { overlay = LocalOverlay.PRO_REDEEM },
                                        onReportContent = { _, _ -> },
                                        onBlockAccount = { _, _ -> },
                                        onOpenGoLive = {
                                            overlay = LocalOverlay.LIVE_STUDIO
                                        }
                                    )

                                    LocalTab.EXPLORE -> ExploreScreen(
                                        profile = profile,
                                        posts = localPosts,
                                        liveSessions = emptyList(),
                                        onOpenPersonaProfile = { persona ->
                                            scope.launch { snackbarHostState.showSnackbar("@${persona.handle} • Creator") }
                                        },
                                        onToggleFollowPersona = { persona -> guestManager.toggleGuestFollow(persona.id) },
                                        onMessagePersona = { persona ->
                                            scope.launch { snackbarHostState.showSnackbar("Connected with @${persona.handle}") }
                                        },
                                        onOpenGoLive = {
                                            overlay = LocalOverlay.LIVE_STUDIO
                                        },
                                        onUpdateDiscoveryPreferences = { _, _, _, _ -> },
                                        onOpenPremium = { overlay = LocalOverlay.PRO_REDEEM }
                                    )

                                    LocalTab.CREATE -> CreateContentScreen(
                                        initialTab = createInitialTab,
                                        profile = profile,
                                        activeSponsorships = emptyList(),
                                        isPublishing = false,
                                        onPublishPostPayload = { payload ->
                                            val now = System.currentTimeMillis()
                                            val recentCount24h = PerformanceAnalyticsEngine.countRecentPosts24h(
                                                guestSession.recentPostTimestampsCsv,
                                                now
                                            )
                                            val isReel = payload.mediaType == "REEL"
                                            val labelType = if (isReel) "Motion" else "Moment"
                                            val impact = CreatorDifficultyEngine.evaluatePostOutcome(
                                                contentTypeLabel = if (isReel) "Reel" else "Post",
                                                currentFollowers = guestSession.followerCount,
                                                currentMomentum = guestSession.momentumScore,
                                                currentStreakDays = guestSession.streakDays,
                                                lastPostEpochMs = guestSession.lastPostEpochMs,
                                                nowEpochMs = now,
                                                difficulty = difficultyMode,
                                                recentPostsCount24h = recentCount24h
                                            )
                                            val targets = EngagementRatioEngine.computeOrganicGrowthTargets(
                                                followerCount = guestSession.followerCount,
                                                isReel = isReel,
                                                isViral = impact.isViral,
                                                recentPostsCount24h = recentCount24h
                                            )
                                            // Always start newly published Moments/Motion strictly at ZERO!
                                            val newPost = CreatorPost(
                                                id = "local_${UUID.randomUUID().toString().take(8)}",
                                                userId = profile.userId,
                                                mediaType = payload.mediaType,
                                                mediaKey = payload.mediaKey,
                                                mediaKeys = payload.mediaKeys,
                                                videoUrl = payload.videoUrl,
                                                caption = payload.caption,
                                                location = payload.location,
                                                audioTrack = payload.audioTrack,
                                                taggedUsers = payload.taggedUsers,
                                                likesCount = 0L,
                                                commentsCount = 0L,
                                                sharesCount = 0L,
                                                viewsCount = 0L,
                                                targetLikes = targets.targetLikes,
                                                targetComments = targets.targetComments.coerceAtLeast(if (impact.isHateWave) 1L else 0L),
                                                targetShares = targets.targetShares,
                                                targetViews = targets.targetViews,
                                                targetFollowers = targets.targetFollowers,
                                                viralBoost = targets.isViral,
                                                sampleComments = if (impact.isHateWave) impact.comments else emptyList(),
                                                authorHandle = profile.username,
                                                authorDisplayName = profile.displayName,
                                                publishedEpochMs = now,
                                                lastSimulatedEpochMs = now
                                            )
                                            localPosts.add(0, newPost)
                                            feedStore.savePosts(localPosts)
                                            guestManager.recordPostPublished(now)
                                            lifeStore.update { s ->
                                                val next = s.copy(
                                                    totalPostsTracked = s.totalPostsTracked + 1L,
                                                    energy = (s.energy - 5).coerceAtLeast(0),
                                                    isBurnedOut = s.energy - 5 <= 10
                                                )
                                                lifeStore.grantXp(lifeStore.advanceQuest(next, "POST"), 25)
                                            }
                                            pushNotification(
                                                if (impact.isHateWave) "Backlash" else "Growth",
                                                if (impact.isHateWave) impact.label else "$labelType Published",
                                                if (impact.isHateWave) "${impact.delta} Connections — respond carefully!" else "Live at 0 — reach climbs over time."
                                            )
                                            guestManager.applyFollowerOutcome(
                                                newFollowerCount = impact.newFollowerCount,
                                                newMomentumScore = impact.newMomentumScore,
                                                newStreakDays = impact.newStreakDays,
                                                lastPostEpochMs = now,
                                                lastDecayCheckEpochMs = now,
                                                event = impact.event
                                            )
                                            if (impact.delta != 0L || impact.isHateWave) {
                                                guestManager.recordMetricEvent(
                                                    connectionsDelta = impact.delta,
                                                    isNegative = impact.isHateWave || impact.delta < 0L,
                                                    timestampEpochMs = now
                                                )
                                            }
                                            if (impact.delta != 0L) {
                                                triggerDeltaFeedback(impact.delta, impact.label)
                                            }
                                            if (impact.isHateWave) {
                                                pendingHateWave = kotlin.math.abs(impact.delta) to impact.comments
                                            }
                                            activeTab = LocalTab.HOME
                                            val feedbackMsg = when {
                                                impact.isHateWave -> "${impact.label}! (${impact.delta} Connections)"
                                                impact.delta > 0L -> "$labelType live! Growing from 0 (+${impact.delta} Connections)"
                                                recentCount24h >= 2 -> "$labelType live at 0! High pace may attract backlash."
                                                else -> "$labelType published! Watch reach & Sparks climb from 0."
                                            }
                                            scope.launch { snackbarHostState.showSnackbar(feedbackMsg) }
                                        },
                                        onPublishStoryPayload = { payload ->
                                            val now = System.currentTimeMillis()
                                            val recentCount24h = PerformanceAnalyticsEngine.countRecentPosts24h(
                                                guestSession.recentPostTimestampsCsv,
                                                now
                                            )
                                            val impact = CreatorDifficultyEngine.evaluatePostOutcome(
                                                contentTypeLabel = "Story",
                                                currentFollowers = guestSession.followerCount,
                                                currentMomentum = guestSession.momentumScore,
                                                currentStreakDays = guestSession.streakDays,
                                                lastPostEpochMs = guestSession.lastPostEpochMs,
                                                nowEpochMs = now,
                                                difficulty = difficultyMode,
                                                recentPostsCount24h = recentCount24h
                                            )
                                            // Always start newly published Flashes strictly at ZERO!
                                            val newStory = CreatorStory(
                                                id = "story_${UUID.randomUUID().toString().take(8)}",
                                                userId = profile.userId,
                                                mediaType = payload.mediaType,
                                                mediaKey = payload.mediaKey,
                                                videoUrl = payload.videoUrl,
                                                overlayText = payload.overlayText,
                                                musicTrack = payload.musicTrack,
                                                viewsCount = 0L,
                                                reactionsCount = 0L,
                                                viewers = emptyList(),
                                                publishedEpochMs = now,
                                                expiresAtEpochMs = now + 86_400_000L
                                            )
                                            localStories.add(0, newStory)
                                            feedStore.saveStories(localStories)
                                            guestManager.recordPostPublished(now)
                                            lifeStore.update { s ->
                                                lifeStore.grantXp(lifeStore.advanceQuest(s, "STORY"), 18)
                                            }
                                            pushNotification("Growth", "Flash Posted", "Live for 24h — views scale with your Connections.")
                                            guestManager.applyFollowerOutcome(
                                                newFollowerCount = impact.newFollowerCount,
                                                newMomentumScore = impact.newMomentumScore,
                                                newStreakDays = impact.newStreakDays,
                                                lastPostEpochMs = now,
                                                lastDecayCheckEpochMs = now,
                                                event = impact.event
                                            )
                                            if (impact.delta != 0L) {
                                                guestManager.recordMetricEvent(
                                                    connectionsDelta = impact.delta,
                                                    isNegative = impact.delta < 0L,
                                                    timestampEpochMs = now
                                                )
                                                triggerDeltaFeedback(impact.delta, impact.label)
                                            }
                                            activeTab = LocalTab.HOME
                                            scope.launch { snackbarHostState.showSnackbar("Flash live! Starting at 0 views.") }
                                        },
                                        onOpenGoLive = {
                                            overlay = LocalOverlay.LIVE_STUDIO
                                        },
                                        onOpenPremium = { overlay = LocalOverlay.PRO_REDEEM },
                                        onClose = { activeTab = LocalTab.HOME },
                                        onNavigateAfterPublish = { activeTab = LocalTab.HOME }
                                    )

                                    LocalTab.REELS -> ReelsScreen(
                                        profile = profile,
                                        posts = localPosts,
                                        likedDirectoryPosts = likedDirPosts,
                                        savedDirectoryPosts = savedDirPosts,
                                        onCreateReel = {
                                            createInitialTab = 1
                                            activeTab = LocalTab.CREATE
                                        },
                                        onLikeOwnReel = { post ->
                                            val idx = localPosts.indexOfFirst { it.id == post.id }
                                            if (idx >= 0) {
                                                val nextLiked = !post.likedByPlayer
                                                localPosts[idx] = post.copy(
                                                    likedByPlayer = nextLiked,
                                                    likesCount = (post.likesCount + if (nextLiked) 1 else -1).coerceAtLeast(0L)
                                                )
                                                feedStore.savePosts(localPosts)
                                            }
                                        },
                                        onSaveOwnReel = { post ->
                                            val idx = localPosts.indexOfFirst { it.id == post.id }
                                            if (idx >= 0) {
                                                localPosts[idx] = post.copy(savedByPlayer = !post.savedByPlayer)
                                                feedStore.savePosts(localPosts)
                                            }
                                        },
                                        onShareOwnReel = { post ->
                                            val idx = localPosts.indexOfFirst { it.id == post.id }
                                            if (idx >= 0) {
                                                localPosts[idx] = post.copy(
                                                    sharesCount = post.sharesCount + 1L,
                                                    viewsCount = post.viewsCount + 2L
                                                )
                                                feedStore.savePosts(localPosts)
                                                guestManager.recordMetricEvent(amplifyDelta = 1L, reachDelta = 2L)
                                            }
                                            scope.launch { snackbarHostState.showSnackbar("Motion amplified!") }
                                        },
                                        onCommentOwnReel = { post, text ->
                                            val idx = localPosts.indexOfFirst { it.id == post.id }
                                            if (idx >= 0 && text.isNotBlank()) {
                                                localPosts[idx] = post.copy(
                                                    commentsCount = post.commentsCount + 1L,
                                                    sampleComments = (listOf("@${profile.username}: $text") + post.sampleComments).take(10)
                                                )
                                                feedStore.savePosts(localPosts)
                                                guestManager.recordMetricEvent(echoesDelta = 1L)
                                            }
                                        },
                                        onRecordReelWatchStats = { _, _, _ -> },
                                        onToggleLikeDirectory = { id ->
                                            likedDirPosts = if (id in likedDirPosts) likedDirPosts - id else likedDirPosts + id
                                        },
                                        onToggleSaveDirectory = { id ->
                                            savedDirPosts = if (id in savedDirPosts) savedDirPosts - id else savedDirPosts + id
                                        },
                                        onOpenPersonaProfile = { persona ->
                                            scope.launch { snackbarHostState.showSnackbar("@${persona.handle}") }
                                        },
                                        onReportContent = { _, _ -> },
                                        onSwitchToFeed = { activeTab = LocalTab.HOME }
                                    )

                                    LocalTab.PROFILE -> ProfileScreen(
                                        profile = profile,
                                        posts = localPosts,
                                        stories = localStories,
                                        savedDirectoryPostIds = savedDirPosts,
                                        onOpenFollowers = { overlay = LocalOverlay.CONNECTIONS },
                                        onOpenEditProfile = { showEditProfileDialog = true },
                                        onOpenDashboard = { overlay = LocalOverlay.ANALYTICS_SANDBOX },
                                        onOpenTasks = { overlay = LocalOverlay.PRO_REDEEM },
                                        onOpenSettings = { overlay = LocalOverlay.SETTINGS },
                                        onOpenPremium = { overlay = LocalOverlay.PRO_REDEEM },
                                        onOpenStory = { story -> activeStoryViewerId = story.id },
                                        onOpenPersonaProfile = {},
                                        onDeletePost = { post ->
                                            localPosts.removeAll { it.id == post.id }
                                            activePromotedPostIds = activePromotedPostIds - post.id
                                            feedStore.savePosts(localPosts)
                                            feedStore.savePromotedIds(activePromotedPostIds)
                                        },
                                        onOpenGoLive = {
                                            overlay = LocalOverlay.LIVE_STUDIO
                                        },
                                        onOpenCreateTab = { tabIdx ->
                                            createInitialTab = tabIdx
                                            activeTab = LocalTab.CREATE
                                        },
                                        onOpenFrameStudio = { overlay = LocalOverlay.FRAME_STUDIO },
                                        onOpenBusiness = { overlay = LocalOverlay.BUSINESS },
                                        onOpenCreatorHub = { overlay = LocalOverlay.CREATOR_HUB },
                                        creatorLevel = lifeState.level,
                                        auraScore = lifeState.auraScore,
                                        energy = lifeState.energy,
                                        isHubVerified = lifeState.verificationStatus == VerificationStatus.VERIFIED,
                                        highlights = flashHighlights,
                                        onSaveHighlight = { item ->
                                            val idx = flashHighlights.indexOfFirst { it.id == item.id }
                                            if (idx >= 0) flashHighlights[idx] = item else flashHighlights.add(0, item)
                                            feedStore.saveHighlights(flashHighlights)
                                            scope.launch { snackbarHostState.showSnackbar("Highlight \"${item.title}\" saved!") }
                                        },
                                        onDeleteHighlight = { item ->
                                            flashHighlights.removeAll { it.id == item.id }
                                            feedStore.saveHighlights(flashHighlights)
                                            scope.launch { snackbarHostState.showSnackbar("Highlight removed.") }
                                        },
                                        onOpenHighlight = { item ->
                                            if (item.linkedStoryId.isNotBlank()) {
                                                activeStoryViewerId = item.linkedStoryId
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (pendingDecayOutcome != null) {
            val outcome = pendingDecayOutcome!!
            WhileYouWereAwayGlassCard(
                outcome = outcome,
                onRespondCalmly = {
                    val res = CreatorDifficultyEngine.resolveHateWave(
                        HateWaveResponse.RESPOND_CALMLY,
                        guestSession.followerCount,
                        difficultyMode
                    )
                    guestManager.applyFollowerOutcome(
                        newFollowerCount = (guestSession.followerCount + res.followerDelta).coerceAtLeast(0L),
                        newMomentumScore = (guestSession.momentumScore + res.momentumDelta).coerceIn(0, 100),
                        event = res.event
                    )
                    triggerDeltaFeedback(res.followerDelta, "Calm Reply")
                    pendingDecayOutcome = null
                    scope.launch { snackbarHostState.showSnackbar(res.summary) }
                },
                onPostComeback = {
                    pendingDecayOutcome = null
                    createInitialTab = 1
                    activeTab = LocalTab.CREATE
                },
                onIgnore = {
                    pendingDecayOutcome = null
                }
            )
        }

        if (pendingHateWave != null) {
            val (lost, comments) = pendingHateWave!!
            HateWaveActionDialog(
                lostFollowers = lost,
                comments = comments,
                onResolve = { choice ->
                    val res = CreatorDifficultyEngine.resolveHateWave(
                        choice,
                        guestSession.followerCount,
                        difficultyMode
                    )
                    guestManager.applyFollowerOutcome(
                        newFollowerCount = (guestSession.followerCount + res.followerDelta).coerceAtLeast(0L),
                        newMomentumScore = (guestSession.momentumScore + res.momentumDelta).coerceIn(0, 100),
                        event = res.event
                    )
                    if (res.followerDelta != 0L) {
                        triggerDeltaFeedback(res.followerDelta, res.event.reason)
                    }
                    pendingHateWave = null
                    scope.launch { snackbarHostState.showSnackbar(res.summary) }
                }
            )
        }

        if (activeStoryViewerId != null && localStories.isNotEmpty()) {
            val initialIdx = localStories.indexOfFirst { it.id == activeStoryViewerId }.coerceAtLeast(0)
            val initials = profile.displayName
                .trim()
                .split(" ")
                .filter { it.isNotBlank() }
                .take(2)
                .joinToString("") { it.take(1).uppercase() }
                .ifBlank { "FG" }
            val ownerDeck = StoryAccountDeck(
                accountKey = profile.userId.ifBlank { "owner" },
                isOwner = true,
                handle = profile.username.ifBlank { "creator" },
                displayName = profile.displayName.ifBlank { "Creator" },
                initials = initials,
                avatarColorHex = "#38BDF8",
                avatarMediaKey = profile.avatarPreset.ifBlank { null },
                verified = profile.verifiedBadge,
                segments = localStories.map { st ->
                    StorySegmentItem(
                        id = st.id,
                        mediaKey = st.mediaKey,
                        videoUrl = st.videoUrl,
                        overlayText = st.overlayText,
                        musicTrack = st.musicTrack,
                        timeLabel = formatRelativeTime(st.publishedEpochMs),
                        viewsCount = st.viewsCount,
                        reactionsCount = st.reactionsCount,
                        viewers = st.viewers,
                        replies = st.replies,
                        highlightTitle = st.highlightTitle
                    )
                }
            )
            InteractiveStoryViewerScreen(
                decks = listOf(ownerDeck),
                initialAccountIndex = 0,
                initialSegmentIndex = initialIdx,
                ownerProfile = profile,
                onClose = { activeStoryViewerId = null },
                onPinToHighlight = { stId, title ->
                    val idx = localStories.indexOfFirst { it.id == stId }
                    if (idx >= 0) {
                        localStories[idx] = localStories[idx].copy(highlightTitle = title)
                        feedStore.saveStories(localStories)
                    }
                },
                onDeleteOwnStory = { stId ->
                    localStories.removeAll { it.id == stId }
                    feedStore.saveStories(localStories)
                    activeStoryViewerId = null
                },
                onSendStoryReply = { _, _, _ -> },
                onOpenPersonaProfile = {},
                onOpenPersonaChat = {},
                onReportStory = { _, _ -> }
            )
        }

        if (showEditProfileDialog) {
            LocalEditProfileDialog(
                profile = profile,
                onDismiss = { showEditProfileDialog = false },
                onSave = { name, username, bio, avatarKey ->
                    guestManager.updateGuestProfile(
                        displayName = name,
                        username = username,
                        bio = bio,
                        avatarPreset = avatarKey
                    )
                    showEditProfileDialog = false
                    scope.launch { snackbarHostState.showSnackbar("Profile updated!") }
                }
            )
        }

        if (promoteTargetPost != null) {
            val target = promoteTargetPost!!
            PromotePostWithCoinsDialog(
                post = target,
                coinsBalance = guestSession.coins,
                alreadyPromoted = target.id in activePromotedPostIds,
                onDismiss = { promoteTargetPost = null },
                onConfirmPromote = { tierName, coinCost, addViews, addLikes, addComments, addShares, addFollowers, markViral ->
                    if (guestSession.coins < coinCost) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Not enough coins ($coinCost needed, you have ${guestSession.coins}).")
                        }
                        return@PromotePostWithCoinsDialog
                    }
                    guestManager.addCoins(-coinCost)
                    val idx = localPosts.indexOfFirst { it.id == target.id }
                    if (idx >= 0) {
                        val cur = localPosts[idx]
                        localPosts[idx] = cur.copy(
                            targetViews = maxOf(cur.targetViews, cur.viewsCount) + addViews,
                            targetLikes = maxOf(cur.targetLikes, cur.likesCount) + addLikes,
                            targetComments = maxOf(cur.targetComments, cur.commentsCount) + addComments,
                            targetShares = maxOf(cur.targetShares, cur.sharesCount) + addShares,
                            targetFollowers = cur.targetFollowers + addFollowers,
                            viralBoost = cur.viralBoost || markViral
                        )
                        feedStore.savePosts(localPosts)
                    }
                    activePromotedPostIds = activePromotedPostIds + target.id
                    feedStore.savePromotedIds(activePromotedPostIds)
                    pushNotification("Growth", "$tierName Active", "Boosted Moment for -$coinCost coins. Reach climbing fast!")
                    promoteTargetPost = null
                    scope.launch {
                        snackbarHostState.showSnackbar("$tierName active (-$coinCost coins)! Reach is climbing fast.")
                    }
                }
            )
        }

        if (showResetConfirm) {
            AlertDialog(
                onDismissRequest = { showResetConfirm = false },
                title = { Text("Reset local progress?") },
                text = { Text("Since progress is saved only on this device, resetting (or uninstalling the app) permanently removes your old profile, posts, stories, and unlocked Pro status.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showResetConfirm = false
                            localPosts.clear()
                            localStories.clear()
                            flashHighlights.clear()
                            notifications.clear()
                            inboxThreads.clear()
                            scheduledLives.clear()
                            activePromotedPostIds = emptySet()
                            feedStore.clearAll()
                            businessStore.clearAll()
                            lifeStore.clearAll()
                            wave2Store.clearAll()
                            wave3Store.clearAll()
                            guestManager.clearGuestSession()
                            onExitGuestToSignIn()
                        }
                    ) {
                        Text("Reset", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
                }
            )
        }
    }
}

@Composable
private fun PromotePostWithCoinsDialog(
    post: CreatorPost,
    coinsBalance: Long,
    alreadyPromoted: Boolean,
    onDismiss: () -> Unit,
    onConfirmPromote: (
        tierName: String,
        coinCost: Long,
        addViews: Long,
        addLikes: Long,
        addComments: Long,
        addShares: Long,
        addFollowers: Long,
        markViral: Boolean
    ) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            variant = GlassVariant.MODAL,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Text(
                text = if (alreadyPromoted) "Extend Boost with Coins" else "Promote Moment with Coins",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black
            )
            Text(
                text = "Wallet Balance: $coinsBalance coins",
                style = MaterialTheme.typography.bodySmall,
                color = BrandGold,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp, bottom = 12.dp)
            )
            val tiers = listOf(
                Triple("Mini Spark", 25L, "+80 reach • +18 sparks • +3 connections") to listOf(80L, 18L, 4L, 3L, 3L, 0L),
                Triple("Feed Spotlight", 75L, "+280 reach • +65 sparks • +14 connections") to listOf(280L, 65L, 14L, 10L, 14L, 0L),
                Triple("Viral Push", 150L, "+850 reach • +180 sparks • +45 connections") to listOf(850L, 180L, 36L, 28L, 45L, 1L)
            )
            tiers.forEach { (meta, nums) ->
                val (label, cost, desc) = meta
                val canAfford = coinsBalance >= cost
                Surface(
                    onClick = {
                        onConfirmPromote(
                            label,
                            cost,
                            nums[0],
                            nums[1],
                            nums[2],
                            nums[3],
                            nums[4],
                            nums[5] == 1L
                        )
                    },
                    enabled = canAfford,
                    shape = RoundedCornerShape(16.dp),
                    color = if (canAfford) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                    border = BorderStroke(
                        1.dp,
                        if (canAfford) BrandGold.copy(alpha = 0.50f) else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .testTag("promote_tier_${cost}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(label, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
                            Text(desc, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (canAfford) BrandGold.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = "$cost c",
                                fontWeight = FontWeight.Black,
                                fontSize = 12.sp,
                                color = if (canAfford) BrandGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.size(10.dp))
            OutlinedButton(
                onClick = onDismiss,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(44.dp)
            ) {
                Text("Close")
            }
        }
    }
}

@Composable
private fun LocalEditProfileDialog(
    profile: com.example.model.PlayerProfile,
    onDismiss: () -> Unit,
    onSave: (displayName: String, username: String, bio: String, avatarKey: String) -> Unit
) {
    var displayName by remember { mutableStateOf(profile.displayName) }
    var username by remember { mutableStateOf(profile.username) }
    var bio by remember { mutableStateOf(profile.bio) }
    var avatarKey by remember { mutableStateOf(profile.avatarPreset.ifBlank { "avatar_studio_01" }) }

    val studioAvatars = remember {
        listOf(
            "avatar_studio_01",
            "avatar_studio_02",
            "avatar_char_01",
            "avatar_char_02",
            "avatar_char_09",
            "avatar_char_10"
        )
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            avatarKey = uri.toString()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        LiquidGlassCard(
            variant = GlassVariant.MODAL,
            cornerRadius = 26.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Text("Edit Persona", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(50))
                ) {
                    MediaArtwork(
                        mediaKey = avatarKey,
                        contentDescription = "Current avatar",
                        modifier = Modifier.fillMaxSize()
                    )
                }
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Text("Pick Gallery Photo", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                studioAvatars.forEach { key ->
                    val selected = avatarKey == key
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(50))
                            .border(
                                width = if (selected) 2.dp else 0.8.dp,
                                color = if (selected) PrismCyan else Color.White.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(50)
                            )
                            .clickable { avatarKey = key }
                    ) {
                        MediaArtwork(mediaKey = key, contentDescription = key, modifier = Modifier.fillMaxSize())
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = displayName,
                onValueChange = { displayName = it.take(40) },
                label = { Text("Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_profile_name_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it.take(30) },
                label = { Text("Username") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("edit_profile_username_input")
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = bio,
                onValueChange = { bio = it.take(180) },
                label = { Text("Bio") },
                maxLines = 3,
                modifier = Modifier.fillMaxWidth().testTag("edit_profile_bio_input")
            )
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(46.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = { onSave(displayName, username, bio, avatarKey) },
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.weight(1f).height(46.dp).testTag("edit_profile_save_button")
                ) {
                    Text("Save", fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun LocalSettingsCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badge: String? = null,
    badgeColor: Color = BrandInstagramBlue,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (badge != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeColor.copy(alpha = 0.14f),
                    modifier = Modifier.padding(end = 6.dp)
                ) {
                    Text(
                        text = badge,
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
