package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.currentDayKey
import com.example.core.formatCompactCount
import com.example.data.AiChatRepository
import com.example.data.AiStreamEvent
import com.example.data.GameRepository
import com.example.engine.CelebrityCatalog
import com.example.engine.FollowerSimulationEngine
import com.example.engine.MilestoneAndTaskCatalog
import com.example.model.AppNotification
import com.example.model.BrandSponsorship
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CoinTransaction
import com.example.model.ContactRole
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.MilestoneDefinition
import com.example.model.PlayerProfile
import com.example.model.SimulatedFollower
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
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

    private val _activeContactId = MutableStateFlow<String?>(null)
    val activeContactId: StateFlow<String?> = _activeContactId.asStateFlow()

    private val _aiChatState = MutableStateFlow(AiChatUiState())
    val aiChatState: StateFlow<AiChatUiState> = _aiChatState.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    // Liked/saved states for simulated celebrity/community feed posts (session interactive state)
    private val _likedDirectoryPosts = MutableStateFlow<Set<String>>(emptySet())
    val likedDirectoryPosts: StateFlow<Set<String>> = _likedDirectoryPosts.asStateFlow()

    private val _savedDirectoryPosts = MutableStateFlow<Set<String>>(emptySet())
    val savedDirectoryPosts: StateFlow<Set<String>> = _savedDirectoryPosts.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    private val initialDisplayName = defaultDisplayName
    private val initialUsername = defaultUsername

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

    init {
        retryProfileInit()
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
        val starterPersonas = listOf("friend_riya", "brand_nova", "fan_rohan")
        starterPersonas.forEach { personaId ->
            val p = CelebrityCatalog.findById(personaId) ?: return@forEach
            repository.upsertChatThread(
                userId = currentUserId,
                contactId = p.id,
                contactName = p.name,
                contactHandle = p.handle,
                contactRole = p.role.name,
                relationshipLevel = if (p.role == ContactRole.FRIEND) 40L else 15L,
                lastMessage = p.openerMessage,
                unreadCount = 1L
            )
            repository.addChatMessage(
                userId = currentUserId,
                contactId = p.id,
                sender = "AI",
                text = p.openerMessage
            )
        }
        // Offer starter sponsorship template (0 minFollowers)
        syncEligibleSponsorships(followerCount = 0L, reputation = 10L)
        repository.addNotification(
            userId = currentUserId,
            type = "BRAND",
            actorHandle = "famegram",
            message = "Welcome to FameGram! Upload your first photo or reel to kickstart your audience."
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

    // --- CONTENT CREATION: PHOTO POSTS & REELS ---

    fun publishPost(
        mediaType: String, // "PHOTO" or "REEL"
        mediaKey: String,
        caption: String,
        hashtagsRaw: String,
        location: String,
        taggedUsers: List<String>,
        audioTrack: String,
        sponsoredDealId: String?
    ) {
        val profile = currentProfile() ?: return
        if (_isPublishing.value) return
        viewModelScope.launch {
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
                    isReel = isReel,
                    knownFollowerHandles = knownHandles
                )

                val activeDeal = sponsorships.value.firstOrNull {
                    it.id == sponsoredDealId && it.status == "ACTIVE"
                }

                val newPost = CreatorPost(
                    userId = currentUserId,
                    mediaType = mediaType,
                    mediaKey = mediaKey.ifBlank { if (isReel) "preset_fashion" else "preset_lifestyle" },
                    caption = caption.trim().ifBlank {
                        if (isReel) "New reel drop! Watch till the end." else "Fresh creator frame."
                    },
                    hashtags = hashtags,
                    location = location.trim(),
                    taggedUsers = taggedUsers.take(10),
                    audioTrack = if (isReel) audioTrack else "",
                    qualityScore = sim.qualityScore,
                    viralBoost = sim.viralBoost,
                    likesCount = sim.likesCount,
                    commentsCount = sim.commentsCount,
                    sharesCount = sim.sharesCount,
                    viewsCount = sim.viewsCount,
                    avgWatchSeconds = sim.avgWatchSeconds,
                    likedByPlayer = false,
                    savedByPlayer = false,
                    sponsoredBrand = activeDeal?.brandName ?: "",
                    sampleComments = sim.sampleComments
                )

                val createRes = repository.createPost(currentUserId, newPost)
                if (createRes.isFailure) {
                    _snackbarEvents.tryEmit("Couldn't publish post. Please try again.")
                    return@launch
                }

                // Generate new individual organic followers to populate the audience
                val rosterAddCount = sim.gainedFollowers.coerceAtMost(12L).toInt()
                if (rosterAddCount > 0) {
                    val generated = FollowerSimulationEngine.generateSimulatedFollowers(
                        ownerUserId = currentUserId,
                        count = rosterAddCount,
                        source = "ORGANIC"
                    )
                    repository.addSimulatedFollowersBatch(currentUserId, generated)
                }

                var updatedFollowers = (profile.followerCount + sim.gainedFollowers - sim.unfollowedCount)
                    .coerceAtLeast(0L)
                var updatedCoins = profile.coins + sim.coinReward
                var updatedReputation = (profile.reputation + if (sim.viralBoost) 8L else 3L)
                    .coerceAtMost(1000L)

                repository.addTransaction(
                    userId = currentUserId,
                    title = if (sim.viralBoost) "Viral ${if (isReel) "Reel" else "Post"} Bonus" else "Published ${if (isReel) "Reel" else "Photo"}",
                    category = "REWARD",
                    amount = sim.coinReward,
                    balanceAfter = updatedCoins
                )

                // Handle Brand Sponsorship Deliverable
                if (activeDeal != null) {
                    val nextDone = (activeDeal.completedPosts + 1L).coerceAtMost(activeDeal.requiredPosts)
                    val completedNow = nextDone >= activeDeal.requiredPosts
                    val nextStatus = if (completedNow) "COMPLETED" else "ACTIVE"
                    repository.updateSponsorshipProgress(currentUserId, activeDeal.id, nextDone, nextStatus)
                    if (completedNow) {
                        updatedCoins += activeDeal.rewardCoins
                        updatedReputation = (updatedReputation + activeDeal.reputationBoost).coerceAtMost(1000L)
                        repository.addTransaction(
                            userId = currentUserId,
                            title = "Sponsorship: ${activeDeal.brandName}",
                            category = "SPONSORSHIP",
                            amount = activeDeal.rewardCoins,
                            balanceAfter = updatedCoins
                        )
                        repository.addNotification(
                            userId = currentUserId,
                            type = "BRAND",
                            actorHandle = activeDeal.brandName.lowercase().replace(" ", "_"),
                            message = "Campaign completed! Earned +${formatCompactCount(activeDeal.rewardCoins)} coins & +${activeDeal.reputationBoost} rep."
                        )
                    }
                }

                val milestoneOutcome = evaluateMilestones(
                    profile = profile,
                    newFollowers = updatedFollowers,
                    currentCoins = updatedCoins
                )
                updatedCoins = milestoneOutcome.newCoins

                val nextHistory = (profile.growthHistory + updatedFollowers).takeLast(30)

                repository.updateGameplayStats(
                    userId = currentUserId,
                    fields = mapOf(
                        "followerCount" to updatedFollowers.coerceIn(0L, 2_000_000_000L),
                        "coins" to updatedCoins.coerceIn(0L, 2_000_000_000L),
                        "reputation" to updatedReputation,
                        "verifiedBadge" to (profile.verifiedBadge || updatedFollowers >= 10_000L),
                        "creatorBadgeTier" to MilestoneAndTaskCatalog.badgeTierFor(updatedFollowers),
                        "totalLikes" to (profile.totalLikes + sim.likesCount),
                        "totalComments" to (profile.totalComments + sim.commentsCount),
                        "totalShares" to (profile.totalShares + sim.sharesCount),
                        "totalReach" to (profile.totalReach + sim.viewsCount),
                        "totalReelViews" to (profile.totalReelViews + if (isReel) sim.viewsCount else 0L),
                        "unlockedMilestoneIds" to milestoneOutcome.unlockedIds,
                        "growthHistory" to nextHistory
                    )
                )

                val topActor = sim.sampleComments.firstOrNull()?.substringBefore("|") ?: "its_riya"
                if (sim.viralBoost) {
                    repository.addNotification(
                        userId = currentUserId,
                        type = "VIRAL",
                        actorHandle = topActor,
                        message = "Your ${if (isReel) "Reel" else "post"} went VIRAL! ${formatCompactCount(sim.viewsCount)} views & +${formatCompactCount(sim.gainedFollowers)} followers."
                    )
                } else {
                    repository.addNotification(
                        userId = currentUserId,
                        type = "LIKE",
                        actorHandle = topActor,
                        message = "and ${formatCompactCount(sim.likesCount - 1)} others liked your post (+${formatCompactCount(sim.gainedFollowers)} new followers)."
                    )
                }

                syncEligibleSponsorships(updatedFollowers, updatedReputation)

                val viralText = if (sim.viralBoost) " VIRAL BOOST!" else ""
                _snackbarEvents.tryEmit(
                    "Published!$viralText +${formatCompactCount(sim.gainedFollowers)} followers • +${sim.coinReward} coins"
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
            val delta = if (nextLiked) 1L else -1L
            val newLikes = (post.likesCount + delta).coerceAtLeast(0L)
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = mapOf(
                    "likedByPlayer" to nextLiked,
                    "likesCount" to newLikes
                )
            )
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf("totalLikes" to (profile.totalLikes + delta).coerceAtLeast(0L))
            )
        }
    }

    fun toggleSaveOwnPost(post: CreatorPost) {
        viewModelScope.launch {
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = mapOf("savedByPlayer" to !post.savedByPlayer)
            )
            _snackbarEvents.tryEmit(if (!post.savedByPlayer) "Saved to collection" else "Removed from saved")
        }
    }

    fun addCommentToOwnPost(post: CreatorPost, commentText: String) {
        val profile = currentProfile() ?: return
        val trimmed = commentText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val entry = "${profile.username}|$trimmed"
            val updatedList = (listOf(entry) + post.sampleComments).take(20)
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = mapOf(
                    "sampleComments" to updatedList,
                    "commentsCount" to (post.commentsCount + 1L)
                )
            )
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf("totalComments" to (profile.totalComments + 1L))
            )
        }
    }

    fun shareOwnPost(post: CreatorPost) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = mapOf(
                    "sharesCount" to (post.sharesCount + 1L),
                    "viewsCount" to (post.viewsCount + 15L)
                )
            )
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "totalShares" to (profile.totalShares + 1L),
                    "totalReach" to (profile.totalReach + 15L)
                )
            )
            _snackbarEvents.tryEmit("Post link shared! +15 reach")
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
        val current = _likedDirectoryPosts.value
        _likedDirectoryPosts.value = if (personaId in current) current - personaId else current + personaId
    }

    fun toggleSaveDirectoryPost(personaId: String) {
        val current = _savedDirectoryPosts.value
        _savedDirectoryPosts.value = if (personaId in current) current - personaId else current + personaId
    }

    // --- STORIES ---

    fun publishStory(
        mediaType: String,
        mediaKey: String,
        overlayText: String,
        sticker: String,
        musicTrack: String
    ) {
        val profile = currentProfile() ?: return
        if (_isPublishing.value) return
        viewModelScope.launch {
            _isPublishing.value = true
            try {
                val sim = FollowerSimulationEngine.simulateStoryEngagement(
                    currentFollowers = profile.followerCount,
                    overlayText = overlayText,
                    sticker = sticker,
                    musicTrack = musicTrack,
                    knownFollowerHandles = followers.value.map { it.username }
                )
                val story = CreatorStory(
                    userId = currentUserId,
                    mediaType = mediaType,
                    mediaKey = mediaKey.ifBlank { "preset_lifestyle" },
                    overlayText = overlayText.trim(),
                    sticker = sticker,
                    musicTrack = musicTrack,
                    viewsCount = sim.viewsCount,
                    reactionsCount = sim.reactionsCount,
                    replies = sim.replies,
                    highlightTitle = "",
                    expiresAtEpochMs = System.currentTimeMillis() + 86_400_000L
                )
                val res = repository.createStory(currentUserId, story)
                if (res.isFailure) {
                    _snackbarEvents.tryEmit("Failed to publish story.")
                    return@launch
                }

                val newFollowers = profile.followerCount + sim.gainedFollowers
                var newCoins = profile.coins + sim.coinReward
                val milestoneOutcome = evaluateMilestones(profile, newFollowers, newCoins)
                newCoins = milestoneOutcome.newCoins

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
                        "followerCount" to newFollowers,
                        "coins" to newCoins,
                        "verifiedBadge" to (profile.verifiedBadge || newFollowers >= 10_000L),
                        "creatorBadgeTier" to MilestoneAndTaskCatalog.badgeTierFor(newFollowers),
                        "totalStoryViews" to (profile.totalStoryViews + sim.viewsCount),
                        "totalReach" to (profile.totalReach + sim.viewsCount),
                        "unlockedMilestoneIds" to milestoneOutcome.unlockedIds,
                        "growthHistory" to (profile.growthHistory + newFollowers).takeLast(30)
                    )
                )
                _snackbarEvents.tryEmit("Story live for 24h! ${formatCompactCount(sim.viewsCount)} views • +${sim.coinReward} coins")
            } finally {
                _isPublishing.value = false
            }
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

    fun sendAiMessage(persona: DirectoryPersona, rawMessage: String, isRetry: Boolean = false) {
        val profile = currentProfile() ?: return
        val trimmed = rawMessage.trim()
        if (trimmed.isEmpty() || _aiChatState.value.isStreaming) return

        viewModelScope.launch {
            val currentThread = chatThreads.value.firstOrNull { it.contactId == persona.id }
            val currentRel = currentThread?.relationshipLevel ?: 15L
            val historySnapshot = activeMessages.value

            if (!isRetry) {
                repository.addChatMessage(currentUserId, persona.id, "PLAYER", trimmed)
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
                userMessage = trimmed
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
                        val nextRel = (currentRel + 4L).coerceAtMost(100L)
                        repository.addChatMessage(currentUserId, persona.id, "AI", event.finalText)
                        repository.upsertChatThread(
                            userId = currentUserId,
                            contactId = persona.id,
                            contactName = persona.name,
                            contactHandle = persona.handle,
                            contactRole = persona.role.name,
                            relationshipLevel = nextRel,
                            lastMessage = event.finalText,
                            unreadCount = 0L
                        )
                        if (persona.role == ContactRole.CELEBRITY) {
                            repository.addNotification(
                                userId = currentUserId,
                                type = "CELEB",
                                actorHandle = persona.handle,
                                message = "Replied to your fictional DM! Relationship Lv $nextRel"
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
        val profile = currentProfile() ?: return
        if (FollowerSimulationEngine.validateSandboxCode(code)) {
            if (profile.sandboxUnlimited) {
                _snackbarEvents.tryEmit("Unlimited Sandbox is already unlocked!")
                return
            }
            viewModelScope.launch {
                val res = repository.unlockUnlimitedSandbox(currentUserId)
                if (res.isSuccess) {
                    _sandboxUnlockedEvent.value = true
                    repository.addNotification(
                        userId = currentUserId,
                        type = "MILESTONE",
                        actorHandle = "famegram_sandbox",
                        message = "Unlimited Sandbox Mode unlocked! Unlimited coins & follower acquisition active."
                    )
                } else {
                    onError("Failed to save unlock state. Please try again.")
                }
            }
        } else {
            onError("Invalid access code. Please check and try again.")
        }
    }

    fun purchaseSandboxFollowers(requestedFollowers: Long) {
        val profile = currentProfile() ?: return
        val quote = FollowerSimulationEngine.calculateFollowerPurchase(
            currentFollowers = profile.followerCount,
            requestedFollowers = requestedFollowers,
            currentCoins = profile.coins,
            unlimitedSandbox = profile.sandboxUnlimited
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
            var nextCoins = if (profile.sandboxUnlimited) profile.coins else (profile.coins - quote.totalCost).coerceAtLeast(0L)

            // Generate realistic simulated follower profiles (capped batch for Firestore + deterministic paging for full list)
            val batchSize = quote.requestedFollowers.coerceAtMost(24L).toInt()
            val generatedUsers = FollowerSimulationEngine.generateSimulatedFollowers(
                ownerUserId = currentUserId,
                count = batchSize,
                source = "SANDBOX"
            )
            repository.addSimulatedFollowersBatch(currentUserId, generatedUsers)

            val txAmount = if (profile.sandboxUnlimited) 0L else -quote.totalCost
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
        verifiedBadge: Boolean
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
            val res = repository.updateProfileCustomization(
                userId = currentUserId,
                fields = mapOf(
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
        if (highestNew != null) {
            _celebrationMilestone.value = highestNew
            // Fan & friend milestone DM reaction at 10K+
            if (highestNew!!.requiredFollowers >= 10_000L) {
                val riya = CelebrityCatalog.findById("friend_riya")
                if (riya != null) {
                    val congrats = "NO WAY!! You just hit ${highestNew!!.title} (${formatCompactCount(newFollowers)} followers)!! So proud of you—brands are definitely about to flood your inbox!"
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
