package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.core.currentDayKey
import com.example.core.formatCompactCount
import com.example.data.AiChatRepository
import com.example.data.AiStreamEvent
import com.example.data.GameRepository
import com.example.engine.AccessCodeGrant
import com.example.engine.AccessCodeValidationResult
import com.example.engine.CelebrityCatalog
import com.example.engine.FollowerSimulationEngine
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.QuotaAction
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.QuotaStatus
import com.example.engine.ReelsCatalog
import com.example.engine.WorldClockEngine
import com.example.model.AppNotification
import com.example.model.BrandSponsorship
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CoinTransaction
import com.example.model.CollaborationInvite
import com.example.model.ContactRole
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.MilestoneDefinition
import com.example.model.NotificationPreferences
import com.example.model.PlayerProfile
import com.example.model.SimulatedFollower
import com.example.model.UiState
import com.example.notifications.DeepLinkPayload
import com.example.notifications.InAppNotificationBus
import com.example.notifications.NotificationChannels
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "GameViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

data class AiChatUiState(
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null,
    val lastFailedMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val repository: GameRepository,
    private val aiChatRepository: AiChatRepository,
    val currentUserId: String,
    defaultDisplayName: String,
    defaultUsername: String
) : ViewModel() {

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _celebrationMilestone = MutableStateFlow<MilestoneDefinition?>(null)
    val celebrationMilestone: StateFlow<MilestoneDefinition?> = _celebrationMilestone.asStateFlow()

    private val _sandboxUnlockedEvent = MutableStateFlow(false)
    val sandboxUnlockedEvent: StateFlow<Boolean> = _sandboxUnlockedEvent.asStateFlow()

    private val _premiumUnlockedEvent = MutableStateFlow(false)
    val premiumUnlockedEvent: StateFlow<Boolean> = _premiumUnlockedEvent.asStateFlow()

    private val _activeContactId = MutableStateFlow<String?>(null)
    val activeContactId: StateFlow<String?> = _activeContactId.asStateFlow()

    private val _aiChatState = MutableStateFlow(AiChatUiState())
    val aiChatState: StateFlow<AiChatUiState> = _aiChatState.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _quotaLimitPrompt = MutableStateFlow<QuotaStatus?>(null)
    val quotaLimitPrompt: StateFlow<QuotaStatus?> = _quotaLimitPrompt.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private var lastDmSendSignature: String = ""
    private var lastDmSendEpochMs: Long = 0L

    // Liked/saved states for simulated celebrity/community feed posts
    private val _likedDirectoryPosts = MutableStateFlow<Set<String>>(emptySet())
    val likedDirectoryPosts: StateFlow<Set<String>> = _likedDirectoryPosts.asStateFlow()

    private val _savedDirectoryPosts = MutableStateFlow<Set<String>>(emptySet())
    val savedDirectoryPosts: StateFlow<Set<String>> = _savedDirectoryPosts.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    private val initialDisplayName = defaultDisplayName
    private val initialUsername = defaultUsername
    private var initialOfflineSyncDone = false
    private var isWorldSyncInFlight = false

    val profileState: StateFlow<UiState<PlayerProfile>> = combine(
        repository.observeProfile(currentUserId),
        _initError
    ) { profile, initErr ->
        when {
            profile != null -> UiState.Success(profile)
            initErr != null -> UiState.Error(initErr)
            else -> UiState.Loading
        }
    }
        .catch { error -> handleStreamError("profile", error) { emit(UiState.Error(it)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val posts: StateFlow<List<CreatorPost>> = repository.observePosts(currentUserId)
        .catch { error -> handleStreamError("posts", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val stories: StateFlow<List<CreatorStory>> = repository.observeStories(currentUserId)
        .catch { error -> handleStreamError("stories", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val followers: StateFlow<List<SimulatedFollower>> = repository.observeFollowers(currentUserId)
        .catch { error -> handleStreamError("followers", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val chatThreads: StateFlow<List<ChatThread>> = repository.observeChats(currentUserId)
        .catch { error -> handleStreamError("chats", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val activeMessages: StateFlow<List<ChatMessage>> = _activeContactId
        .flatMapLatest { contactId ->
            if (contactId.isNullOrBlank()) {
                flowOf(emptyList())
            } else {
                repository.observeChatMessages(currentUserId, contactId)
                    .catch { error -> handleStreamError("messages", error) { emit(emptyList()) } }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val sponsorships: StateFlow<List<BrandSponsorship>> = repository.observeSponsorships(currentUserId)
        .catch { error -> handleStreamError("sponsorships", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val transactions: StateFlow<List<CoinTransaction>> = repository.observeTransactions(currentUserId)
        .catch { error -> handleStreamError("transactions", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notifications: StateFlow<List<AppNotification>> = repository.observeNotifications(currentUserId)
        .catch { error -> handleStreamError("notifications", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val collaborations: StateFlow<List<CollaborationInvite>> = repository.observeCollaborations(currentUserId)
        .catch { error -> handleStreamError("collaborations", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notificationPreferences: StateFlow<NotificationPreferences> = repository.observeNotificationPreferences(currentUserId)
        .catch { error -> handleStreamError("notification_preferences", error) { emit(NotificationPreferences(userId = currentUserId)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NotificationPreferences(userId = currentUserId))

    init {
        retryProfileInit()
        startRealWorldTimelineTicker()
    }

    fun retryProfileInit() {
        _initError.value = null
        viewModelScope.launch {
            val initResult = repository.ensureProfileInitialized(
                userId = currentUserId,
                defaultDisplayName = initialDisplayName,
                defaultUsername = initialUsername
            )
            initResult.onSuccess { wasCreated ->
                _initError.value = null
                if (wasCreated) {
                    seedStarterWorld()
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to initialize your cloud creator profile."
                _initError.value = msg
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    private suspend fun seedStarterWorld() {
        val starterPersonas = listOf("bestfriend_maya", "friend_riya", "rival_dev", "brand_nova", "fan_rohan")
        starterPersonas.forEach { personaId ->
            val p = CelebrityCatalog.findById(personaId) ?: return@forEach
            val starterRel = when (p.role) {
                ContactRole.BEST_FRIEND -> 62L
                ContactRole.FRIEND -> 42L
                ContactRole.RIVAL -> 12L
                else -> 18L
            }
            repository.upsertChatThread(
                userId = currentUserId,
                contactId = p.id,
                contactName = p.name,
                contactHandle = p.handle,
                contactRole = p.role.name,
                relationshipLevel = starterRel,
                lastMessage = p.openerMessage,
                unreadCount = 1L,
                memorySummary = "Connected with @${p.handle} at the start of your creator career."
            )
            repository.addChatMessage(
                userId = currentUserId,
                contactId = p.id,
                sender = "AI",
                text = p.openerMessage
            )
        }
        // Offer starter sponsorship template (0 minFollowers) & starter collaboration invite
        syncEligibleSponsorships(followerCount = 0L, reputation = 10L)
        seedEligibleCollaborations(followerCount = 0L, reputation = 10L)
        repository.addNotification(
            userId = currentUserId,
            type = "BRAND",
            title = "Welcome to FameGram!",
            actorHandle = "famegram",
            message = "Upload your first photo or reel to start growing your real-time audience.",
            deepLinkDestination = "home"
        )
    }

    private suspend fun handleStreamError(
        label: String,
        error: Throwable,
        onError: suspend (String) -> Unit
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        onError(rootError.message ?: "Failed to load $label")
    }

    private fun currentProfile(): PlayerProfile? =
        (profileState.value as? UiState.Success)?.data

    // --- DISMISS CELEBRATIONS ---

    fun dismissMilestoneCelebration() {
        _celebrationMilestone.value = null
    }

    fun dismissSandboxUnlockedCelebration() {
        _sandboxUnlockedEvent.value = false
    }

    fun dismissPremiumUnlockedCelebration() {
        _premiumUnlockedEvent.value = false
    }

    fun dismissQuotaLimitPrompt() {
        _quotaLimitPrompt.value = null
    }

    // --- ROLLING 24-HOUR FREE QUOTA ENFORCEMENT (STRICTLY SEPARATE FROM SANDBOX) ---

    fun getQuotaStatus(profile: PlayerProfile, action: QuotaAction): QuotaStatus {
        val timestamps = timestampsForAction(profile, action)
        return QuotaAndLoyaltyEngine.evaluate(
            action = action,
            recordedTimestamps = timestamps,
            isPremium = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
        )
    }

    private fun timestampsForAction(profile: PlayerProfile, action: QuotaAction): List<Long> =
        when (action) {
            QuotaAction.DIRECT_MESSAGE -> profile.quotaDmTimestamps
            QuotaAction.POST -> profile.quotaPostTimestamps
            QuotaAction.STORY -> profile.quotaStoryTimestamps
            QuotaAction.LIKE -> profile.quotaLikeTimestamps
            QuotaAction.COMMENT -> profile.quotaCommentTimestamps
        }

    private fun quotaFieldKey(action: QuotaAction): String =
        when (action) {
            QuotaAction.DIRECT_MESSAGE -> "quotaDmTimestamps"
            QuotaAction.POST -> "quotaPostTimestamps"
            QuotaAction.STORY -> "quotaStoryTimestamps"
            QuotaAction.LIKE -> "quotaLikeTimestamps"
            QuotaAction.COMMENT -> "quotaCommentTimestamps"
        }

    private suspend fun checkAndConsumeQuota(profile: PlayerProfile, action: QuotaAction): Boolean {
        val isActivePremium = QuotaAndLoyaltyEngine.hasActivePremiumEntitlement(profile)
        val status = getQuotaStatus(profile, action)
        if (!status.allowed) {
            _quotaLimitPrompt.value = status
            return false
        }
        if (!isActivePremium) {
            val updated = QuotaAndLoyaltyEngine.recordUsage(timestampsForAction(profile, action))
                .takeLast(action.freeDailyLimit + 5)
            repository.updateQuotaTimestamps(currentUserId, quotaFieldKey(action), updated)
        }
        return true
    }

    // --- CONTENT CREATION: PHOTO POSTS & REELS ---

    fun publishPost(
        mediaType: String, // "PHOTO", "VIDEO", or "REEL"
        mediaKey: String,
        caption: String,
        hashtagsRaw: String,
        location: String,
        taggedUsers: List<String>,
        audioTrack: String,
        sponsoredDealId: String?,
        videoUrl: String = "",
        mediaKeys: List<String> = emptyList(),
        altText: String = "",
        audience: String = "PUBLIC",
        filterPreset: String = "ORIGINAL",
        brightnessAdj: Float = 0f,
        contrastAdj: Float = 1f,
        saturationAdj: Float = 1f,
        trimStartSec: Long = 0L,
        trimEndSec: Long = 0L,
        scheduledForEpochMs: Long = 0L
    ) {
        val profile = currentProfile() ?: return
        if (_isPublishing.value) return
        viewModelScope.launch {
            if (!checkAndConsumeQuota(profile, QuotaAction.POST)) return@launch
            _isPublishing.value = true
            try {
                val hashtags = hashtagsRaw
                    .split(" ", ",", "\n")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .map { if (it.startsWith("#")) it else "#$it" }
                    .distinct()
                    .take(15)

                val isReel = mediaType == "REEL"
                val isVideo = mediaType == "VIDEO" || isReel
                val knownHandles = followers.value.map { it.username }
                val sim = FollowerSimulationEngine.simulatePostEngagement(
                    currentFollowers = profile.followerCount,
                    reputation = profile.reputation,
                    existingPostsCount = posts.value.size,
                    caption = caption,
                    hashtags = hashtags,
                    location = location,
                    taggedUsers = taggedUsers,
                    audioTrack = audioTrack,
                    isReel = isVideo,
                    knownFollowerHandles = knownHandles
                )

                val activeDeal = sponsorships.value.firstOrNull {
                    it.id == sponsoredDealId && it.status == "ACTIVE"
                }

                val resolvedMediaKey = mediaKey.ifBlank { if (isVideo) "preset_fashion" else "preset_lifestyle" }
                val resolvedMediaKeys = if (mediaKeys.isNotEmpty()) mediaKeys.take(10) else listOf(resolvedMediaKey)
                val resolvedVideoUrl = if (isVideo) {
                    videoUrl.ifBlank { ReelsCatalog.defaultVideoForPreset(resolvedMediaKey) }
                } else {
                    ""
                }
                val nowMs = System.currentTimeMillis()
                val isScheduled = scheduledForEpochMs > nowMs + 60_000L
                val netFollowerTarget = (sim.gainedFollowers - sim.unfollowedCount).coerceAtLeast(1L)
                val newPost = CreatorPost(
                    userId = currentUserId,
                    mediaType = mediaType,
                    mediaKey = resolvedMediaKey,
                    mediaKeys = resolvedMediaKeys,
                    videoUrl = resolvedVideoUrl,
                    caption = caption.trim().ifBlank {
                        when {
                            isReel -> "New reel drop! Watch till the end."
                            mediaType == "VIDEO" -> "Fresh creator video cut."
                            else -> "Fresh creator frame."
                        }
                    },
                    altText = altText.trim().take(240),
                    audience = audience.ifBlank { "PUBLIC" },
                    filterPreset = filterPreset.ifBlank { "ORIGINAL" },
                    brightnessAdj = brightnessAdj.coerceIn(-0.5f, 0.5f).toDouble(),
                    contrastAdj = contrastAdj.coerceIn(0.5f, 1.8f).toDouble(),
                    saturationAdj = saturationAdj.coerceIn(0f, 2f).toDouble(),
                    trimStartSec = trimStartSec.coerceAtLeast(0L),
                    trimEndSec = trimEndSec.coerceAtLeast(0L),
                    scheduledForEpochMs = if (isScheduled) scheduledForEpochMs else 0L,
                    status = if (isScheduled) "SCHEDULED" else "PUBLISHED",
                    hashtags = hashtags,
                    location = location.trim(),
                    taggedUsers = taggedUsers.take(10),
                    audioTrack = if (isVideo) audioTrack else "",
                    qualityScore = sim.qualityScore,
                    viralBoost = false,
                    likesCount = 0L,
                    commentsCount = 0L,
                    sharesCount = 0L,
                    savesCount = 0L,
                    viewsCount = 0L,
                    avgWatchSeconds = sim.avgWatchSeconds,
                    completionRatePct = (54L + (sim.qualityScore / 3L)).coerceIn(38L, 96L),
                    likedByPlayer = false,
                    savedByPlayer = false,
                    sponsoredBrand = activeDeal?.brandName ?: "",
                    sampleComments = emptyList(),
                    targetLikes = sim.likesCount.coerceAtLeast(5L),
                    targetComments = sim.commentsCount.coerceAtLeast(1L),
                    targetShares = sim.sharesCount.coerceAtLeast(1L),
                    targetViews = sim.viewsCount.coerceAtLeast(25L),
                    targetFollowers = netFollowerTarget,
                    publishedEpochMs = if (isScheduled) scheduledForEpochMs else nowMs,
                    lastSimulatedEpochMs = nowMs
                )

                val createRes = repository.createPost(currentUserId, newPost)
                val postId = createRes.getOrNull()
                if (createRes.isFailure || postId.isNullOrBlank()) {
                    _snackbarEvents.tryEmit("Couldn't publish post. Please try again.")
                    return@launch
                }

                var updatedCoins = (profile.coins + sim.coinReward).coerceIn(0L, 2_000_000_000L)
                var updatedReputation = (profile.reputation + if (sim.viralBoost) 8L else 3L)
                    .coerceAtMost(1000L)

                repository.addTransaction(
                    userId = currentUserId,
                    title = if (sim.viralBoost) "Viral ${if (isReel) "Reel" else "Post"} Bonus" else "Published ${if (isReel) "Reel" else "Photo"}",
                    category = "REWARD",
                    amount = sim.coinReward,
                    balanceAfter = updatedCoins
                )

                // Handle Brand Sponsorship Deliverable immediately upon publishing
                if (activeDeal != null) {
                    val nextDone = (activeDeal.completedPosts + 1L).coerceAtMost(activeDeal.requiredPosts)
                    val completedNow = nextDone >= activeDeal.requiredPosts
                    val nextStatus = if (completedNow) "COMPLETED" else "ACTIVE"
                    repository.updateSponsorshipProgress(currentUserId, activeDeal.id, nextDone, nextStatus)
                    if (completedNow) {
                        updatedCoins = (updatedCoins + activeDeal.rewardCoins).coerceIn(0L, 2_000_000_000L)
                        updatedReputation = (updatedReputation + activeDeal.reputationBoost).coerceAtMost(1000L)
                        repository.addTransaction(
                            userId = currentUserId,
                            title = "Sponsorship: ${activeDeal.brandName}",
                            category = "SPONSORSHIP",
                            amount = activeDeal.rewardCoins,
                            balanceAfter = updatedCoins
                        )
                        emitInAppAndPersistNotification(
                            type = "BRAND",
                            title = "${activeDeal.brandName} Payout!",
                            actorHandle = activeDeal.brandName.lowercase().replace(" ", "_"),
                            message = "Campaign completed! Earned +${formatCompactCount(activeDeal.rewardCoins)} coins & +${activeDeal.reputationBoost} rep.",
                            deepLinkDestination = "dashboard"
                        )
                    }
                }

                repository.updateGameplayStats(
                    userId = currentUserId,
                    fields = mapOf(
                        "coins" to updatedCoins,
                        "reputation" to updatedReputation,
                        "lastWorldSyncEpochMs" to nowMs
                    )
                )

                _snackbarEvents.tryEmit(
                    "Published! +${sim.coinReward} coins • Engagement will grow naturally over the coming hours and days."
                )
            } finally {
                _isPublishing.value = false
            }
        }
    }

    fun toggleLikeOwnPost(post: CreatorPost) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val nextLiked = !post.likedByPlayer
            if (nextLiked && !checkAndConsumeQuota(profile, QuotaAction.LIKE)) return@launch
            val delta = when {
                nextLiked -> 1L
                post.likesCount > 0L -> -1L
                else -> 0L
            }
            val postUpdates = mutableMapOf<String, Any>("likedByPlayer" to nextLiked)
            if (delta != 0L) {
                postUpdates["likesCount"] = FieldValue.increment(delta)
            }
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = postUpdates
            )
            if (delta > 0L || (delta < 0L && profile.totalLikes > 0L)) {
                repository.updateGameplayStats(
                    userId = currentUserId,
                    fields = mapOf("totalLikes" to FieldValue.increment(delta))
                )
            }
        }
    }

    fun toggleSaveOwnPost(post: CreatorPost) {
        viewModelScope.launch {
            val nextSaved = !post.savedByPlayer
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = mapOf(
                    "savedByPlayer" to nextSaved,
                    "savesCount" to FieldValue.increment(if (nextSaved) 1L else if (post.savesCount > 0L) -1L else 0L)
                )
            )
            _snackbarEvents.tryEmit(if (nextSaved) "Saved to collection" else "Removed from saved")
        }
    }

    fun addCommentToOwnPost(post: CreatorPost, commentText: String) {
        val profile = currentProfile() ?: return
        val trimmed = commentText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            if (!checkAndConsumeQuota(profile, QuotaAction.COMMENT)) return@launch
            val entry = "${profile.username}|$trimmed"
            val latestComments = posts.value.firstOrNull { it.id == post.id }?.sampleComments ?: post.sampleComments
            val updatedList = (listOf(entry) + latestComments).take(20)
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = mapOf(
                    "sampleComments" to updatedList,
                    "commentsCount" to FieldValue.increment(1L)
                )
            )
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf("totalComments" to FieldValue.increment(1L))
            )
        }
    }

    fun shareOwnPost(post: CreatorPost) {
        if (currentProfile() == null) return
        viewModelScope.launch {
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = mapOf(
                    "sharesCount" to FieldValue.increment(1L),
                    "viewsCount" to FieldValue.increment(15L)
                )
            )
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "totalShares" to FieldValue.increment(1L),
                    "totalReach" to FieldValue.increment(15L)
                )
            )
            _snackbarEvents.tryEmit("Post link shared! +15 reach")
        }
    }

    fun recordReelWatchStats(post: CreatorPost, watchedSeconds: Long, completionPct: Long) {
        if (post.id.isBlank() || watchedSeconds <= 1L) return
        viewModelScope.launch {
            val blendedWatch = ((post.avgWatchSeconds + watchedSeconds) / 2L).coerceIn(1L, 600L)
            val blendedCompletion = ((post.completionRatePct + completionPct) / 2L).coerceIn(5L, 100L)
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = mapOf(
                    "viewsCount" to FieldValue.increment(1L),
                    "avgWatchSeconds" to blendedWatch,
                    "completionRatePct" to blendedCompletion
                )
            )
        }
    }

    fun deleteOwnPost(post: CreatorPost) {
        viewModelScope.launch {
            val res = repository.deletePost(currentUserId, post.id)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Post deleted")
            } else {
                _snackbarEvents.tryEmit("Could not delete post")
            }
        }
    }

    fun toggleLikeDirectoryPost(personaId: String) {
        val profile = currentProfile() ?: return
        val current = _likedDirectoryPosts.value
        val liking = personaId !in current
        viewModelScope.launch {
            if (liking && !checkAndConsumeQuota(profile, QuotaAction.LIKE)) return@launch
            _likedDirectoryPosts.value = if (liking) current + personaId else current - personaId
        }
    }

    fun toggleSaveDirectoryPost(personaId: String) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val existing = (profile.savedDirectoryPostIds + _savedDirectoryPosts.value).distinct()
            val updated = if (personaId in existing) existing - personaId else (existing + personaId).take(100)
            _savedDirectoryPosts.value = updated.toSet()
            repository.updateSafetyAndSavedState(
                userId = currentUserId,
                fields = mapOf("savedDirectoryPostIds" to updated)
            )
            _snackbarEvents.tryEmit(if (personaId in updated) "Saved to bookmarks" else "Removed from bookmarks")
        }
    }

    fun toggleBlockAccount(accountId: String, handle: String) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val alreadyBlocked = accountId in profile.blockedAccountIds
            val updated = if (alreadyBlocked) {
                profile.blockedAccountIds - accountId
            } else {
                (profile.blockedAccountIds + accountId).distinct().take(100)
            }
            val res = repository.updateSafetyAndSavedState(
                userId = currentUserId,
                fields = mapOf("blockedAccountIds" to updated)
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(
                    if (alreadyBlocked) "Unblocked @$handle" else "Blocked @$handle. Their content is now hidden."
                )
            }
        }
    }

    fun reportContent(contentId: String, reason: String) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val updated = (profile.reportedContentIds + "$contentId:$reason").distinct().take(100)
            repository.updateSafetyAndSavedState(
                userId = currentUserId,
                fields = mapOf("reportedContentIds" to updated)
            )
            _snackbarEvents.tryEmit("Report submitted ($reason). Thank you for keeping FameGram safe.")
        }
    }

    // --- STORIES ---

    fun publishStory(
        mediaType: String,
        mediaKey: String,
        overlayText: String,
        sticker: String,
        musicTrack: String,
        videoUrl: String = "",
        mentions: List<String> = emptyList(),
        location: String = "",
        pollQuestion: String = "",
        pollOptions: List<String> = emptyList(),
        questionPrompt: String = "",
        countdownTitle: String = "",
        countdownEpochMs: Long = 0L,
        linkUrl: String = "",
        audience: String = "PUBLIC"
    ) {
        val profile = currentProfile() ?: return
        if (_isPublishing.value) return
        viewModelScope.launch {
            if (!checkAndConsumeQuota(profile, QuotaAction.STORY)) return@launch
            _isPublishing.value = true
            try {
                val sim = FollowerSimulationEngine.simulateStoryEngagement(
                    currentFollowers = profile.followerCount,
                    overlayText = overlayText,
                    sticker = sticker,
                    musicTrack = musicTrack,
                    knownFollowerHandles = followers.value.map { it.username }
                )
                val resolvedMediaKey = mediaKey.ifBlank { "preset_lifestyle" }
                val resolvedVideo = if (mediaType == "VIDEO") {
                    videoUrl.ifBlank { ReelsCatalog.defaultVideoForPreset(resolvedMediaKey) }
                } else {
                    ""
                }
                val nowMs = System.currentTimeMillis()
                val cleanPollOpts = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4)
                val story = CreatorStory(
                    userId = currentUserId,
                    mediaType = mediaType,
                    mediaKey = resolvedMediaKey,
                    videoUrl = resolvedVideo,
                    overlayText = overlayText.trim(),
                    sticker = sticker,
                    musicTrack = musicTrack,
                    mentions = mentions.take(8),
                    location = location.trim().take(80),
                    pollQuestion = pollQuestion.trim().take(120),
                    pollOptions = cleanPollOpts,
                    pollVotes = List(cleanPollOpts.size) { 0L },
                    questionPrompt = questionPrompt.trim().take(120),
                    countdownTitle = countdownTitle.trim().take(80),
                    countdownEpochMs = countdownEpochMs,
                    linkUrl = linkUrl.trim().take(200),
                    audience = audience.ifBlank { "PUBLIC" },
                    viewsCount = 0L,
                    reactionsCount = 0L,
                    viewers = emptyList(),
                    replies = emptyList(),
                    highlightTitle = "",
                    expiresAtEpochMs = nowMs + WorldClockEngine.ONE_DAY_MS,
                    targetViews = sim.viewsCount.coerceAtLeast(18L),
                    targetReactions = sim.reactionsCount.coerceAtLeast(3L),
                    targetFollowers = sim.gainedFollowers.coerceAtLeast(1L),
                    publishedEpochMs = nowMs,
                    lastSimulatedEpochMs = nowMs
                )
                val res = repository.createStory(currentUserId, story)
                val storyId = res.getOrNull()
                if (res.isFailure || storyId.isNullOrBlank()) {
                    _snackbarEvents.tryEmit("Failed to publish story.")
                    return@launch
                }

                val newCoins = (profile.coins + sim.coinReward).coerceIn(0L, 2_000_000_000L)
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Published 24h Story",
                    category = "REWARD",
                    amount = sim.coinReward,
                    balanceAfter = newCoins
                )
                repository.updateGameplayStats(
                    userId = currentUserId,
                    fields = mapOf(
                        "coins" to newCoins,
                        "lastWorldSyncEpochMs" to nowMs
                    )
                )
                _snackbarEvents.tryEmit(
                    "Story is live for 24h! +${sim.coinReward} coins • Views & reactions will build naturally over 24 hours."
                )
            } finally {
                _isPublishing.value = false
            }
        }
    }

    /**
     * Persistent Real-World Timeline Ticker (1 real-world second = 1 simulated second by default).
     * Runs Offline Catch-Up on first load/resume and smoothly advances multi-day post/story
     * curves without instant dumping or duplicate counting.
     */
    private fun startRealWorldTimelineTicker() {
        viewModelScope.launch {
            while (true) {
                delay(if (initialOfflineSyncDone) 12_000L else 1_800L)
                val profile = currentProfile() ?: continue
                runWorldSimulationTick(profile = profile, forcedSimulatedAdvanceMs = 0L)
            }
        }
    }

    fun syncOfflineWorldNow() {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            runWorldSimulationTick(profile = profile, forcedSimulatedAdvanceMs = 0L)
        }
    }

    /**
     * Developer-only time-speed control (`1x`, `10x`, `60x`). Ignored in release builds.
     */
    fun setWorldSpeedMultiplier(multiplier: Long) {
        if (!BuildConfig.DEBUG) return
        val clamped = multiplier.coerceIn(1L, 60L)
        viewModelScope.launch {
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf("worldSpeedMultiplier" to clamped)
            )
            _snackbarEvents.tryEmit("Dev Timeline Speed set to ${clamped}x")
        }
    }

    /**
     * Developer-only fast-forward helper (e.g. +1h, +6h, +24h) to inspect multi-day curves cleanly.
     */
    fun fastForwardWorldHours(hours: Long) {
        if (!BuildConfig.DEBUG) return
        val profile = currentProfile() ?: return
        val safeHours = hours.coerceIn(1L, 168L)
        viewModelScope.launch {
            runWorldSimulationTick(
                profile = profile,
                forcedSimulatedAdvanceMs = safeHours * WorldClockEngine.ONE_HOUR_MS
            )
            _snackbarEvents.tryEmit("Dev Timeline advanced +${safeHours}h across posts & stories!")
        }
    }

    private suspend fun runWorldSimulationTick(
        profile: PlayerProfile,
        forcedSimulatedAdvanceMs: Long
    ) {
        if (isWorldSyncInFlight) return
        isWorldSyncInFlight = true
        try {
            val realNowMs = System.currentTimeMillis()
            val lastSync = if (profile.lastWorldSyncEpochMs > 0L) profile.lastWorldSyncEpochMs else realNowMs
            val effectiveSpeed = if (BuildConfig.DEBUG) profile.worldSpeedMultiplier.coerceIn(1L, 60L) else 1L

            val summary = if (forcedSimulatedAdvanceMs > 0L) {
                // Shift virtual `lastSync` backwards by `forcedSimulatedAdvanceMs` so WorldClockEngine computes exact forward delta
                WorldClockEngine.computeOfflineCatchUp(
                    lastSyncEpochMs = realNowMs - forcedSimulatedAdvanceMs,
                    realNowMs = realNowMs,
                    speedMultiplier = 1L,
                    posts = posts.value.map { p ->
                        val basePub = if (p.publishedEpochMs > 0L) p.publishedEpochMs else (p.createdAt?.toDate()?.time ?: realNowMs)
                        val baseLast = if (p.lastSimulatedEpochMs > 0L) p.lastSimulatedEpochMs else basePub
                        p.copy(
                            publishedEpochMs = basePub - forcedSimulatedAdvanceMs,
                            lastSimulatedEpochMs = baseLast - forcedSimulatedAdvanceMs
                        )
                    },
                    stories = stories.value.map { s ->
                        val basePub = if (s.publishedEpochMs > 0L) s.publishedEpochMs else (s.createdAt?.toDate()?.time ?: realNowMs)
                        val baseLast = if (s.lastSimulatedEpochMs > 0L) s.lastSimulatedEpochMs else basePub
                        s.copy(
                            publishedEpochMs = basePub - forcedSimulatedAdvanceMs,
                            lastSimulatedEpochMs = baseLast - forcedSimulatedAdvanceMs,
                            expiresAtEpochMs = if (s.expiresAtEpochMs > 0L) s.expiresAtEpochMs - forcedSimulatedAdvanceMs else 0L
                        )
                    },
                    currentFollowers = profile.followerCount,
                    knownFollowerHandles = followers.value.map { it.username }
                )
            } else {
                WorldClockEngine.computeOfflineCatchUp(
                    lastSyncEpochMs = lastSync,
                    realNowMs = realNowMs,
                    speedMultiplier = effectiveSpeed,
                    posts = posts.value,
                    stories = stories.value,
                    currentFollowers = profile.followerCount,
                    knownFollowerHandles = followers.value.map { it.username }
                )
            }

            val wasAwayLong = !initialOfflineSyncDone && summary.elapsedRealMs >= 5L * WorldClockEngine.ONE_MINUTE_MS
            initialOfflineSyncDone = true

            // Apply post deltas
            summary.postDeltas.forEach { d ->
                val updates = mutableMapOf<String, Any>(
                    "lastSimulatedEpochMs" to d.newLastSimulatedEpochMs
                )
                if (forcedSimulatedAdvanceMs > 0L) {
                    val existingPost = posts.value.firstOrNull { it.id == d.postId }
                    if (existingPost != null) {
                        val basePub = if (existingPost.publishedEpochMs > 0L) existingPost.publishedEpochMs else realNowMs
                        updates["publishedEpochMs"] = (basePub - forcedSimulatedAdvanceMs).coerceAtLeast(1L)
                    }
                }
                if (d.viewsDelta > 0L) updates["viewsCount"] = FieldValue.increment(d.viewsDelta)
                if (d.likesDelta > 0L) updates["likesCount"] = FieldValue.increment(d.likesDelta)
                if (d.commentsDelta > 0L) updates["commentsCount"] = FieldValue.increment(d.commentsDelta)
                if (d.sharesDelta > 0L) updates["sharesCount"] = FieldValue.increment(d.sharesDelta)
                if (d.savesDelta > 0L) updates["savesCount"] = FieldValue.increment(d.savesDelta)
                if (d.viralJustTriggered) {
                    updates["viralBoost"] = true
                    emitInAppAndPersistNotification(
                        type = "VIRAL",
                        title = "Your Post Is Going Viral!",
                        actorHandle = "famegram",
                        message = "Explore & Reels pushed your post! +${formatCompactCount(d.viewsDelta)} fresh views just rolled in.",
                        relatedPostId = d.postId,
                        deepLinkDestination = "reels"
                    )
                }
                if (d.newComments.isNotEmpty()) {
                    val existing = posts.value.firstOrNull { it.id == d.postId }?.sampleComments ?: emptyList()
                    updates["sampleComments"] = (d.newComments + existing).distinct().take(20)
                }
                repository.updatePostInteraction(currentUserId, d.postId, updates)
            }

            // Apply story deltas
            summary.storyDeltas.forEach { d ->
                val updates = mutableMapOf<String, Any>(
                    "lastSimulatedEpochMs" to d.newLastSimulatedEpochMs
                )
                if (d.viewsDelta > 0L) updates["viewsCount"] = FieldValue.increment(d.viewsDelta)
                if (d.reactionsDelta > 0L) updates["reactionsCount"] = FieldValue.increment(d.reactionsDelta)
                if (d.newViewers.isNotEmpty()) {
                    val existing = stories.value.firstOrNull { it.id == d.storyId }?.viewers ?: emptyList()
                    val encoded = d.newViewers.map { QuotaAndLoyaltyEngine.encodeStoryViewer(it) }
                    updates["viewers"] = (encoded + existing).distinct().take(50)
                }
                if (d.newReplies.isNotEmpty()) {
                    val existing = stories.value.firstOrNull { it.id == d.storyId }?.replies ?: emptyList()
                    updates["replies"] = (d.newReplies + existing).distinct().take(20)
                }
                repository.updateStoryEngagement(currentUserId, d.storyId, updates)
            }

            // Add realistic organic simulated follower profiles when followers grow
            val netFollowerDelta = summary.totalNewFollowers - summary.totalLostFollowers
            if (summary.totalNewFollowers > 0L) {
                val rosterCount = summary.totalNewFollowers.coerceAtMost(8L).toInt()
                val generated = FollowerSimulationEngine.generateSimulatedFollowers(
                    ownerUserId = currentUserId,
                    count = rosterCount,
                    source = "ORGANIC"
                )
                repository.addSimulatedFollowersBatch(currentUserId, generated)
            }

            val profileUpdates = mutableMapOf<String, Any>("lastWorldSyncEpochMs" to realNowMs)
            if (summary.totalNewLikes > 0L) profileUpdates["totalLikes"] = FieldValue.increment(summary.totalNewLikes)
            if (summary.totalNewComments > 0L) profileUpdates["totalComments"] = FieldValue.increment(summary.totalNewComments)
            if (summary.totalNewShares > 0L) profileUpdates["totalShares"] = FieldValue.increment(summary.totalNewShares)
            if (summary.totalNewViews > 0L) profileUpdates["totalReach"] = FieldValue.increment(summary.totalNewViews)
            if (summary.totalNewReelViews > 0L) profileUpdates["totalReelViews"] = FieldValue.increment(summary.totalNewReelViews)
            if (summary.totalNewStoryViews > 0L) profileUpdates["totalStoryViews"] = FieldValue.increment(summary.totalNewStoryViews)

            val nextFollowers = (profile.followerCount + netFollowerDelta).coerceIn(0L, 2_000_000_000L)
            if (netFollowerDelta != 0L) {
                val milestoneOutcome = evaluateMilestones(
                    profile = profile,
                    newFollowers = nextFollowers,
                    currentCoins = profile.coins
                )
                profileUpdates["followerCount"] = nextFollowers
                profileUpdates["verifiedBadge"] = profile.verifiedBadge || nextFollowers >= 10_000L
                profileUpdates["creatorBadgeTier"] = MilestoneAndTaskCatalog.badgeTierFor(nextFollowers)
                if (milestoneOutcome.unlockedIds != profile.unlockedMilestoneIds) {
                    profileUpdates["unlockedMilestoneIds"] = milestoneOutcome.unlockedIds
                }
                if (milestoneOutcome.newCoins != profile.coins) {
                    profileUpdates["coins"] = milestoneOutcome.newCoins
                }
                if (summary.totalNewFollowers >= 5L || wasAwayLong) {
                    profileUpdates["growthHistory"] = (profile.growthHistory + nextFollowers).takeLast(30)
                }
            }

            repository.updateGameplayStats(currentUserId, profileUpdates)

            // Offline AI check-in & Collab invite when returning from >= 45m away (or fast-forward)
            if (summary.triggerOfflineAiPersonaId != null) {
                val p = CelebrityCatalog.findById(summary.triggerOfflineAiPersonaId)
                if (p != null) {
                    val checkIn = "Hey! Just saw your recent FameGram activity — your engagement curve is looking super steady. What are you dropping next?"
                    repository.addChatMessage(currentUserId, p.id, "AI", checkIn)
                    repository.upsertChatThread(
                        userId = currentUserId,
                        contactId = p.id,
                        contactName = p.name,
                        contactHandle = p.handle,
                        contactRole = p.role.name,
                        relationshipLevel = (chatThreads.value.firstOrNull { it.contactId == p.id }?.relationshipLevel ?: 20L),
                        lastMessage = checkIn,
                        unreadCount = 1L
                    )
                    emitInAppAndPersistNotification(
                        type = "CELEB",
                        title = "${p.name} sent a DM",
                        actorHandle = p.handle,
                        senderId = p.id,
                        message = checkIn,
                        relatedConversationId = p.id,
                        deepLinkDestination = "chat:${p.id}"
                    )
                }
            }

            if (summary.triggerCollabInvite) {
                seedEligibleCollaborations(nextFollowers, profile.reputation)
            }

            if (wasAwayLong && summary.hasMeaningfulEvents) {
                val msg = buildString {
                    append("While you were away: ")
                    if (summary.totalNewFollowers > 0L) append("+${formatCompactCount(summary.totalNewFollowers)} followers ")
                    if (summary.totalNewLikes > 0L) append("+${formatCompactCount(summary.totalNewLikes)} likes ")
                    if (summary.totalNewComments > 0L) append("+${formatCompactCount(summary.totalNewComments)} comments ")
                    if (summary.totalNewStoryViews > 0L) append("+${formatCompactCount(summary.totalNewStoryViews)} story views")
                }.trim()
                emitInAppAndPersistNotification(
                    type = "FOLLOW",
                    title = "Offline Catch-Up Summary",
                    actorHandle = "famegram",
                    message = msg,
                    deepLinkDestination = "notifications",
                    eventId = "catchup_${realNowMs / (10L * WorldClockEngine.ONE_MINUTE_MS)}"
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.w(TAG, "Real-world timeline tick skipped", e)
        } finally {
            isWorldSyncInFlight = false
        }
    }

    // --- NOTIFICATIONS & FCM MANAGEMENT ---

    fun updateNotificationPreferences(prefs: NotificationPreferences) {
        viewModelScope.launch {
            repository.saveNotificationPreferences(currentUserId, prefs)
        }
    }

    fun markNotificationOnboardingSeen() {
        val current = notificationPreferences.value
        if (!current.permissionOnboardingSeen) {
            updateNotificationPreferences(current.copy(permissionOnboardingSeen = true))
        }
    }

    fun registerFcmToken(token: String) {
        if (token.isBlank()) return
        viewModelScope.launch {
            repository.upsertFcmToken(currentUserId, token)
        }
    }

    fun sendTestNotification(context: Context) {
        val prefs = notificationPreferences.value
        val payload = DeepLinkPayload(
            destination = "notifications",
            title = "FameGram Push Active!",
            body = "Notifications are configured across all 7 channels (including Calls & Live). Tap to open Activity.",
            type = "SYSTEM",
            actorHandle = "famegram",
            eventId = "test_${System.currentTimeMillis()}"
        )
        NotificationChannels.dispatchNotification(
            context = context,
            payload = payload,
            preferences = prefs,
            forceSystemTray = true
        )
        _snackbarEvents.tryEmit("Test notification sent to your Android notification shade!")
    }

    private suspend fun emitInAppAndPersistNotification(
        type: String,
        title: String,
        actorHandle: String,
        message: String,
        senderId: String = "",
        relatedPostId: String = "",
        relatedConversationId: String = "",
        relatedProfileId: String = "",
        deepLinkDestination: String = "",
        eventId: String = ""
    ) {
        repository.addNotification(
            userId = currentUserId,
            type = type,
            title = title,
            actorHandle = actorHandle,
            senderId = senderId,
            message = message,
            relatedPostId = relatedPostId,
            relatedConversationId = relatedConversationId,
            relatedProfileId = relatedProfileId,
            deepLinkDestination = deepLinkDestination,
            eventId = eventId
        )
        val prefs = notificationPreferences.value
        if (prefs.inAppBannersEnabled && WorldClockEngine.isNotificationTypeEnabled(prefs, type)) {
            InAppNotificationBus.emit(
                DeepLinkPayload(
                    destination = deepLinkDestination.ifBlank { "notifications" },
                    title = title.ifBlank { "@$actorHandle" },
                    body = message,
                    type = type,
                    actorHandle = actorHandle,
                    eventId = eventId
                )
            )
        }
    }

    // --- COLLABORATION MARKETPLACE & CREATOR EVENTS ---

    fun scoutCollaborationInvites() {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val added = seedEligibleCollaborations(profile.followerCount, profile.reputation)
            _snackbarEvents.tryEmit(
                if (added > 0) "$added new collaboration / VIP event invite(s) arrived!"
                else "Grow your followers & reputation to unlock bigger creator collabs & red carpet invites."
            )
        }
    }

    private suspend fun seedEligibleCollaborations(followerCount: Long, reputation: Long): Int {
        val existingIds = collaborations.value.map { it.id }.toSet()
        val nowMs = System.currentTimeMillis()
        val catalog = listOf(
            CollaborationInvite(
                id = "collab_maya_reel",
                userId = currentUserId,
                partnerId = "bestfriend_maya",
                partnerName = "Maya Kapoor",
                partnerHandle = "maya.vibes",
                partnerRole = "BEST_FRIEND",
                collabType = "JOINT_REEL",
                title = "Day-in-the-Life Split Screen Reel",
                description = "Co-create a behind-the-scenes creator reel with Maya to cross-pollinate your early audience.",
                rewardCoins = 180L,
                followerBoost = 120L,
                reputationBoost = 8L,
                minFollowers = 0L,
                expiresAtEpochMs = nowMs + 5L * WorldClockEngine.ONE_DAY_MS,
                status = "INVITED"
            ),
            CollaborationInvite(
                id = "collab_arjun_post",
                userId = currentUserId,
                partnerId = "inf_arjun",
                partnerName = "Arjun Rao",
                partnerHandle = "arjun.creates",
                partnerRole = "INFLUENCER",
                collabType = "JOINT_POST",
                title = "Creator Lighting & Framing Breakdown",
                description = "Joint carousel post showcasing mobile creator setups with Arjun Rao.",
                rewardCoins = 420L,
                followerBoost = 650L,
                reputationBoost = 14L,
                minFollowers = 250L,
                expiresAtEpochMs = nowMs + 7L * WorldClockEngine.ONE_DAY_MS,
                status = "INVITED"
            ),
            CollaborationInvite(
                id = "event_nova_launch",
                userId = currentUserId,
                partnerId = "brand_nova",
                partnerName = "Nova Style Studio",
                partnerHandle = "novastyle.hq",
                partnerRole = "BRAND",
                collabType = "BRAND_LAUNCH",
                title = "Nova Autumn Capsule Launch Night",
                description = "Exclusive creator preview event with live stories, styling booths, and VIP press.",
                rewardCoins = 1_200L,
                followerBoost = 2_400L,
                reputationBoost = 22L,
                minFollowers = 2_000L,
                expiresAtEpochMs = nowMs + 7L * WorldClockEngine.ONE_DAY_MS,
                status = "INVITED"
            ),
            CollaborationInvite(
                id = "event_rising_awards",
                userId = currentUserId,
                partnerId = "celeb_diljit",
                partnerName = "Diljit Dosanjh",
                partnerHandle = "diljitdosanjh",
                partnerRole = "CELEBRITY",
                collabType = "AWARD_CEREMONY",
                title = "FameGram Global Creators Gala",
                description = "Red carpet invite to the annual Creator Awards alongside top music & culture icons.",
                rewardCoins = 4_500L,
                followerBoost = 15_000L,
                reputationBoost = 35L,
                minFollowers = 10_000L,
                expiresAtEpochMs = nowMs + 10L * WorldClockEngine.ONE_DAY_MS,
                status = "INVITED"
            ),
            CollaborationInvite(
                id = "event_met_vip",
                userId = currentUserId,
                partnerId = "celeb_zendaya",
                partnerName = "Zendaya",
                partnerHandle = "zendaya",
                partnerRole = "CELEBRITY",
                collabType = "VIP_EVENT",
                title = "Front-Row Fashion Week VIP Lounge",
                description = "Ultra-exclusive fashion week front-row & afterparty reel drop with global icons.",
                rewardCoins = 18_000L,
                followerBoost = 85_000L,
                reputationBoost = 55L,
                minFollowers = 100_000L,
                expiresAtEpochMs = nowMs + 14L * WorldClockEngine.ONE_DAY_MS,
                status = "INVITED"
            )
        )

        var added = 0
        catalog.forEach { item ->
            if (item.id !in existingIds && followerCount >= item.minFollowers) {
                val res = repository.createCollaboration(currentUserId, item.id, item)
                if (res.isSuccess) {
                    added++
                    emitInAppAndPersistNotification(
                        type = "COLLAB",
                        title = "New Invite: ${item.title}",
                        actorHandle = item.partnerHandle,
                        senderId = item.partnerId,
                        message = "${item.partnerName} invited you (+${formatCompactCount(item.rewardCoins)} coins, +${formatCompactCount(item.followerBoost)} fans).",
                        deepLinkDestination = "collaborations",
                        eventId = "collab_invite_${item.id}"
                    )
                }
            }
        }
        return added
    }

    fun acceptCollaboration(collab: CollaborationInvite) {
        if (collab.status !in listOf("INVITED", "NEGOTIATING")) return
        viewModelScope.launch {
            val res = repository.updateCollaboration(currentUserId, collab.id, mapOf("status" to "ACCEPTED"))
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Accepted \"${collab.title}\"! Tap Publish & Collect when ready.")
            }
        }
    }

    fun negotiateCollaboration(collab: CollaborationInvite) {
        if (collab.status != "INVITED") return
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val bonusMultiplier = if (profile.reputation >= 50L) 1.30 else 1.20
            val boostedCoins = (collab.rewardCoins * bonusMultiplier).toLong().coerceAtLeast(collab.rewardCoins + 50L)
            val res = repository.updateCollaboration(
                currentUserId,
                collab.id,
                mapOf(
                    "status" to "NEGOTIATING",
                    "rewardCoins" to boostedCoins
                )
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Negotiated! ${collab.partnerName} raised payout to +${formatCompactCount(boostedCoins)} coins.")
            }
        }
    }

    fun rejectCollaboration(collab: CollaborationInvite) {
        if (collab.status !in listOf("INVITED", "NEGOTIATING")) return
        viewModelScope.launch {
            val res = repository.updateCollaboration(currentUserId, collab.id, mapOf("status" to "REJECTED"))
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Declined \"${collab.title}\"")
            }
        }
    }

    fun completeCollaboration(collab: CollaborationInvite) {
        if (collab.status != "ACCEPTED") return
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val res = repository.updateCollaboration(currentUserId, collab.id, mapOf("status" to "COMPLETED"))
            if (res.isFailure) return@launch

            val nextFollowers = (profile.followerCount + collab.followerBoost).coerceIn(0L, 2_000_000_000L)
            val baseCoins = (profile.coins + collab.rewardCoins).coerceIn(0L, 2_000_000_000L)
            val milestoneOutcome = evaluateMilestones(profile, nextFollowers, baseCoins)
            val nextRep = (profile.reputation + collab.reputationBoost).coerceAtMost(1000L)

            repository.addTransaction(
                userId = currentUserId,
                title = "Collab: ${collab.title}",
                category = "SPONSORSHIP",
                amount = collab.rewardCoins,
                balanceAfter = milestoneOutcome.newCoins
            )
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "followerCount" to nextFollowers,
                    "coins" to milestoneOutcome.newCoins,
                    "reputation" to nextRep,
                    "verifiedBadge" to (profile.verifiedBadge || nextFollowers >= 10_000L),
                    "creatorBadgeTier" to MilestoneAndTaskCatalog.badgeTierFor(nextFollowers),
                    "unlockedMilestoneIds" to milestoneOutcome.unlockedIds,
                    "growthHistory" to (profile.growthHistory + nextFollowers).takeLast(30)
                )
            )
            emitInAppAndPersistNotification(
                type = "EVENT",
                title = "Completed: ${collab.title}",
                actorHandle = collab.partnerHandle,
                message = "Earned +${formatCompactCount(collab.rewardCoins)} coins, +${formatCompactCount(collab.followerBoost)} followers & +${collab.reputationBoost} rep!",
                deepLinkDestination = "collaborations"
            )
            _snackbarEvents.tryEmit("Completed \"${collab.title}\"! +${formatCompactCount(collab.followerBoost)} followers & +${formatCompactCount(collab.rewardCoins)} coins!")
        }
    }

    fun pinStoryToHighlight(storyId: String, title: String) {
        val profile = currentProfile() ?: return
        val clean = title.trim().take(32)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.pinStoryToHighlight(currentUserId, storyId, clean)
            val updatedHighlights = (profile.highlights + clean).distinct().take(20)
            repository.updateProfileCustomization(
                userId = currentUserId,
                fields = mapOf("highlights" to updatedHighlights)
            )
            _snackbarEvents.tryEmit("Pinned to Highlight \"$clean\"")
        }
    }

    fun deleteOwnStory(storyId: String) {
        if (storyId.isBlank()) return
        viewModelScope.launch {
            val res = repository.deleteStory(currentUserId, storyId)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Story deleted")
            } else {
                _snackbarEvents.tryEmit("Could not delete story")
            }
        }
    }

    fun sendStoryReplyOrReaction(
        persona: DirectoryPersona,
        storySummary: String,
        replyOrEmoji: String
    ) {
        val clean = replyOrEmoji.trim()
        if (clean.isEmpty()) return
        val messageText = if (clean.length <= 4) {
            "Reacted $clean to your story"
        } else {
            clean
        }
        sendAiMessage(
            persona = persona,
            rawMessage = messageText,
            replyToText = "Story: ${storySummary.take(60)}"
        )
        _snackbarEvents.tryEmit("Sent to @${persona.handle}")
    }

    // --- FOLLOW / UNFOLLOW CELEBRITIES & INFLUENCERS ---

    fun toggleFollowPersona(persona: DirectoryPersona) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val currentlyFollowing = persona.id in profile.followingIds
            val updatedList = if (currentlyFollowing) {
                profile.followingIds - persona.id
            } else {
                (profile.followingIds + persona.id).distinct().take(100)
            }
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "followingIds" to updatedList,
                    "followingCount" to updatedList.size.toLong()
                )
            )
            _snackbarEvents.tryEmit(
                if (currentlyFollowing) "Unfollowed @${persona.handle}" else "Following @${persona.handle}"
            )
        }
    }

    // --- AI DIRECT MESSAGES ---

    fun openChat(persona: DirectoryPersona) {
        _activeContactId.value = persona.id
        _aiChatState.value = AiChatUiState()
        viewModelScope.launch {
            val exists = chatThreads.value.any { it.contactId == persona.id }
            if (!exists) {
                repository.upsertChatThread(
                    userId = currentUserId,
                    contactId = persona.id,
                    contactName = persona.name,
                    contactHandle = persona.handle,
                    contactRole = persona.role.name,
                    relationshipLevel = if (persona.role == ContactRole.CELEBRITY) 10L else 25L,
                    lastMessage = persona.openerMessage,
                    unreadCount = 0L
                )
                repository.addChatMessage(
                    userId = currentUserId,
                    contactId = persona.id,
                    sender = "AI",
                    text = persona.openerMessage
                )
            } else {
                repository.markThreadRead(currentUserId, persona.id)
            }
        }
    }

    fun closeChat() {
        _activeContactId.value = null
        _aiChatState.value = AiChatUiState()
    }

    fun sendAiMessage(
        persona: DirectoryPersona,
        rawMessage: String,
        isRetry: Boolean = false,
        messageType: String = "TEXT",
        mediaUri: String = "",
        replyToText: String = "",
        voiceDurationSec: Long = 0L
    ) {
        val profile = currentProfile() ?: return
        val trimmed = rawMessage.trim()
        if (trimmed.isEmpty() || _aiChatState.value.isStreaming) return

        val nowMs = System.currentTimeMillis()
        val sig = "${persona.id}|$messageType|$trimmed"
        if (!isRetry && sig == lastDmSendSignature && (nowMs - lastDmSendEpochMs) < 1_500L) {
            return
        }
        lastDmSendSignature = sig
        lastDmSendEpochMs = nowMs

        viewModelScope.launch {
            if (!isRetry && !checkAndConsumeQuota(profile, QuotaAction.DIRECT_MESSAGE)) return@launch

            val currentThread = chatThreads.value.firstOrNull { it.contactId == persona.id }
            val currentRel = currentThread?.relationshipLevel ?: 15L
            val existingMemory = currentThread?.memorySummary ?: ""
            val historySnapshot = activeMessages.value

            if (!isRetry) {
                repository.addChatMessage(
                    userId = currentUserId,
                    contactId = persona.id,
                    sender = "PLAYER",
                    text = trimmed,
                    messageType = messageType,
                    mediaUri = mediaUri,
                    replyToText = replyToText,
                    voiceDurationSec = voiceDurationSec
                )
                repository.upsertChatThread(
                    userId = currentUserId,
                    contactId = persona.id,
                    contactName = persona.name,
                    contactHandle = persona.handle,
                    contactRole = persona.role.name,
                    relationshipLevel = currentRel,
                    lastMessage = trimmed,
                    unreadCount = 0L
                )
            }

            _aiChatState.value = AiChatUiState(isStreaming = true, streamingText = "")

            aiChatRepository.streamPersonaReply(
                persona = persona,
                playerProfile = profile,
                relationshipLevel = currentRel,
                recentHistory = historySnapshot,
                userMessage = trimmed,
                memorySummary = existingMemory
            ).collect { event ->
                when (event) {
                    is AiStreamEvent.Delta -> {
                        _aiChatState.value = AiChatUiState(
                            isStreaming = true,
                            streamingText = event.accumulatedText
                        )
                    }
                    is AiStreamEvent.Completed -> {
                        _aiChatState.value = AiChatUiState()
                        val relDelta = QuotaAndLoyaltyEngine.evaluateMessageRelationshipDelta(trimmed)
                        val nextRel = (currentRel + relDelta).coerceIn(0L, 100L)
                        val oldTier = QuotaAndLoyaltyEngine.tierForScore(currentRel)
                        val newTier = QuotaAndLoyaltyEngine.tierForScore(nextRel)
                        val updatedMemory = "Discussed: ${trimmed.take(70)} | Reply vibe: ${event.finalText.take(80)}".take(360)

                        repository.addChatMessage(currentUserId, persona.id, "AI", event.finalText)
                        repository.upsertChatThread(
                            userId = currentUserId,
                            contactId = persona.id,
                            contactName = persona.name,
                            contactHandle = persona.handle,
                            contactRole = persona.role.name,
                            relationshipLevel = nextRel,
                            lastMessage = event.finalText,
                            unreadCount = 0L,
                            memorySummary = updatedMemory
                        )
                        if (newTier.minScore > oldTier.minScore) {
                            _snackbarEvents.tryEmit(
                                "Loyalty Level Up! ${persona.name} is now your ${newTier.title} ($nextRel/100)!"
                            )
                        }
                        if (persona.role == ContactRole.CELEBRITY) {
                            repository.addNotification(
                                userId = currentUserId,
                                type = "CELEB",
                                actorHandle = persona.handle,
                                message = "Replied to your AI DM! Loyalty: ${newTier.title} ($nextRel/100)"
                            )
                        }
                    }
                    is AiStreamEvent.Error -> {
                        _aiChatState.value = AiChatUiState(
                            isStreaming = false,
                            streamingText = "",
                            errorMessage = event.message,
                            lastFailedMessage = trimmed
                        )
                    }
                }
            }
        }
    }

    fun togglePinThread(contactId: String, pinned: Boolean) {
        viewModelScope.launch {
            repository.updateChatThreadFlags(currentUserId, contactId, mapOf("pinned" to pinned))
            _snackbarEvents.tryEmit(if (pinned) "Chat pinned to top" else "Chat unpinned")
        }
    }

    fun toggleArchiveThread(contactId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.updateChatThreadFlags(currentUserId, contactId, mapOf("archived" to archived))
            _snackbarEvents.tryEmit(if (archived) "Chat archived" else "Chat moved back to inbox")
        }
    }

    fun acceptMessageRequest(contactId: String) {
        viewModelScope.launch {
            repository.updateChatThreadFlags(currentUserId, contactId, mapOf("isRequest" to false))
            _snackbarEvents.tryEmit("Message request accepted")
        }
    }

    fun reactToMessage(contactId: String, messageId: String, emoji: String) {
        viewModelScope.launch {
            repository.updateChatMessage(currentUserId, contactId, messageId, mapOf("reaction" to emoji))
        }
    }

    fun editChatMessage(contactId: String, messageId: String, newText: String) {
        val clean = newText.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repository.updateChatMessage(
                userId = currentUserId,
                contactId = contactId,
                messageId = messageId,
                updates = mapOf("text" to clean.take(1000), "edited" to true)
            )
            _snackbarEvents.tryEmit("Message edited")
        }
    }

    fun deleteChatMessage(contactId: String, messageId: String) {
        viewModelScope.launch {
            repository.updateChatMessage(
                userId = currentUserId,
                contactId = contactId,
                messageId = messageId,
                updates = mapOf("text" to "This message was unsent", "deleted" to true)
            )
            _snackbarEvents.tryEmit("Message unsent")
        }
    }

    // --- DUAL BILLING (PREMIUM MONTHLY + SANDBOX LIFETIME) & UNIFIED 3-CODE REDEMPTION ---

    fun submitPendingMonthlySubscription(purchaseToken: String, autoRenewing: Boolean) {
        viewModelScope.launch {
            val res = repository.submitMonthlySubscriptionForVerification(
                userId = currentUserId,
                purchaseToken = purchaseToken,
                autoRenewing = autoRenewing
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(
                    "Monthly subscription received! Awaiting Google Play Developer API server verification."
                )
            } else {
                _snackbarEvents.tryEmit("Could not sync subscription token. Tap Restore Subscription to retry.")
            }
        }
    }

    fun submitPendingSandboxPurchase(purchaseToken: String) {
        viewModelScope.launch {
            val res = repository.submitSandboxLifetimeForVerification(
                userId = currentUserId,
                purchaseToken = purchaseToken
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(
                    "Sandbox Lifetime purchase (₹99) received! Awaiting Google Play Developer API server verification."
                )
            } else {
                _snackbarEvents.tryEmit("Could not sync Sandbox purchase token. Tap Restore Purchases to retry.")
            }
        }
    }

    /**
     * Unified 3-code redemption supporting:
     * - `wasted` -> Lifetime Premium + Lifetime Sandbox
     * - `12345`  -> Sandbox for 1 year
     * - `1234`   -> Premium for 1 month
     */
    fun redeemAccessCode(code: String, onError: (String) -> Unit) {
        if (currentProfile() == null) return
        when (val result = QuotaAndLoyaltyEngine.validateAccessCode(code, BuildConfig.DEBUG)) {
            is AccessCodeValidationResult.UnlockedDev -> {
                viewModelScope.launch {
                    val res = repository.redeemDevAccessCode(currentUserId, result.grant)
                    if (res.isSuccess) {
                        when (result.grant) {
                            AccessCodeGrant.LIFETIME_ALL -> {
                                _premiumUnlockedEvent.value = true
                                emitInAppAndPersistNotification(
                                    type = "MILESTONE",
                                    title = "Lifetime VIP & Sandbox Unlocked!",
                                    actorHandle = "famegram_vip",
                                    message = "Access code applied: Lifetime FameGram Premium + Lifetime Sandbox unlocked!",
                                    deepLinkDestination = "premium"
                                )
                                _snackbarEvents.tryEmit("Unlocked Lifetime Premium + Lifetime Sandbox!")
                            }
                            AccessCodeGrant.SANDBOX_ONE_YEAR -> {
                                _sandboxUnlockedEvent.value = true
                                emitInAppAndPersistNotification(
                                    type = "MILESTONE",
                                    title = "Sandbox Unlocked (1 Year)",
                                    actorHandle = "famegram_sandbox",
                                    message = "Access code applied: Unlimited Sandbox unlocked for 1 year!",
                                    deepLinkDestination = "settings"
                                )
                                _snackbarEvents.tryEmit("Unlocked Sandbox for 1 year!")
                            }
                            AccessCodeGrant.PREMIUM_ONE_MONTH -> {
                                _premiumUnlockedEvent.value = true
                                emitInAppAndPersistNotification(
                                    type = "MILESTONE",
                                    title = "FameGram Premium Unlocked (1 Month)",
                                    actorHandle = "famegram_vip",
                                    message = "Access code applied: FameGram Premium unlocked for 1 month!",
                                    deepLinkDestination = "premium"
                                )
                                _snackbarEvents.tryEmit("Unlocked FameGram Premium for 1 month!")
                            }
                        }
                    } else {
                        onError("Could not redeem access code right now. Please try again.")
                    }
                }
            }
            AccessCodeValidationResult.RequiresBackendValidation -> {
                onError("Access codes in production builds require server-side verification via Cloud Functions.")
            }
            is AccessCodeValidationResult.Invalid -> {
                onError(result.message)
            }
        }
    }

    fun redeemPremiumAccessCode(code: String, onError: (String) -> Unit) {
        redeemAccessCode(code, onError)
    }

    fun deleteAccountAndData(onDeleted: () -> Unit) {
        if (_isDeletingAccount.value) return
        viewModelScope.launch {
            _isDeletingAccount.value = true
            try {
                val dataRes = repository.deleteAllUserData(currentUserId)
                if (dataRes.isFailure) {
                    _snackbarEvents.tryEmit("Could not delete cloud data. Please check your connection and try again.")
                    return@launch
                }
                try {
                    Firebase.auth.currentUser?.delete()
                } catch (e: Exception) {
                    Log.w(TAG, "Auth delete requires recent login; cloud data already erased.", e)
                }
                _snackbarEvents.tryEmit("Account data deleted.")
                onDeleted()
            } finally {
                _isDeletingAccount.value = false
            }
        }
    }

    // --- DAILY LOGIN, TASKS & CHALLENGES ---

    fun claimDailyLogin() {
        val profile = currentProfile() ?: return
        val today = currentDayKey()
        if (profile.lastLoginDayKey == today) {
            _snackbarEvents.tryEmit("Daily login already claimed today!")
            return
        }
        viewModelScope.launch {
            val reward = 25L
            val newCoins = profile.coins + reward
            val newStreak = profile.dailyLoginStreak + 1L
            val completedTasks = (profile.completedTaskIds + "task_daily_login").distinct().take(100)
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "coins" to newCoins,
                    "dailyLoginStreak" to newStreak,
                    "lastLoginDayKey" to today,
                    "completedTaskIds" to completedTasks
                )
            )
            repository.addTransaction(
                userId = currentUserId,
                title = "Daily Login Streak (Day $newStreak)",
                category = "DAILY",
                amount = reward,
                balanceAfter = newCoins
            )
            _snackbarEvents.tryEmit("Daily check-in claimed! +$reward Creator Coins")
        }
    }

    fun claimChallengeReward(taskId: String) {
        val profile = currentProfile() ?: return
        val task = MilestoneAndTaskCatalog.CHALLENGES.firstOrNull { it.id == taskId } ?: return
        if (taskId in profile.completedTaskIds) {
            _snackbarEvents.tryEmit("Reward already claimed!")
            return
        }
        if (taskId == "task_daily_login") {
            claimDailyLogin()
            return
        }
        val progress = calculateTaskProgress(taskId, profile)
        if (progress < task.targetValue) {
            _snackbarEvents.tryEmit("Keep going! Progress: $progress / ${task.targetValue}")
            return
        }
        viewModelScope.launch {
            val newCoins = profile.coins + task.rewardCoins
            val updatedTasks = (profile.completedTaskIds + taskId).distinct().take(100)
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "coins" to newCoins,
                    "reputation" to (profile.reputation + 5L).coerceAtMost(1000L),
                    "completedTaskIds" to updatedTasks
                )
            )
            repository.addTransaction(
                userId = currentUserId,
                title = "Task: ${task.title}",
                category = "TASK",
                amount = task.rewardCoins,
                balanceAfter = newCoins
            )
            _snackbarEvents.tryEmit("Claimed +${task.rewardCoins} coins for \"${task.title}\"!")
        }
    }

    fun calculateTaskProgress(taskId: String, profile: PlayerProfile): Long {
        val hasViral = posts.value.any { it.viralBoost }
        val hasCeleb = chatThreads.value.any { it.contactRole == "CELEBRITY" }
        val hasCollab = chatThreads.value.any { it.contactRole == "INFLUENCER" } ||
            posts.value.any { it.taggedUsers.isNotEmpty() }
        val completedSponsored = posts.value.count { it.sponsoredBrand.isNotBlank() }
        return MilestoneAndTaskCatalog.calculateChallengeProgress(
            taskId = taskId,
            profile = profile,
            postsCount = posts.value.size,
            storiesCount = stories.value.size,
            hasViralReel = hasViral,
            hasCelebChat = hasCeleb,
            hasInfluencerCollab = hasCollab,
            completedSponsoredPosts = completedSponsored
        )
    }

    // --- BRAND SPONSORSHIPS ---

    fun acceptSponsorship(deal: BrandSponsorship) {
        if (deal.status != "OFFERED") return
        viewModelScope.launch {
            val res = repository.updateSponsorshipStatus(currentUserId, deal.id, "ACTIVE")
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Accepted ${deal.brandName} deal! Select it when creating a ${deal.deliverableType}.")
            }
        }
    }

    fun declineSponsorship(deal: BrandSponsorship) {
        if (deal.status != "OFFERED") return
        viewModelScope.launch {
            val res = repository.updateSponsorshipStatus(currentUserId, deal.id, "DECLINED")
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Declined ${deal.brandName} offer")
            }
        }
    }

    fun refreshBrandOffers() {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val added = syncEligibleSponsorships(profile.followerCount, profile.reputation)
            _snackbarEvents.tryEmit(
                if (added > 0) "$added new brand sponsorship offer(s) arrived!"
                else "Grow your followers & reputation to unlock higher-tier brand deals."
            )
        }
    }

    private suspend fun syncEligibleSponsorships(followerCount: Long, reputation: Long): Int {
        val existingIds = sponsorships.value.map { it.id }.toSet()
        var addedCount = 0
        MilestoneAndTaskCatalog.SPONSORSHIP_TEMPLATES.forEach { tpl ->
            if (tpl.id !in existingIds &&
                followerCount >= tpl.minFollowers &&
                reputation >= tpl.minReputation
            ) {
                val res = repository.createSponsorship(
                    userId = currentUserId,
                    dealId = tpl.id,
                    deal = BrandSponsorship(
                        userId = currentUserId,
                        brandName = tpl.brandName,
                        category = tpl.category,
                        campaignTitle = tpl.campaignTitle,
                        description = tpl.description,
                        deliverableType = tpl.deliverableType,
                        requiredPosts = tpl.requiredPosts,
                        completedPosts = 0L,
                        rewardCoins = tpl.rewardCoins,
                        reputationBoost = tpl.reputationBoost,
                        minFollowers = tpl.minFollowers,
                        minReputation = tpl.minReputation,
                        deadlineDays = tpl.deadlineDays,
                        status = "OFFERED"
                    )
                )
                if (res.isSuccess) addedCount++
            }
        }
        return addedCount
    }

    // --- SANDBOX & FOLLOWER GENERATOR ---

    fun submitSandboxSecretCode(code: String, onError: (String) -> Unit) {
        redeemAccessCode(code, onError)
    }

    fun purchaseSandboxFollowers(requestedFollowers: Long) {
        val profile = currentProfile() ?: return
        val hasSandbox = QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(profile)
        val quote = FollowerSimulationEngine.calculateFollowerPurchase(
            currentFollowers = profile.followerCount,
            requestedFollowers = requestedFollowers,
            currentCoins = profile.coins,
            unlimitedSandbox = hasSandbox
        )
        if (quote.requestedFollowers <= 0L) {
            _snackbarEvents.tryEmit("Enter a valid follower count greater than 0.")
            return
        }
        if (!quote.canAfford) {
            _snackbarEvents.tryEmit(
                "Need ${formatCompactCount(quote.totalCost)} Creator Coins (you have ${formatCompactCount(profile.coins)})."
            )
            return
        }
        viewModelScope.launch {
            val newFollowerCount = (profile.followerCount + quote.requestedFollowers).coerceAtMost(2_000_000_000L)
            val newPurchasedTotal = (profile.purchasedFollowers + quote.requestedFollowers).coerceAtMost(2_000_000_000L)
            var nextCoins = if (hasSandbox) profile.coins else (profile.coins - quote.totalCost).coerceAtLeast(0L)

            // Generate realistic simulated follower profiles (capped batch for Firestore + deterministic paging for full list)
            val batchSize = quote.requestedFollowers.coerceAtMost(24L).toInt()
            val generatedUsers = FollowerSimulationEngine.generateSimulatedFollowers(
                ownerUserId = currentUserId,
                count = batchSize,
                source = "SANDBOX"
            )
            repository.addSimulatedFollowersBatch(currentUserId, generatedUsers)

            val txAmount = if (hasSandbox) 0L else -quote.totalCost
            repository.addTransaction(
                userId = currentUserId,
                title = "Follower Generator (+${formatCompactCount(quote.requestedFollowers)})",
                category = "SANDBOX",
                amount = txAmount,
                balanceAfter = nextCoins
            )

            val milestoneOutcome = evaluateMilestones(profile, newFollowerCount, nextCoins)
            nextCoins = milestoneOutcome.newCoins

            val nextReputation = (profile.reputation + when {
                quote.requestedFollowers >= 1_000_000L -> 80L
                quote.requestedFollowers >= 100_000L -> 40L
                quote.requestedFollowers >= 10_000L -> 20L
                else -> 6L
            }).coerceAtMost(1000L)

            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "followerCount" to newFollowerCount,
                    "purchasedFollowers" to newPurchasedTotal,
                    "coins" to nextCoins,
                    "reputation" to nextReputation,
                    "verifiedBadge" to (profile.verifiedBadge || newFollowerCount >= 10_000L),
                    "creatorBadgeTier" to MilestoneAndTaskCatalog.badgeTierFor(newFollowerCount),
                    "unlockedMilestoneIds" to milestoneOutcome.unlockedIds,
                    "growthHistory" to (profile.growthHistory + newFollowerCount).takeLast(30)
                )
            )

            syncEligibleSponsorships(newFollowerCount, nextReputation)

            val sampleName = generatedUsers.firstOrNull()?.username ?: "arjun.creates"
            repository.addNotification(
                userId = currentUserId,
                type = "FOLLOW",
                actorHandle = sampleName,
                message = "and ${formatCompactCount((quote.requestedFollowers - 1L).coerceAtLeast(0L))} simulated creators joined your audience!"
            )
            _snackbarEvents.tryEmit(
                "+${formatCompactCount(quote.requestedFollowers)} simulated followers joined your audience!"
            )
        }
    }

    // --- PROFILE CUSTOMIZATION & SETTINGS ---

    fun saveProfileCustomization(
        username: String,
        displayName: String,
        bio: String,
        website: String,
        category: String,
        avatarPreset: String,
        profileTheme: String,
        profileLayout: String,
        verifiedBadge: Boolean,
        coverBannerPreset: String? = null
    ) {
        val cleanHandle = username.trim().lowercase().replace(Regex("[^a-z0-9._]"), "")
        if (cleanHandle.length < 3 || cleanHandle.length > 30) {
            _snackbarEvents.tryEmit("Username must be 3–30 characters (letters, numbers, . or _).")
            return
        }
        val cleanName = displayName.trim()
        if (cleanName.isEmpty()) {
            _snackbarEvents.tryEmit("Display name cannot be empty.")
            return
        }
        viewModelScope.launch {
            val fields = mutableMapOf<String, Any>(
                "username" to cleanHandle,
                "displayName" to cleanName.take(50),
                "bio" to bio.trim().take(200),
                "website" to website.trim().take(120),
                "category" to category.trim().take(40),
                "avatarPreset" to avatarPreset.take(300),
                "profileTheme" to profileTheme,
                "profileLayout" to profileLayout,
                "verifiedBadge" to verifiedBadge
            )
            if (coverBannerPreset != null) {
                fields["coverBannerPreset"] = coverBannerPreset.take(300)
            }
            val res = repository.updateProfileCustomization(
                userId = currentUserId,
                fields = fields
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Profile saved!")
            } else {
                _snackbarEvents.tryEmit("Failed to save profile changes.")
            }
        }
    }

    fun toggleDarkMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.updateProfileCustomization(
                userId = currentUserId,
                fields = mapOf("darkMode" to enabled)
            )
        }
    }

    fun markNotificationsRead() {
        val unreadIds = notifications.value.filter { !it.readFlag }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(currentUserId, unreadIds)
        }
    }

    // --- MILESTONE EVALUATION ---

    private data class MilestoneOutcome(
        val unlockedIds: List<String>,
        val newCoins: Long
    )

    private suspend fun evaluateMilestones(
        profile: PlayerProfile,
        newFollowers: Long,
        currentCoins: Long
    ): MilestoneOutcome {
        val unlocked = profile.unlockedMilestoneIds.toMutableList()
        var runningCoins = currentCoins
        var highestNew: MilestoneDefinition? = null

        MilestoneAndTaskCatalog.MILESTONES.forEach { ms ->
            if (newFollowers >= ms.requiredFollowers && ms.id !in unlocked) {
                unlocked.add(ms.id)
                runningCoins += ms.rewardCoins
                highestNew = ms
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Milestone: ${ms.title}",
                    category = "MILESTONE",
                    amount = ms.rewardCoins,
                    balanceAfter = runningCoins
                )
                repository.addNotification(
                    userId = currentUserId,
                    type = "MILESTONE",
                    actorHandle = "famegram",
                    message = "Milestone Unlocked: ${ms.title} (${formatCompactCount(ms.requiredFollowers)} followers) • +${formatCompactCount(ms.rewardCoins)} coins!"
                )
            }
        }
        val topMilestone = highestNew
        if (topMilestone != null) {
            _celebrationMilestone.value = topMilestone
            // Fan & friend milestone DM reaction at 10K+
            if (topMilestone.requiredFollowers >= 10_000L) {
                val riya = CelebrityCatalog.findById("friend_riya")
                if (riya != null) {
                    val congrats = "NO WAY!! You just hit ${topMilestone.title} (${formatCompactCount(newFollowers)} followers)!! So proud of you—brands are definitely about to flood your inbox!"
                    repository.addChatMessage(currentUserId, riya.id, "AI", congrats)
                    repository.upsertChatThread(
                        userId = currentUserId,
                        contactId = riya.id,
                        contactName = riya.name,
                        contactHandle = riya.handle,
                        contactRole = riya.role.name,
                        relationshipLevel = 65L,
                        lastMessage = congrats,
                        unreadCount = 1L
                    )
                }
            }
        }
        return MilestoneOutcome(unlocked.take(50), runningCoins.coerceIn(0L, 2_000_000_000L))
    }
}
