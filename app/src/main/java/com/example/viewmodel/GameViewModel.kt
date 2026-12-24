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
import com.example.data.AiWorldRepository
import com.example.data.CommunityRepository
import com.example.data.GameRepository
import com.example.engine.AccessCodeGrant
import com.example.engine.AccessCodeValidationResult
import com.example.engine.CelebrityCatalog
import com.example.engine.CelebrityStarModeEngine
import com.example.engine.CollaboratorAccessEngine
import com.example.engine.CommunityDiscoveryEngine
import com.example.engine.CreatorEcosystemEngine
import com.example.engine.DemoCommunityAccounts
import com.example.engine.EntitlementResolver
import com.example.engine.FollowerSimulationEngine
import com.example.engine.LivingCommunityEngine
import com.example.engine.MediaLibraryCatalog
import com.example.engine.MediaValidationEngine
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.ModerationEngine
import com.example.engine.ProfileIsolationEngine
import com.example.engine.PromotionAndWalletEngine
import com.example.engine.QuotaAction
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.QuotaStatus
import com.example.engine.RedeemCodeEngine
import com.example.engine.ReelsCatalog
import com.example.engine.SandboxQuotaEngine
import com.example.engine.SmartAudienceConversionEngine
import com.example.engine.StoryPollEngine
import com.example.engine.StoryViewerEntry
import com.example.engine.SubscriptionTier
import com.example.engine.VerificationEngine
import com.example.engine.WalletSummary
import com.example.engine.WorldClockEngine
import com.example.model.AiCharacter
import com.example.model.AiWorldCatalog
import com.example.model.AppNotification
import com.example.model.BrandSponsorship
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.CoinTransaction
import com.example.model.CollaborationInvite
import com.example.model.Community
import com.example.model.CommunityChatMessage
import com.example.model.CommunityPost
import com.example.model.ContactRole
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.MilestoneDefinition
import com.example.model.ModerationAppeal
import com.example.model.NotificationPreferences
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import com.example.model.PromotionPlan
import com.example.model.PublicProfileRecord
import com.example.model.SimulatedFollower
import com.example.model.UiState
import com.example.model.UserAiCharacterState
import com.example.model.VerificationApplication
import com.example.notifications.DeepLinkPayload
import com.example.notifications.FcmTokenManager
import com.example.notifications.InAppNotificationBus
import com.example.notifications.NotificationChannels
import com.example.ui.frames.ProfileFrameEntitlementManager
import com.example.ui.frames.ProfileFrameRegistry
import com.example.ui.motion.ActivityCapsuleCategory
import com.example.ui.motion.ActivityCapsuleEvent
import com.example.ui.motion.MotionEventDispatcher
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.io.File
import java.util.concurrent.atomic.AtomicLong

private const val TAG = "GameViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

data class AiChatUiState(
    val contactId: String? = null,
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null,
    val lastFailedMessage: String? = null,
    val moderationWarningBanner: String? = null
)

sealed interface PostPublishState {
    data object Idle : PostPublishState
    data class Publishing(val stage: String = "Publishing...") : PostPublishState
    data class Success(val postId: String, val nonce: Long) : PostPublishState
    data class Error(val message: String, val nonce: Long) : PostPublishState
}

@OptIn(ExperimentalCoroutinesApi::class)
class GameViewModel(
    private val repository: GameRepository,
    private val aiChatRepository: AiChatRepository,
    val currentUserId: String,
    defaultDisplayName: String,
    defaultUsername: String,
    private val userEmail: String = "",
    private val communityRepository: CommunityRepository? = null,
    private val aiWorldRepository: AiWorldRepository? = null
) : ViewModel() {

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val motionDispatcher = MotionEventDispatcher()
    val activeActivityCapsule: StateFlow<ActivityCapsuleEvent?> = motionDispatcher.activeCapsule

    fun dismissActivityCapsule() {
        motionDispatcher.dismissCapsule()
    }

    fun emitActivityCapsule(
        title: String,
        subtitle: String = "",
        category: ActivityCapsuleCategory = ActivityCapsuleCategory.FOLLOWERS,
        deltaValue: Long = 0L
    ) {
        val now = System.currentTimeMillis()
        motionDispatcher.emitCapsule(
            ActivityCapsuleEvent(
                id = "${category.name}_$now",
                category = category,
                title = title,
                detail = subtitle,
                deltaValue = deltaValue,
                timestampMs = now
            )
        )
    }

    private val _celebrationMilestone = MutableStateFlow<MilestoneDefinition?>(null)
    val celebrationMilestone: StateFlow<MilestoneDefinition?> = _celebrationMilestone.asStateFlow()

    private val _sandboxUnlockedEvent = MutableStateFlow(false)
    val sandboxUnlockedEvent: StateFlow<Boolean> = _sandboxUnlockedEvent.asStateFlow()

    private val _premiumUnlockedEvent = MutableStateFlow(false)
    val premiumUnlockedEvent: StateFlow<Boolean> = _premiumUnlockedEvent.asStateFlow()

    private val _activeContactId = MutableStateFlow<String?>(null)
    val activeContactId: StateFlow<String?> = _activeContactId.asStateFlow()

    // Per-contact isolated AI chat states so simultaneous conversations never interfere or bleed
    private val _aiChatStatesByContact = MutableStateFlow<Map<String, AiChatUiState>>(emptyMap())
    val aiChatState: StateFlow<AiChatUiState> = combine(
        _activeContactId,
        _aiChatStatesByContact
    ) { activeId, states ->
        if (activeId == null) AiChatUiState() else states[activeId] ?: AiChatUiState(contactId = activeId)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AiChatUiState())

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _postPublishState = MutableStateFlow<PostPublishState>(PostPublishState.Idle)
    val postPublishState: StateFlow<PostPublishState> = _postPublishState.asStateFlow()

    private var lastPublishedPostNonce: Long = 0L

    fun resetPostPublishState() {
        _postPublishState.value = PostPublishState.Idle
    }

    private val _quotaLimitPrompt = MutableStateFlow<QuotaStatus?>(null)
    val quotaLimitPrompt: StateFlow<QuotaStatus?> = _quotaLimitPrompt.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    private val _accountDeletionState = MutableStateFlow(com.example.model.AccountDeletionUiState())
    val accountDeletionState: StateFlow<com.example.model.AccountDeletionUiState> = _accountDeletionState.asStateFlow()

    // Per-contact duplicate guard and active streaming coroutine handles
    private val lastDmSendByContact = mutableMapOf<String, Pair<String, Long>>()
    private val activeAiJobs = mutableMapOf<String, Job>()

    // Liked/saved states for simulated celebrity/community feed posts
    private val _likedDirectoryPosts = MutableStateFlow<Set<String>>(emptySet())
    val likedDirectoryPosts: StateFlow<Set<String>> = _likedDirectoryPosts.asStateFlow()

    private val _savedDirectoryPosts = MutableStateFlow<Set<String>>(emptySet())
    val savedDirectoryPosts: StateFlow<Set<String>> = _savedDirectoryPosts.asStateFlow()

    private data class LocalOnboardingOverride(
        val completed: Boolean = false,
        val step: Long = 0L,
        val displayName: String? = null,
        val username: String? = null,
        val dateOfBirth: String? = null,
        val genderOptional: String? = null,
        val countryRegion: String? = null,
        val bio: String? = null,
        val avatarPreset: String? = null,
        val privateAccount: Boolean? = null,
        val interests: List<String>? = null,
        val contentPreferences: List<String>? = null
    )

    private val _localOnboardingOverride = MutableStateFlow<LocalOnboardingOverride?>(null)
    private val _optimisticActiveProfile = MutableStateFlow<PlayerProfile?>(null)
    private val _pendingLocalProfileSlots = MutableStateFlow<List<CreatorProfileSlot>>(emptyList())
    private val _recentProfileSnapshots = MutableStateFlow<Map<String, CreatorProfileSlot>>(emptyMap())
    private val _optimisticPostCollabStatus = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _optimisticStoryCollabStatus = MutableStateFlow<Map<String, String>>(emptyMap())
    private val _localPromoProExpiry = MutableStateFlow<Long?>(null)
    private val _initError = MutableStateFlow<String?>(null)
    private val initialDisplayName = defaultDisplayName
    private val initialUsername = defaultUsername
    private var initialOfflineSyncDone = false
    private var isWorldSyncInFlight = false
    private var switchProfileJob: Job? = null
    private val switchGeneration = AtomicLong(0L)

    val profileState: StateFlow<UiState<PlayerProfile>> = combine(
        repository.observeProfile(currentUserId),
        _initError,
        _localOnboardingOverride,
        _optimisticActiveProfile,
        _localPromoProExpiry
    ) { profile, initErr, onboardingOverride, optimisticProfile, localPromoExpiry ->
        val resolvedBase = when {
            optimisticProfile != null && profile != null &&
                ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId) !=
                ProfileIsolationEngine.normalizeProfileId(optimisticProfile.activeProfileId) -> optimisticProfile
            optimisticProfile != null && profile == null -> optimisticProfile
            else -> profile
        }
        when {
            resolvedBase != null -> {
                val withPromo = if (localPromoExpiry != null) {
                    resolvedBase.copy(
                        isPremium = true,
                        subscriptionTier = "PRO",
                        premiumSubscriptionStatus = "ACTIVE",
                        premiumSource = "REDEEM_CODE",
                        premiumExpiresAtEpochMs = localPromoExpiry
                    )
                } else {
                    resolvedBase
                }
                val merged = if (onboardingOverride != null && (onboardingOverride.completed || !withPromo.onboardingCompleted)) {
                    withPromo.copy(
                        onboardingCompleted = resolvedBase.onboardingCompleted || onboardingOverride.completed,
                        onboardingStep = maxOf(resolvedBase.onboardingStep, onboardingOverride.step),
                        displayName = onboardingOverride.displayName ?: resolvedBase.displayName,
                        username = onboardingOverride.username ?: resolvedBase.username,
                        dateOfBirth = onboardingOverride.dateOfBirth ?: resolvedBase.dateOfBirth,
                        genderOptional = onboardingOverride.genderOptional ?: resolvedBase.genderOptional,
                        countryRegion = onboardingOverride.countryRegion ?: resolvedBase.countryRegion,
                        bio = onboardingOverride.bio ?: resolvedBase.bio,
                        avatarPreset = onboardingOverride.avatarPreset ?: resolvedBase.avatarPreset,
                        privateAccount = onboardingOverride.privateAccount ?: resolvedBase.privateAccount,
                        interests = onboardingOverride.interests ?: resolvedBase.interests,
                        contentPreferences = onboardingOverride.contentPreferences ?: resolvedBase.contentPreferences
                    )
                } else {
                    withPromo
                }
                UiState.Success(merged)
            }
            initErr != null -> UiState.Error(initErr)
            else -> UiState.Loading
        }
    }
        .catch { error -> handleStreamError("profile", error) { emit(UiState.Error(it)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val activeProfileIdFlow: StateFlow<String> = profileState
        .map { state ->
            val resolved = ProfileIsolationEngine.normalizeProfileId((state as? UiState.Success)?.data?.activeProfileId)
            repository.activeProfileIdHint = resolved
            resolved
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.Eagerly, ProfileIsolationEngine.PRIMARY_PROFILE_ID)

    private var lastObservedPaidTier: SubscriptionTier? = null
    private var lastObservedSandboxActive: Boolean? = null

    init {
        viewModelScope.launch {
            profileState.collect { state ->
                val profile = (state as? UiState.Success)?.data ?: return@collect
                val activeTier = QuotaAndLoyaltyEngine.resolveActiveTier(profile)
                val sandboxActive = QuotaAndLoyaltyEngine.hasActiveSandboxEntitlement(profile)
                val prevTier = lastObservedPaidTier
                val prevSandbox = lastObservedSandboxActive
                if (prevTier != null && activeTier != SubscriptionTier.FREE && activeTier.ordinal > prevTier.ordinal) {
                    _premiumUnlockedEvent.value = true
                    _snackbarEvents.tryEmit("FameGram ${activeTier.displayName} is now active on your account!")
                }
                if (prevSandbox == false && sandboxActive) {
                    _sandboxUnlockedEvent.value = true
                    _snackbarEvents.tryEmit("FameGram Sandbox Monthly is now active!")
                }
                lastObservedPaidTier = activeTier
                lastObservedSandboxActive = sandboxActive
            }
        }
    }

    private val rawAllPosts: StateFlow<List<CreatorPost>> = repository.observePosts(currentUserId)
        .catch { error -> handleStreamError("posts", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val posts: StateFlow<List<CreatorPost>> = combine(
        rawAllPosts,
        activeProfileIdFlow,
        profileState,
        _optimisticPostCollabStatus
    ) { list, activePid, pState, collabOverrides ->
        val activeUsername = (pState as? UiState.Success)?.data?.username.orEmpty().trim().removePrefix("@")
        list.map { post ->
            val overrideStatus = collabOverrides[post.id]
            if (overrideStatus != null) post.copy(collaboratorStatus = overrideStatus) else post
        }.filter { post ->
            ProfileIsolationEngine.belongsToActiveProfile(post.profileId, activePid) ||
                (post.collaboratorStatus.equals("ACCEPTED", ignoreCase = true) && (
                    (post.collaboratorProfileId.isNotBlank() &&
                        ProfileIsolationEngine.normalizeProfileId(post.collaboratorProfileId) == activePid) ||
                        (activeUsername.isNotBlank() &&
                            post.collaboratorHandle.equals(activeUsername, ignoreCase = true))
                    ))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val pendingIncomingCollabs: StateFlow<List<CreatorPost>> = combine(
        rawAllPosts,
        activeProfileIdFlow,
        profileState,
        _optimisticPostCollabStatus
    ) { list, activePid, pState, collabOverrides ->
        val activeUsername = (pState as? UiState.Success)?.data?.username.orEmpty().trim().removePrefix("@")
        list.map { post ->
            val overrideStatus = collabOverrides[post.id]
            if (overrideStatus != null) post.copy(collaboratorStatus = overrideStatus) else post
        }.filter { post ->
            post.collaboratorStatus.equals("PENDING", ignoreCase = true) &&
                !ProfileIsolationEngine.belongsToActiveProfile(post.profileId, activePid) && (
                (post.collaboratorProfileId.isNotBlank() &&
                    ProfileIsolationEngine.normalizeProfileId(post.collaboratorProfileId) == activePid) ||
                    (activeUsername.isNotBlank() &&
                        post.collaboratorHandle.equals(activeUsername, ignoreCase = true))
                )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val rawAllStories: StateFlow<List<CreatorStory>> = repository.observeStories(currentUserId)
        .catch { error -> handleStreamError("stories", error) { emit(emptyList()) } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val stories: StateFlow<List<CreatorStory>> = combine(
        rawAllStories,
        activeProfileIdFlow,
        profileState,
        _optimisticStoryCollabStatus
    ) { list, activePid, pState, collabOverrides ->
        val activeUsername = (pState as? UiState.Success)?.data?.username.orEmpty().trim().removePrefix("@")
        list.map { story ->
            val overrideStatus = collabOverrides[story.id]
            if (overrideStatus != null) story.copy(collaboratorStatus = overrideStatus) else story
        }.filter { story ->
            ProfileIsolationEngine.belongsToActiveProfile(story.profileId, activePid) ||
                (story.collaboratorStatus.equals("ACCEPTED", ignoreCase = true) && (
                    (story.collaboratorProfileId.isNotBlank() &&
                        ProfileIsolationEngine.normalizeProfileId(story.collaboratorProfileId) == activePid) ||
                        (activeUsername.isNotBlank() &&
                            story.collaboratorHandle.equals(activeUsername, ignoreCase = true))
                    ))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val pendingIncomingStoryCollabs: StateFlow<List<CreatorStory>> = combine(
        rawAllStories,
        activeProfileIdFlow,
        profileState,
        _optimisticStoryCollabStatus
    ) { list, activePid, pState, collabOverrides ->
        val activeUsername = (pState as? UiState.Success)?.data?.username.orEmpty().trim().removePrefix("@")
        list.map { story ->
            val overrideStatus = collabOverrides[story.id]
            if (overrideStatus != null) story.copy(collaboratorStatus = overrideStatus) else story
        }.filter { story ->
            story.collaboratorStatus.equals("PENDING", ignoreCase = true) &&
                !ProfileIsolationEngine.belongsToActiveProfile(story.profileId, activePid) && (
                (story.collaboratorProfileId.isNotBlank() &&
                    ProfileIsolationEngine.normalizeProfileId(story.collaboratorProfileId) == activePid) ||
                    (activeUsername.isNotBlank() &&
                        story.collaboratorHandle.equals(activeUsername, ignoreCase = true))
                )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val followers: StateFlow<List<SimulatedFollower>> = combine(
        repository.observeFollowers(currentUserId)
            .catch { error -> handleStreamError("followers", error) { emit(emptyList()) } },
        activeProfileIdFlow
    ) { list, activePid ->
        list.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, activePid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val aiCharacters: StateFlow<List<AiCharacter>> =
        (aiWorldRepository?.observeAiCharacters() ?: kotlinx.coroutines.flow.flowOf(AiWorldCatalog.SEEDED_CHARACTERS))
            .catch { emit(AiWorldCatalog.SEEDED_CHARACTERS) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AiWorldCatalog.SEEDED_CHARACTERS)

    val userAiCharacterStates: StateFlow<Map<String, UserAiCharacterState>> = activeProfileIdFlow
        .flatMapLatest { activePid ->
            (aiWorldRepository?.observeUserAiStates(currentUserId, activePid)
                ?: kotlinx.coroutines.flow.flowOf(emptyMap()))
                .catch { emit(emptyMap()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    val chatThreads: StateFlow<List<ChatThread>> = combine(
        repository.observeChats(currentUserId)
            .catch { error -> handleStreamError("chats", error) { emit(emptyList()) } },
        activeProfileIdFlow
    ) { list, activePid ->
        list.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, activePid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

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

    val sponsorships: StateFlow<List<BrandSponsorship>> = combine(
        repository.observeSponsorships(currentUserId)
            .catch { error -> handleStreamError("sponsorships", error) { emit(emptyList()) } },
        activeProfileIdFlow
    ) { list, activePid ->
        list.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, activePid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val transactions: StateFlow<List<CoinTransaction>> = combine(
        repository.observeTransactions(currentUserId)
            .catch { error -> handleStreamError("transactions", error) { emit(emptyList()) } },
        activeProfileIdFlow
    ) { list, activePid ->
        list.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, activePid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notifications: StateFlow<List<AppNotification>> = combine(
        repository.observeNotifications(currentUserId)
            .catch { error -> handleStreamError("notifications", error) { emit(emptyList()) } },
        activeProfileIdFlow
    ) { list, activePid ->
        list.filter { ProfileIsolationEngine.belongsToActiveProfile(it.relatedProfileId, activePid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val collaborations: StateFlow<List<CollaborationInvite>> = combine(
        repository.observeCollaborations(currentUserId)
            .catch { error -> handleStreamError("collaborations", error) { emit(emptyList()) } },
        activeProfileIdFlow
    ) { list, activePid ->
        list.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, activePid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val notificationPreferences: StateFlow<NotificationPreferences> = repository.observeNotificationPreferences(currentUserId)
        .catch { error -> handleStreamError("notification_preferences", error) { emit(NotificationPreferences(userId = currentUserId)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), NotificationPreferences(userId = currentUserId))

    val moderationAppeals: StateFlow<List<ModerationAppeal>> = combine(
        repository.observeModerationAppeals(currentUserId)
            .catch { error -> handleStreamError("moderation_appeals", error) { emit(emptyList()) } },
        activeProfileIdFlow
    ) { list, activePid ->
        list.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, activePid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val creatorProfiles: StateFlow<List<CreatorProfileSlot>> = combine(
        repository.observeCreatorProfiles(currentUserId).catch { emit(emptyList()) },
        _pendingLocalProfileSlots
    ) { remoteSlots, pendingSlots ->
        val byId = LinkedHashMap<String, CreatorProfileSlot>()
        remoteSlots.forEach { byId[it.id] = it }
        pendingSlots.forEach { pending ->
            if (!byId.containsKey(pending.id)) {
                byId[pending.id] = pending
            }
        }
        byId.values.sortedWith(
            compareBy<CreatorProfileSlot> { !it.isPrimary }
                .thenBy { it.createdAtEpochMs }
                .thenBy { it.id }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val publicProfiles: StateFlow<List<PublicProfileRecord>> = repository.observePublicProfiles(limit = 50L)
        .catch { emit(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _searchProfileResults = MutableStateFlow<List<PublicProfileRecord>>(emptyList())
    val searchProfileResults: StateFlow<List<PublicProfileRecord>> = _searchProfileResults.asStateFlow()

    private val _isSearchingProfiles = MutableStateFlow(false)
    val isSearchingProfiles: StateFlow<Boolean> = _isSearchingProfiles.asStateFlow()

    private val _searchError = MutableStateFlow<String?>(null)
    val searchError: StateFlow<String?> = _searchError.asStateFlow()

    private var lastPublicSearchQuery: String = ""

    private val _locallyHiddenProfileIds = MutableStateFlow<Set<String>>(emptySet())
    val locallyHiddenProfileIds: StateFlow<Set<String>> = _locallyHiddenProfileIds.asStateFlow()

    private val _identityDeletionState = MutableStateFlow(
        com.example.engine.IdentityDeletionCoordinator.IdentityDeletionUiState()
    )
    val identityDeletionState: StateFlow<com.example.engine.IdentityDeletionCoordinator.IdentityDeletionUiState> =
        _identityDeletionState.asStateFlow()

    fun hideIdentityLocally(profileId: String) {
        val activeId = currentProfile()?.activeProfileId?.ifBlank { "primary" } ?: "primary"
        if (profileId == activeId) return
        _locallyHiddenProfileIds.value = _locallyHiddenProfileIds.value + profileId
    }

    fun restoreHiddenIdentity(profileId: String) {
        _locallyHiddenProfileIds.value = _locallyHiddenProfileIds.value - profileId
    }

    fun clearIdentityDeletionError() {
        _identityDeletionState.value = com.example.engine.IdentityDeletionCoordinator.IdentityDeletionUiState()
    }

    fun retryPublicProfileSearch() {
        searchPublicProfiles(lastPublicSearchQuery)
    }

    fun searchPublicProfiles(query: String) {
        lastPublicSearchQuery = query
        viewModelScope.launch {
            _isSearchingProfiles.value = true
            _searchError.value = null
            try {
                val results = repository.searchPublicProfiles(queryText = query, limit = 30L)
                val blocked = currentProfile()?.blockedAccountIds.orEmpty().toSet()
                _searchProfileResults.value = results.filterNot { rec ->
                    val compositeId = "${rec.ownerUserId}_${rec.profileId}"
                    rec.profileId in blocked || compositeId in blocked || rec.ownerUserId in blocked
                }
            } catch (e: Exception) {
                _searchError.value = e.localizedMessage?.take(140) ?: "Search temporarily unavailable. Tap Retry."
            } finally {
                _isSearchingProfiles.value = false
            }
        }
    }

    val promotions: StateFlow<List<PromotionCampaign>> = combine(
        repository.observePromotions(currentUserId)
            .catch { emit(emptyList()) },
        activeProfileIdFlow
    ) { list, activePid ->
        list.filter { ProfileIsolationEngine.belongsToActiveProfile(it.profileId, activePid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val walletSummary: StateFlow<WalletSummary> = combine(profileState, transactions) { state, txList ->
        val p = (state as? UiState.Success)?.data
        if (p != null) PromotionAndWalletEngine.computeWalletSummary(p, txList) else WalletSummary()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), WalletSummary())

    private val _activeCommunityId = MutableStateFlow<String?>(null)
    val activeCommunityId: StateFlow<String?> = _activeCommunityId.asStateFlow()

    private val _fetchedActiveCommunity = MutableStateFlow<Community?>(null)

    val communities: StateFlow<List<Community>> = (communityRepository?.observeCommunities()
        ?: flowOf(CommunityRepository.STARTER_COMMUNITIES))
        .catch { emit(CommunityRepository.STARTER_COMMUNITIES) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), CommunityRepository.STARTER_COMMUNITIES)

    /**
     * Authoritative resolved active community — finds from live communities list OR falls back to direct doc fetch
     * so deep-linked, bio-linked, or promoted communities outside the top-80 query always open cleanly.
     */
    val activeCommunity: StateFlow<Community?> = combine(
        communities,
        _activeCommunityId,
        _fetchedActiveCommunity
    ) { list, activeId, fetched ->
        if (activeId.isNullOrBlank()) null
        else list.firstOrNull { it.id == activeId } ?: fetched?.takeIf { it.id == activeId }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val activeCommunityPosts: StateFlow<List<CommunityPost>> = _activeCommunityId
        .flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else (communityRepository?.observeCommunityPosts(cid)
                ?: flowOf(CommunityRepository.starterPostsFor(cid)))
                .catch { emit(CommunityRepository.starterPostsFor(cid)) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _selectedCommunityChannel = MutableStateFlow("General")
    val selectedCommunityChannel: StateFlow<String> = _selectedCommunityChannel.asStateFlow()

    private val _localFallbackCommunityChatByCommId = MutableStateFlow<Map<String, List<CommunityChatMessage>>>(emptyMap())

    val activeCommunityChat: StateFlow<List<CommunityChatMessage>> = combine(
        _activeCommunityId.flatMapLatest { cid ->
            if (cid.isNullOrBlank()) flowOf(emptyList())
            else (communityRepository?.observeCommunityChat(cid, limitCount = 80L)
                ?: flowOf(emptyList()))
                .catch { emit(emptyList()) }
        },
        _activeCommunityId,
        _localFallbackCommunityChatByCommId
    ) { remoteMsgs, cid, localMap ->
        if (cid.isNullOrBlank()) emptyList()
        else {
            val fallback = localMap[cid].orEmpty()
            if (remoteMsgs.isEmpty()) fallback
            else if (fallback.isEmpty()) remoteMsgs
            else {
                val merged = LinkedHashMap<String, CommunityChatMessage>()
                remoteMsgs.forEach { merged[it.id] = it }
                fallback.forEach { if (!merged.containsKey(it.id)) merged[it.id] = it }
                merged.values.sortedBy { it.createdAtEpochMs }.takeLast(80)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _isEquippingFrame = MutableStateFlow(false)
    val isEquippingFrame: StateFlow<Boolean> = _isEquippingFrame.asStateFlow()

    private val _frameEquipError = MutableStateFlow<String?>(null)
    val frameEquipError: StateFlow<String?> = _frameEquipError.asStateFlow()

    fun clearFrameEquipError() {
        _frameEquipError.value = null
    }

    private val lastSimChatTickByCommunity = mutableMapOf<String, Long>()
    private val lastSimMemberPostByCommunity = mutableMapOf<String, Long>()
    private val settledLiveSessionIds = mutableSetOf<String>()
    private val _claimedEcosystemMissionIds = MutableStateFlow<Set<String>>(emptySet())
    val claimedEcosystemMissionIds: StateFlow<Set<String>> = _claimedEcosystemMissionIds.asStateFlow()

    private val _isLaunchingPromotion = MutableStateFlow(false)
    val isLaunchingPromotion: StateFlow<Boolean> = _isLaunchingPromotion.asStateFlow()

    val verificationApplications: StateFlow<List<VerificationApplication>> = activeProfileIdFlow
        .flatMapLatest { activePid ->
            repository.observeVerificationApplications(currentUserId, activePid)
                .catch { emit(emptyList()) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _isSubmittingVerification = MutableStateFlow(false)
    val isSubmittingVerification: StateFlow<Boolean> = _isSubmittingVerification.asStateFlow()

    private val _detectedPhoneBackup = MutableStateFlow<com.example.data.PersistentBackupManager.PhoneBackupSummary?>(null)
    val detectedPhoneBackup: StateFlow<com.example.data.PersistentBackupManager.PhoneBackupSummary?> = _detectedPhoneBackup.asStateFlow()

    private val _lastBackupEpochMs = MutableStateFlow(0L)
    val lastBackupEpochMs: StateFlow<Long> = _lastBackupEpochMs.asStateFlow()

    private var backupDebounceJob: Job? = null
    private var startupGuardStarted = false
    private var onThemeRestoredCallback: ((String) -> Unit)? = null

    /**
     * Fresh-Install Overwrite Guard:
     * Checks existing cloud profile first -> if missing, checks local phone .fgbackup files
     * and Gmail cloud archive BEFORE ever creating a blank default profile.
     */
    fun initializeWithBackupGuard(
        context: android.content.Context,
        onThemeRestored: (String) -> Unit = {}
    ) {
        onThemeRestoredCallback = onThemeRestored
        _lastBackupEpochMs.value = com.example.data.PersistentBackupManager.getLastBackupTimestamp(context)
        if (startupGuardStarted) return
        startupGuardStarted = true
        viewModelScope.launch {
            // Uninstalling wipes career data cleanly: always initialize/load the signed-in profile
            // without auto-restoring old phone/cloud career saves on fresh installs.
            // Manual .fgbackup import remains available inside Settings.
            retryProfileInit()
        }
    }

    fun checkPhoneBackupsOnStartup(context: android.content.Context) {
        initializeWithBackupGuard(context)
    }

    fun backupNow(
        context: android.content.Context,
        silent: Boolean = false,
        themeModeId: String = "EDITORIAL_WHITE"
    ) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val email = userEmail.ifBlank { profile.username }
            val snapshot = com.example.data.PersistentBackupManager.FameGramBackupSnapshot(
                savedAtEpochMs = nowMs,
                emailHash = com.example.data.PersistentBackupManager.hashEmail(email),
                linkedEmail = userEmail,
                firebaseUid = currentUserId,
                activeProfileId = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId),
                themeMode = themeModeId.ifBlank { "EDITORIAL_WHITE" },
                primaryProfile = profile,
                creatorProfiles = creatorProfiles.value,
                posts = posts.value,
                stories = stories.value,
                communities = communities.value.filter { it.ownerUserId == currentUserId },
                promotions = promotions.value
            )
            val serialized = com.example.data.PersistentBackupManager.serializeSnapshot(snapshot)
            val localRes = com.example.data.PersistentBackupManager.writeBackupToPhoneStorage(context, snapshot)
            repository.saveCloudArchive(currentUserId, userEmail, serialized, nowMs)
            _lastBackupEpochMs.value = nowMs
            if (!silent) {
                if (localRes.isSuccess) {
                    _snackbarEvents.tryEmit("Backup saved to Documents/FameGram & Gmail Archive!")
                } else {
                    _snackbarEvents.tryEmit("Cloud archive saved. Grant folder access in Settings for local phone backup.")
                }
            }
        }
    }

    fun scheduleDebouncedBackup(
        context: android.content.Context,
        themeModeId: String = "EDITORIAL_WHITE"
    ) {
        backupDebounceJob?.cancel()
        backupDebounceJob = viewModelScope.launch {
            delay(4_000L)
            backupNow(context, silent = true, themeModeId = themeModeId)
        }
    }

    fun restoreFromBackup(
        context: android.content.Context,
        summary: com.example.data.PersistentBackupManager.PhoneBackupSummary,
        onThemeRestored: ((String) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val snapshot = com.example.data.PersistentBackupManager.decodeSnapshot(summary.rawJson)
            val guard = com.example.engine.AccountLifecycleCoordinator.canRestoreBackup(
                signedInEmail = userEmail,
                backupEmailHash = summary.emailHash,
                snapshot = snapshot,
                isAccountSuspended = currentProfile()?.accountSuspended == true
            )
            if (guard is com.example.engine.AccountLifecycleCoordinator.GuardResult.Blocked) {
                _snackbarEvents.tryEmit(guard.message)
                return@launch
            }
            val verifiedSnapshot = snapshot ?: return@launch
            val res = repository.restoreBackupSnapshotToCloud(currentUserId, verifiedSnapshot)
            if (res.isSuccess) {
                _detectedPhoneBackup.value = null
                val themeCb = onThemeRestored ?: onThemeRestoredCallback
                if (verifiedSnapshot.themeMode.isNotBlank()) {
                    themeCb?.invoke(verifiedSnapshot.themeMode)
                }
                retryProfileInit()
                _snackbarEvents.tryEmit("Restored ${verifiedSnapshot.creatorProfiles.size.coerceAtLeast(1)} creator profile(s) from backup!")
            } else {
                _snackbarEvents.tryEmit("Could not restore backup: ${res.exceptionOrNull()?.localizedMessage ?: "error"}")
            }
        }
    }

    fun formatAndStartFresh(
        context: android.content.Context,
        summary: com.example.data.PersistentBackupManager.PhoneBackupSummary
    ) {
        com.example.data.PersistentBackupManager.markRestoreDismissedForHash(context, summary.emailHash)
        com.example.data.PersistentBackupManager.deletePhoneBackup(context, summary)
        _detectedPhoneBackup.value = null
        retryProfileInit()
        _snackbarEvents.tryEmit("Formatted previous phone backup. Starting fresh.")
    }

    fun importBackupFromUri(context: android.content.Context, uri: android.net.Uri) {
        val summary = com.example.data.PersistentBackupManager.readBackupFromUri(context, uri)
        if (summary == null) {
            _snackbarEvents.tryEmit("Selected file is not a valid FameGram .fgbackup save.")
        } else {
            _detectedPhoneBackup.value = summary
        }
    }

    fun submitVerificationApplication(knownAsNote: String, proofLink: String) {
        val current = currentProfile() ?: return
        val existingApps = verificationApplications.value
        val report = VerificationEngine.evaluateEligibility(
            followerCount = current.followerCount,
            verifiedBadge = current.verifiedBadge,
            displayName = current.displayName,
            bio = current.bio,
            publishedPostCount = posts.value.size,
            applications = existingApps
        )
        if (current.verifiedBadge) {
            _snackbarEvents.tryEmit("@${current.username} is already verified.")
            return
        }
        if (report.hasPendingApplication) {
            _snackbarEvents.tryEmit("You already have a verification application pending review.")
            return
        }
        if (!report.canSubmitApplication) {
            _snackbarEvents.tryEmit("Complete all Verification Center requirements (1,000+ followers, profile bio, and 1+ post) before applying.")
            return
        }
        val policy = VerificationEngine.resolveTierPolicy(current.followerCount)
        if (_isSubmittingVerification.value) return
        viewModelScope.launch {
            _isSubmittingVerification.value = true
            try {
                val activePid = ProfileIsolationEngine.normalizeProfileId(current.activeProfileId)
                val app = VerificationApplication(
                    userId = currentUserId,
                    profileId = activePid,
                    username = current.username,
                    displayName = current.displayName,
                    category = current.category,
                    followerCountAtApply = current.followerCount,
                    tierLabel = policy.label,
                    approvalChancePercent = policy.approvalChancePercent,
                    knownAsNote = knownAsNote.trim(),
                    proofLink = proofLink.trim()
                )
                repository.submitVerificationApplication(currentUserId, app).onSuccess {
                    _snackbarEvents.tryEmit("Verification application submitted for @${current.username} (${policy.label}).")
                }.onFailure {
                    _snackbarEvents.tryEmit("Could not submit verification application right now.")
                }
            } finally {
                _isSubmittingVerification.value = false
            }
        }
    }

    init {
        // Profile initialization is safely gated by initializeWithBackupGuard(context)
        // so fresh installs NEVER overwrite local/cloud backups with a blank default profile.
        startRealWorldTimelineTicker()
    }

    fun retryProfileInit() {
        _initError.value = null
        viewModelScope.launch {
            val initResult = repository.ensureProfileInitialized(
                userId = currentUserId,
                defaultDisplayName = initialDisplayName,
                defaultUsername = initialUsername,
                userEmail = userEmail
            )
            initResult.onSuccess { outcome ->
                _initError.value = null
                // Sync active monthly/redeemed Gmail-linked subscriptions even after reinstall or account recreation
                val syncSubRes = repository.syncRedeemedEntitlementsViaBackend()
                val syncMsg = syncSubRes.getOrNull().orEmpty()
                if (syncMsg.contains("restored", ignoreCase = true) && outcome.wasCreated) {
                    _snackbarEvents.tryEmit("Welcome! Your active Gmail monthly subscription was restored.")
                }
                val loadedProfile = repository.observeProfile(currentUserId).filterNotNull().firstOrNull()
                if (loadedProfile != null) {
                    repository.recoverLegacyPrimaryProfileIfMissing(currentUserId, loadedProfile)
                    viewModelScope.launch {
                        val activeId = ProfileIsolationEngine.normalizeProfileId(loadedProfile.activeProfileId)
                        repository.syncPublicProfileIndex(
                            currentUserId,
                            loadedProfile.toProfileSlot(activeId, isPrimary = activeId == ProfileIsolationEngine.PRIMARY_PROFILE_ID)
                        )
                    }
                }
                if (outcome.wasCreated) {
                    seedStarterWorld()
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Failed to initialize your cloud creator profile."
                _initError.value = msg
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    private fun shouldRouteToMessageRequests(
        profile: PlayerProfile?,
        personaId: String,
        role: ContactRole
    ): Boolean {
        if (role in setOf(ContactRole.ADMIN, ContactRole.BEST_FRIEND, ContactRole.FRIEND)) return false
        val followed = profile?.followingIds.orEmpty()
        return personaId !in followed
    }

    private suspend fun seedStarterWorld() {
        val starterPersonas = listOf("bestfriend_maya", "friend_riya", "rival_dev", "brand_nova", "fan_rohan")
        val current = currentProfile()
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
                memorySummary = "Connected with @${p.handle} at the start of your creator career.",
                isRequest = shouldRouteToMessageRequests(current, p.id, p.role)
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

    // --- ROLLING 24-HOUR TIER QUOTA ENFORCEMENT (STRICTLY SEPARATE FROM SANDBOX) ---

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

    fun getQuotaStatus(profile: PlayerProfile, action: QuotaAction): QuotaStatus {
        return QuotaAndLoyaltyEngine.evaluateForProfile(
            action = action,
            recordedTimestamps = timestampsForAction(profile, action),
            profile = profile
        )
    }

    private suspend fun checkAndConsumeQuota(profile: PlayerProfile, action: QuotaAction): Boolean {
        val status = getQuotaStatus(profile, action)
        if (!status.allowed) {
            _quotaLimitPrompt.value = status
            return false
        }
        val updated = QuotaAndLoyaltyEngine.recordUsage(timestampsForAction(profile, action))
            .takeLast((status.limit + 5).coerceAtMost(600))
        repository.updateQuotaTimestamps(currentUserId, quotaFieldKey(action), updated)
        return true
    }

    // --- CONTENT CREATION: PHOTO POSTS & REELS ---

    fun publishPost(
        mediaType: String, // "PHOTO", "VIDEO", or "REEL" (normalizes legacy "IMAGE" -> "PHOTO")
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
        scheduledForEpochMs: Long = 0L,
        collaboratorHandle: String = "",
        collaboratorDisplayName: String = "",
        collaboratorAvatarHex: String = "#DF2C83",
        keepOriginalAudio: Boolean = true,
        promotedProfileId: String = "",
        promotedProfileHandle: String = "",
        promotedProfileDisplayName: String = "",
        submissionNonce: Long = 0L
    ) {
        val profile = currentProfile() ?: run {
            _postPublishState.value = PostPublishState.Error("Your creator profile is still loading. Please try again.", submissionNonce)
            return
        }
        if (_isPublishing.value) return
        if (submissionNonce != 0L && submissionNonce == lastPublishedPostNonce) {
            return
        }
        val cleanAudience = audience.ifBlank { "PUBLIC" }
        if (cleanAudience == "CLOSE_FRIENDS" && profile.closeFriendsIds.isEmpty()) {
            val msg = "Add at least one account to your Close Friends list before sharing to Close Friends."
            _postPublishState.value = PostPublishState.Error(msg, submissionNonce)
            _snackbarEvents.tryEmit(msg)
            return
        }

        val normalizedType = MediaValidationEngine.normalizeMediaType(mediaType)
        val resolvedMediaKey = mediaKey.ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY }
        val resolvedMediaKeys = if (mediaKeys.isNotEmpty()) mediaKeys.take(10) else listOf(resolvedMediaKey)
        val isReel = normalizedType == "REEL"
        val isVideo = normalizedType == "VIDEO" || isReel
        val resolvedVideoUrl = if (isVideo) {
            videoUrl.ifBlank { ReelsCatalog.defaultVideoForPreset(resolvedMediaKey) }
        } else {
            ""
        }

        val validation = MediaValidationEngine.validatePostPublish(
            rawMediaType = normalizedType,
            mediaKey = resolvedMediaKey,
            mediaKeys = resolvedMediaKeys,
            videoUrl = resolvedVideoUrl
        )
        val validMedia = when (validation) {
            is MediaValidationEngine.ValidationResult.Valid -> validation
            is MediaValidationEngine.ValidationResult.Invalid -> {
                _postPublishState.value = PostPublishState.Error(validation.reason, submissionNonce)
                _snackbarEvents.tryEmit(validation.reason)
                return
            }
        }

        viewModelScope.launch {
            if (!checkAndConsumeQuota(profile, QuotaAction.POST)) {
                _postPublishState.value = PostPublishState.Error("Daily post limit reached on your current plan.", submissionNonce)
                return@launch
            }
            _isPublishing.value = true
            _postPublishState.value = PostPublishState.Publishing("Preparing media & metadata...")
            try {
                val hashtags = hashtagsRaw
                    .split(" ", ",", "\n")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .map { if (it.startsWith("#")) it else "#$it" }
                    .distinct()
                    .take(15)

                val knownHandles = followers.value.map { it.username }
                val nowForChurn = System.currentTimeMillis()
                val recentCreatedProfiles = creatorProfiles.value.count { slot ->
                    slot.createdAtEpochMs > 0L &&
                        (nowForChurn - slot.createdAtEpochMs) <= com.example.engine.NewCreatorDiscoveryEngine.ANTI_EXPLOIT_ACCOUNT_CHURN_COOLDOWN_MS
                }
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
                    knownFollowerHandles = knownHandles,
                    nicheCategory = profile.category,
                    isOriginalContent = true,
                    recentAccountCreationsInWindow = recentCreatedProfiles
                )

                val activeDeal = sponsorships.value.firstOrNull {
                    it.id == sponsoredDealId && it.status == "ACTIVE"
                }

                val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
                // Resolve Collaborator via Sibling Profile / Collab ID (FG-XXXXXX) / non-celebrity @handle
                val cleanCollabQuery = collaboratorHandle.trim().removePrefix("@").take(40)
                val cleanCollabName = collaboratorDisplayName.trim().take(60)
                val matchedSibling = CollaboratorAccessEngine.resolveSiblingTarget(
                    queryOrCollabId = cleanCollabQuery,
                    activeProfileId = activePid,
                    ownedSlots = creatorProfiles.value
                )
                val matchedPublicCollab = if (matchedSibling == null && cleanCollabQuery.isNotBlank()) {
                    publicProfiles.value.firstOrNull { rec ->
                        rec.username.equals(cleanCollabQuery, ignoreCase = true) ||
                            CollaboratorAccessEngine.collabIdFor(rec.profileId).equals(cleanCollabQuery, ignoreCase = true)
                    }
                } else {
                    null
                }
                val resolvedCollabProfileId = matchedSibling?.id
                    ?: matchedPublicCollab?.takeIf { it.ownerUserId == currentUserId }?.profileId.orEmpty()
                val resolvedCollabHandle = matchedSibling?.username
                    ?: matchedPublicCollab?.username
                    ?: cleanCollabQuery
                val resolvedCollabName = matchedSibling?.displayName
                    ?: matchedPublicCollab?.displayName
                    ?: cleanCollabName.ifBlank { resolvedCollabHandle }
                val collabAllowed = cleanCollabQuery.isNotBlank() &&
                    CollaboratorAccessEngine.canInviteCollabTarget(
                        inviterProfile = profile,
                        targetHandleOrId = resolvedCollabHandle,
                        targetDisplayName = resolvedCollabName,
                        ownedSlots = creatorProfiles.value
                    )
                if (cleanCollabQuery.isNotBlank() && !collabAllowed) {
                    _snackbarEvents.tryEmit("You can't collaborate directly with @$cleanCollabQuery. Use your other profile or a creator's Collab ID.")
                }

                // Validate cross-profile promotion target (only another owned profile slot under the same account)
                val validPromotedSlot = promotedProfileId.trim().takeIf { it.isNotBlank() }?.let { pid ->
                    creatorProfiles.value.firstOrNull { it.id == pid && it.id != activePid }
                }
                val resolvedPromoProfileId = validPromotedSlot?.id.orEmpty()
                val resolvedPromoProfileHandle = validPromotedSlot?.username
                    ?: promotedProfileHandle.trim().removePrefix("@").takeIf { resolvedPromoProfileId.isNotBlank() }.orEmpty()
                val resolvedPromoProfileName = validPromotedSlot?.displayName
                    ?: promotedProfileDisplayName.trim().takeIf { resolvedPromoProfileId.isNotBlank() }.orEmpty()
                val promoReachMultiplier = if (resolvedPromoProfileId.isNotBlank()) 1.15 else 1.0

                val nowMs = System.currentTimeMillis()
                val isScheduled = scheduledForEpochMs > nowMs + 60_000L
                val netFollowerTarget = (sim.gainedFollowers - sim.unfollowedCount).coerceAtLeast(1L)
                val newPost = CreatorPost(
                    userId = currentUserId,
                    profileId = activePid,
                    authorHandle = profile.username.trim().removePrefix("@"),
                    authorDisplayName = profile.displayName.trim(),
                    mediaType = validMedia.normalizedMediaType,
                    mediaKey = validMedia.primaryMediaKey,
                    mediaKeys = validMedia.mediaKeys,
                    videoUrl = validMedia.videoUrl,
                    caption = caption.trim().ifBlank {
                        when {
                            isReel -> "New reel drop! Watch till the end."
                            validMedia.normalizedMediaType == "VIDEO" -> "Fresh creator video cut."
                            else -> "Fresh creator frame."
                        }
                    },
                    altText = altText.trim().take(240),
                    audience = cleanAudience,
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
                    taggedUsers = taggedUsers
                        .map { it.trim().removePrefix("@") }
                        .filter { handle ->
                            handle.isNotBlank() && (
                                creatorProfiles.value.any { it.username.equals(handle, ignoreCase = true) } ||
                                    !DemoCommunityAccounts.isBlockedCelebrityIdentity(handle)
                                )
                        }
                        .distinct()
                        .take(10),
                    collaboratorProfileId = if (collabAllowed) resolvedCollabProfileId else "",
                    collaboratorHandle = if (collabAllowed) resolvedCollabHandle else "",
                    collaboratorDisplayName = if (collabAllowed) resolvedCollabName else "",
                    collaboratorAvatarHex = if (collabAllowed) collaboratorAvatarHex.ifBlank { "#DF2C83" } else "",
                    collaboratorStatus = if (collabAllowed) "PENDING" else "NONE",
                    audioTrack = audioTrack.trim().take(100),
                    keepOriginalAudio = keepOriginalAudio,
                    promotedProfileId = resolvedPromoProfileId,
                    promotedProfileHandle = resolvedPromoProfileHandle,
                    promotedProfileDisplayName = resolvedPromoProfileName,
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
                    targetLikes = (sim.likesCount * promoReachMultiplier).toLong().coerceAtLeast(5L),
                    targetComments = sim.commentsCount.coerceAtLeast(1L),
                    targetShares = (sim.sharesCount * promoReachMultiplier).toLong().coerceAtLeast(1L),
                    targetViews = (sim.viewsCount * promoReachMultiplier).toLong().coerceAtLeast(25L),
                    targetFollowers = netFollowerTarget,
                    publishedEpochMs = if (isScheduled) scheduledForEpochMs else nowMs,
                    lastSimulatedEpochMs = nowMs
                )

                _postPublishState.value = PostPublishState.Publishing("Publishing to FameGram...")
                val createRes = repository.createPost(currentUserId, newPost)
                val postId = createRes.getOrNull()
                if (createRes.isFailure || postId.isNullOrBlank()) {
                    val err = createRes.exceptionOrNull()
                    Log.e(TAG, "publishPost failed for mediaType=${newPost.mediaType}", err)
                    val friendly = MediaValidationEngine.humanReadablePublishError(err)
                    _postPublishState.value = PostPublishState.Error(friendly, submissionNonce)
                    _snackbarEvents.tryEmit(friendly)
                    return@launch
                }

                if (submissionNonce != 0L) {
                    lastPublishedPostNonce = submissionNonce
                }

                if (collabAllowed) {
                    if (resolvedCollabProfileId.isNotBlank()) {
                        // Notify the target sibling profile directly so they can accept or decline
                        emitInAppAndPersistNotification(
                            type = "COLLAB",
                            title = "Collab Request",
                            actorHandle = profile.username,
                            message = "@${profile.username} invited you to co-author a ${if (isReel) "Reel" else "Post"}. Accept or decline in Notifications.",
                            relatedPostId = postId,
                            relatedProfileId = resolvedCollabProfileId,
                            deepLinkDestination = "notifications"
                        )
                    }
                    emitInAppAndPersistNotification(
                        type = "COLLAB",
                        title = "Collaborator Invite Sent",
                        actorHandle = resolvedCollabHandle,
                        message = "Invited @$resolvedCollabHandle to co-author this ${if (isReel) "Reel" else "post"}. It will appear as @${profile.username} × @$resolvedCollabHandle once accepted.",
                        relatedPostId = postId,
                        relatedProfileId = activePid,
                        deepLinkDestination = "feed"
                    )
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

                _postPublishState.value = PostPublishState.Success(postId = postId, nonce = submissionNonce)
                _snackbarEvents.tryEmit(
                    "Published! +${sim.coinReward} coins • Engagement will grow naturally over the coming hours and days."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Unexpected publishPost exception", e)
                val friendly = MediaValidationEngine.humanReadablePublishError(e)
                _postPublishState.value = PostPublishState.Error(friendly, submissionNonce)
                _snackbarEvents.tryEmit(friendly)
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

    fun respondToPostCollaboration(postId: String, accept: Boolean) {
        val profile = currentProfile() ?: return
        val post = rawAllPosts.value.firstOrNull { it.id == postId }
            ?: posts.value.firstOrNull { it.id == postId }
            ?: return
        if (post.collaboratorHandle.isBlank() && post.collaboratorProfileId.isBlank()) return
        val nextStatus = if (accept) "ACCEPTED" else "REJECTED"
        val ownerProfileId = ProfileIsolationEngine.normalizeProfileId(post.profileId)
        val ownerHandle = post.authorHandle.ifBlank {
            creatorProfiles.value.firstOrNull { it.id == ownerProfileId }?.username ?: profile.username
        }
        val collabHandle = post.collaboratorHandle.ifBlank { profile.username }
        // Apply instant 0ms optimistic status so feed & notifications update immediately
        _optimisticPostCollabStatus.update { it + (postId to nextStatus) }
        viewModelScope.launch {
            val res = repository.updatePostInteraction(
                userId = currentUserId,
                postId = postId,
                updates = mapOf("collaboratorStatus" to nextStatus)
            )
            if (res.isSuccess) {
                if (accept) {
                    val dualLabel = CollaboratorAccessEngine.formatCollaborativeHandles(
                        ownerHandle,
                        collabHandle
                    )
                    emitInAppAndPersistNotification(
                        type = "COLLAB",
                        title = "Collaboration Active",
                        actorHandle = collabHandle,
                        message = "@$collabHandle accepted your invite! Post now displays as $dualLabel.",
                        relatedPostId = postId,
                        relatedProfileId = ownerProfileId,
                        deepLinkDestination = "feed"
                    )
                    _snackbarEvents.tryEmit("Collaboration accepted • Now live as $dualLabel")
                } else {
                    emitInAppAndPersistNotification(
                        type = "COLLAB",
                        title = "Collaboration Declined",
                        actorHandle = collabHandle,
                        message = "@$collabHandle declined the collab request.",
                        relatedPostId = postId,
                        relatedProfileId = ownerProfileId,
                        deepLinkDestination = "notifications"
                    )
                    _snackbarEvents.tryEmit("Collaboration invite declined.")
                }
            } else {
                // Roll back optimistic status on failure
                _optimisticPostCollabStatus.update { it - postId }
                _snackbarEvents.tryEmit("Could not update collaboration request. Please try again.")
            }
        }
    }

    fun respondToStoryCollaboration(storyId: String, accept: Boolean) {
        val profile = currentProfile() ?: return
        val story = rawAllStories.value.firstOrNull { it.id == storyId }
            ?: stories.value.firstOrNull { it.id == storyId }
            ?: return
        if (story.collaboratorHandle.isBlank() && story.collaboratorProfileId.isBlank()) return
        val nextStatus = if (accept) "ACCEPTED" else "REJECTED"
        val ownerProfileId = ProfileIsolationEngine.normalizeProfileId(story.profileId)
        val collabHandle = story.collaboratorHandle.ifBlank { profile.username }
        _optimisticStoryCollabStatus.update { it + (storyId to nextStatus) }
        viewModelScope.launch {
            val res = repository.updateStoryEngagement(
                userId = currentUserId,
                storyId = storyId,
                updates = mapOf("collaboratorStatus" to nextStatus)
            )
            if (res.isSuccess) {
                emitInAppAndPersistNotification(
                    type = "COLLAB",
                    title = if (accept) "Story Collab Active" else "Story Collab Declined",
                    actorHandle = collabHandle,
                    message = if (accept) "@$collabHandle accepted your story collab! Now live on both stories." else "@$collabHandle declined your story collab request.",
                    relatedPostId = storyId,
                    relatedProfileId = ownerProfileId,
                    deepLinkDestination = "feed"
                )
                _snackbarEvents.tryEmit(
                    if (accept) "Story collaboration accepted!" else "Story collaboration declined."
                )
            } else {
                _optimisticStoryCollabStatus.update { it - storyId }
                _snackbarEvents.tryEmit("Could not update story collaboration. Please try again.")
            }
        }
    }

    fun updateCloseFriends(closeFriendsHandles: List<String>) {
        val cleaned = closeFriendsHandles
            .map { it.trim().removePrefix("@") }
            .filter { it.isNotBlank() && !DemoCommunityAccounts.isBlockedCelebrityIdentity(it) }
            .distinctBy { it.lowercase() }
            .take(100)
        viewModelScope.launch {
            val res = repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf("closeFriendsIds" to cleaned)
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(
                    if (cleaned.isEmpty()) "Close Friends list cleared"
                    else "Close Friends updated (${cleaned.size} ${if (cleaned.size == 1) "person" else "people"})"
                )
            }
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
        countdownTimezone: String = "",
        linkUrl: String = "",
        audience: String = "PUBLIC",
        keepOriginalAudio: Boolean = true,
        canvasElementsJson: String = "",
        promotedProfileId: String = "",
        promotedProfileHandle: String = "",
        promotedProfileDisplayName: String = "",
        collaboratorHandle: String = "",
        collaboratorDisplayName: String = ""
    ) {
        val profile = currentProfile() ?: return
        if (_isPublishing.value) return
        val cleanAudience = audience.ifBlank { "PUBLIC" }
        if (cleanAudience == "CLOSE_FRIENDS" && profile.closeFriendsIds.isEmpty()) {
            _snackbarEvents.tryEmit("Add at least one account to Close Friends before sharing a Close Friends story.")
            return
        }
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
                val resolvedMediaKey = mediaKey.ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY }
                val resolvedVideo = if (mediaType == "VIDEO") {
                    videoUrl.ifBlank { ReelsCatalog.defaultVideoForPreset(resolvedMediaKey) }
                } else {
                    ""
                }
                val nowMs = System.currentTimeMillis()
                val cleanPollOpts = pollOptions.map { it.trim() }.filter { it.isNotEmpty() }.take(4)

                // Phase 2: Realistic new-user experience. Accounts with 0 followers start at 0 genuine views
                // and NEVER receive fake views or celebrity viewers.
                val hasAudience = profile.followerCount > 0L
                val realisticTargetViews = if (hasAudience) {
                    sim.viewsCount.coerceIn(1L, (profile.followerCount * 2L).coerceAtLeast(1L))
                } else {
                    0L
                }
                val realisticTargetReactions = if (hasAudience) {
                    sim.reactionsCount.coerceIn(0L, realisticTargetViews)
                } else {
                    0L
                }
                val realisticTargetFollowers = if (hasAudience) {
                    sim.gainedFollowers.coerceAtLeast(0L)
                } else {
                    0L
                }

                val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
                val validPromotedSlot = promotedProfileId.trim().takeIf { it.isNotBlank() }?.let { pid ->
                    creatorProfiles.value.firstOrNull { it.id == pid && it.id != activePid }
                }
                val resolvedPromoProfileId = validPromotedSlot?.id.orEmpty()
                val resolvedPromoProfileHandle = validPromotedSlot?.username
                    ?: promotedProfileHandle.trim().removePrefix("@").takeIf { resolvedPromoProfileId.isNotBlank() }.orEmpty()
                val resolvedPromoProfileName = validPromotedSlot?.displayName
                    ?: promotedProfileDisplayName.trim().takeIf { resolvedPromoProfileId.isNotBlank() }.orEmpty()

                val cleanCollabQuery = collaboratorHandle.trim().removePrefix("@").take(40)
                val cleanCollabName = collaboratorDisplayName.trim().take(60)
                val matchedSibling = CollaboratorAccessEngine.resolveSiblingTarget(
                    queryOrCollabId = cleanCollabQuery,
                    activeProfileId = activePid,
                    ownedSlots = creatorProfiles.value
                )
                val resolvedCollabPid = matchedSibling?.id.orEmpty()
                val resolvedCollabHandle = matchedSibling?.username ?: cleanCollabQuery
                val resolvedCollabName = matchedSibling?.displayName ?: cleanCollabName.ifBlank { resolvedCollabHandle }
                val storyCollabAllowed = cleanCollabQuery.isNotBlank() &&
                    CollaboratorAccessEngine.canInviteCollabTarget(
                        inviterProfile = profile,
                        targetHandleOrId = resolvedCollabHandle,
                        targetDisplayName = resolvedCollabName,
                        ownedSlots = creatorProfiles.value
                    )

                val story = CreatorStory(
                    userId = currentUserId,
                    profileId = activePid,
                    mediaType = mediaType,
                    mediaKey = resolvedMediaKey,
                    videoUrl = resolvedVideo,
                    overlayText = overlayText.trim(),
                    sticker = sticker.trim(),
                    musicTrack = musicTrack.trim(),
                    keepOriginalAudio = keepOriginalAudio,
                    promotedProfileId = resolvedPromoProfileId,
                    promotedProfileHandle = resolvedPromoProfileHandle,
                    promotedProfileDisplayName = resolvedPromoProfileName,
                    collaboratorProfileId = if (storyCollabAllowed) resolvedCollabPid else "",
                    collaboratorHandle = if (storyCollabAllowed) resolvedCollabHandle else "",
                    collaboratorDisplayName = if (storyCollabAllowed) resolvedCollabName else "",
                    collaboratorStatus = if (storyCollabAllowed) "PENDING" else "NONE",
                    mentions = mentions
                        .map { it.trim().removePrefix("@") }
                        .filter { it.isNotBlank() && !DemoCommunityAccounts.isBlockedCelebrityIdentity(it) }
                        .distinct()
                        .take(8),
                    location = location.trim().take(80),
                    pollQuestion = pollQuestion.trim().take(120),
                    pollOptions = cleanPollOpts,
                    pollVotes = List(cleanPollOpts.size) { 0L },
                    pollVoterHandles = emptyList(),
                    questionPrompt = questionPrompt.trim().take(120),
                    countdownTitle = countdownTitle.trim().take(80),
                    countdownEpochMs = countdownEpochMs.coerceAtLeast(0L),
                    countdownTimezone = countdownTimezone.trim().take(64),
                    canvasElementsJson = canvasElementsJson.take(12000),
                    linkUrl = linkUrl.trim().take(200),
                    audience = cleanAudience,
                    viewsCount = 0L,
                    reactionsCount = 0L,
                    viewers = emptyList(),
                    replies = emptyList(),
                    highlightTitle = "",
                    expiresAtEpochMs = nowMs + WorldClockEngine.ONE_DAY_MS,
                    targetViews = realisticTargetViews,
                    targetReactions = realisticTargetReactions,
                    targetFollowers = realisticTargetFollowers,
                    publishedEpochMs = nowMs,
                    lastSimulatedEpochMs = nowMs
                )
                val res = repository.createStory(currentUserId, story)
                val storyId = res.getOrNull()
                if (res.isFailure || storyId.isNullOrBlank()) {
                    _snackbarEvents.tryEmit("Failed to publish story.")
                    return@launch
                }

                if (storyCollabAllowed && resolvedCollabPid.isNotBlank()) {
                    emitInAppAndPersistNotification(
                        type = "COLLAB",
                        title = "Story Collab Request",
                        actorHandle = profile.username,
                        message = "@${profile.username} invited you to co-share a 24h Story. Accept or decline in Notifications.",
                        relatedPostId = storyId,
                        relatedProfileId = resolvedCollabPid,
                        deepLinkDestination = "notifications"
                    )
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
                    if (hasAudience) {
                        "Story is live for 24h! +${sim.coinReward} coins • Views & reactions update live as people watch."
                    } else {
                        "Story is live for 24h! +${sim.coinReward} coins • Starts at 0 views and updates as real viewers watch."
                    }
                )
            } finally {
                _isPublishing.value = false
            }
        }
    }

    /**
     * Records a genuine unique story view for [viewerHandle] without duplicate counting per account.
     */
    fun recordGenuineStoryView(
        storyId: String,
        viewerHandle: String,
        viewerDisplayName: String,
        avatarColorHex: String = "#DF2C83"
    ) {
        val story = stories.value.firstOrNull { it.id == storyId } ?: return
        val normalizedHandle = viewerHandle.trim().removePrefix("@").lowercase()
        if (normalizedHandle.isBlank()) return
        if (DemoCommunityAccounts.isBlockedCelebrityIdentity(normalizedHandle, viewerDisplayName)) return
        val existingHandles = story.viewers
            .map { QuotaAndLoyaltyEngine.parseStoryViewer(it).handle.lowercase() }
            .toSet()
        if (normalizedHandle in existingHandles) return
        val entry = QuotaAndLoyaltyEngine.encodeStoryViewer(
            StoryViewerEntry(
                handle = normalizedHandle,
                displayName = viewerDisplayName.trim().ifBlank { normalizedHandle },
                reactionEmoji = "",
                liked = false,
                viewedAtEpochMs = System.currentTimeMillis(),
                avatarColorHex = avatarColorHex.ifBlank { "#DF2C83" },
                isOnline = true
            )
        )
        viewModelScope.launch {
            repository.updateStoryEngagement(
                userId = currentUserId,
                storyId = storyId,
                updates = mapOf(
                    "viewsCount" to FieldValue.increment(1L),
                    "viewers" to (listOf(entry) + story.viewers).distinct().take(50)
                )
            )
        }
    }

    /**
     * Casts a single deduplicated vote on a story poll and persists updated votes to Firestore.
     */
    fun voteOnStoryPoll(storyId: String, optionIndex: Int, voterHandle: String? = null) {
        val profile = currentProfile() ?: return
        val story = stories.value.firstOrNull { it.id == storyId } ?: return
        val effectiveVoter = (voterHandle ?: profile.username).trim().removePrefix("@")
        val voteResult = StoryPollEngine.castVote(
            options = story.pollOptions,
            currentVotes = story.pollVotes,
            existingVoterHandles = story.pollVoterHandles,
            voterHandle = effectiveVoter,
            selectedOptionIndex = optionIndex
        )
        if (!voteResult.accepted) {
            _snackbarEvents.tryEmit(
                if (voteResult.alreadyVoted) "You have already voted on this poll." else "Unable to submit vote."
            )
            return
        }
        viewModelScope.launch {
            val res = repository.updateStoryEngagement(
                userId = currentUserId,
                storyId = storyId,
                updates = mapOf(
                    "pollVotes" to voteResult.updatedVotes,
                    "pollVoterHandles" to voteResult.updatedVoterHandles
                )
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Vote recorded!")
            }
        }
    }

    /**
     * Notifies the creator when a story countdown reaches completion (00:00:00).
     */
    fun notifyCountdownCompleted(storyId: String, countdownTitle: String) {
        val titleClean = countdownTitle.trim().ifBlank { "Story Countdown" }
        viewModelScope.launch {
            emitInAppAndPersistNotification(
                type = "SYSTEM",
                title = "Countdown Completed",
                actorHandle = "famegram",
                message = "\"$titleClean\" has reached zero and is now complete!",
                relatedPostId = storyId,
                deepLinkDestination = "feed"
            )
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
                delay(if (initialOfflineSyncDone) 12_000L else 2_200L)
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
     * Admin-only time-speed control (`1x`, `10x`, `60x`). Strictly blocked for ordinary users.
     */
    fun setWorldSpeedMultiplier(multiplier: Long, isAdminAuthorized: Boolean = false) {
        if (!isAdminAuthorized) {
            _snackbarEvents.tryEmit("Developer time controls are restricted to verified administrators.")
            return
        }
        val clamped = multiplier.coerceIn(1L, 60L)
        viewModelScope.launch {
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf("worldSpeedMultiplier" to clamped)
            )
            _snackbarEvents.tryEmit("Admin Timeline Speed set to ${clamped}x")
        }
    }

    /**
     * Admin-only fast-forward helper (e.g. +1h, +6h, +24h). Strictly blocked for ordinary users.
     */
    fun fastForwardWorldHours(hours: Long, isAdminAuthorized: Boolean = false) {
        if (!isAdminAuthorized) {
            _snackbarEvents.tryEmit("Developer time controls are restricted to verified administrators.")
            return
        }
        val profile = currentProfile() ?: return
        val safeHours = hours.coerceIn(1L, 168L)
        viewModelScope.launch {
            runWorldSimulationTick(
                profile = profile,
                forcedSimulatedAdvanceMs = safeHours * WorldClockEngine.ONE_HOUR_MS
            )
            _snackbarEvents.tryEmit("Admin Timeline advanced +${safeHours}h across posts & stories!")
        }
    }

    private suspend fun runWorldSimulationTick(
        profile: PlayerProfile,
        forcedSimulatedAdvanceMs: Long
    ) {
        val startSwitchGen = switchGeneration.get()
        if (isWorldSyncInFlight || switchProfileJob?.isActive == true) return
        isWorldSyncInFlight = true
        try {
            val realNowMs = System.currentTimeMillis()
            val lastSync = if (profile.lastWorldSyncEpochMs > 0L) profile.lastWorldSyncEpochMs else realNowMs
            val effectiveSpeed = profile.worldSpeedMultiplier.coerceIn(1L, 60L)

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
                val existingStory = stories.value.firstOrNull { it.id == d.storyId }
                val updates = mutableMapOf<String, Any>(
                    "lastSimulatedEpochMs" to d.newLastSimulatedEpochMs
                )
                if (d.viewsDelta > 0L) updates["viewsCount"] = FieldValue.increment(d.viewsDelta)
                if (d.reactionsDelta > 0L) updates["reactionsCount"] = FieldValue.increment(d.reactionsDelta)
                if (d.newViewers.isNotEmpty()) {
                    val existing = existingStory?.viewers ?: emptyList()
                    val encoded = d.newViewers.map { QuotaAndLoyaltyEngine.encodeStoryViewer(it) }
                    updates["viewers"] = (encoded + existing).distinct().take(50)
                }
                if (d.newReplies.isNotEmpty()) {
                    val existing = existingStory?.replies ?: emptyList()
                    updates["replies"] = (d.newReplies + existing).distinct().take(20)
                }
                if (d.pollVoteIncrements.isNotEmpty() && existingStory != null && existingStory.pollOptions.size >= 2) {
                    val baseVotes = List(existingStory.pollOptions.size) { idx ->
                        existingStory.pollVotes.getOrElse(idx) { 0L }
                    }
                    val mergedVotes = baseVotes.mapIndexed { idx, cur ->
                        cur + d.pollVoteIncrements.getOrElse(idx) { 0L }
                    }
                    updates["pollVotes"] = mergedVotes
                }
                repository.updateStoryEngagement(currentUserId, d.storyId, updates)
            }

            // Add realistic organic simulated follower profiles when followers grow
            val netFollowerDelta = summary.totalNewFollowers - summary.totalLostFollowers
            if (summary.totalNewFollowers > 0L) {
                val rosterCount = summary.totalNewFollowers.coerceAtMost(8L).toInt()
                val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
                val generated = FollowerSimulationEngine.generateSimulatedFollowers(
                    ownerUserId = currentUserId,
                    count = rosterCount,
                    source = "ORGANIC"
                ).map { it.copy(profileId = activePid) }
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

            if (switchGeneration.get() != startSwitchGen || switchProfileJob?.isActive == true) return
            repository.updateGameplayStats(currentUserId, profileUpdates)

            // Advance active Promotion Campaigns organically (passing freshly applied views for immediate community joins)
            val justAppliedViews = buildMap<String, Long> {
                summary.postDeltas.forEach { if (it.viewsDelta > 0L) put(it.postId, it.viewsDelta) }
                summary.storyDeltas.forEach { if (it.viewsDelta > 0L) put(it.storyId, it.viewsDelta) }
            }
            tickActivePromotions(
                profile = profile,
                nowMs = realNowMs,
                forcedAdvanceMs = forcedSimulatedAdvanceMs,
                justAppliedViewsByContentId = justAppliedViews
            )
            // Instagram-style Bio Link Community Conversion Funnel (strictly active profile)
            tickBioLinkCommunityConversion(
                profile = profile,
                newViewsDelta = summary.totalNewViews,
                elapsedSimulatedMs = summary.elapsedSimulatedMs,
                nowMs = realNowMs
            )
            // Living Community 3.0 tick: post engagement, polls, health/loyalty, cohorts, chat & member posts
            tickLivingCommunities(profile = profile, nowMs = realNowMs)

            if (summary.totalNewComments > 0L) {
                val topCommentDelta = summary.postDeltas.firstOrNull { it.newComments.isNotEmpty() }
                val firstComment = topCommentDelta?.newComments?.firstOrNull()
                if (topCommentDelta != null && firstComment != null) {
                    val parts = firstComment.split("|", limit = 2)
                    val commenterHandle = parts.getOrNull(0)?.trim()?.removePrefix("@").orEmpty().ifBlank { "arjun.creates" }
                    val commentBody = parts.getOrNull(1)?.trim().orEmpty().take(90)
                    emitInAppAndPersistNotification(
                        type = "COMMENT",
                        title = "New comment on your post",
                        actorHandle = commenterHandle,
                        message = "\"$commentBody\"",
                        relatedPostId = topCommentDelta.postId,
                        deepLinkDestination = "home",
                        eventId = "comment_${topCommentDelta.postId}_${realNowMs / (5L * WorldClockEngine.ONE_MINUTE_MS)}"
                    )
                }
            }

            // Offline AI check-in & Collab invite when returning from >= 45m away (or fast-forward)
            if (summary.triggerOfflineAiPersonaId != null) {
                val p = CelebrityCatalog.findById(summary.triggerOfflineAiPersonaId)
                if (p != null) {
                    val checkIn = "Hey! Just saw your recent FameGram activity — your engagement curve is looking super steady. What are you dropping next?"
                    val isReq = shouldRouteToMessageRequests(profile, p.id, p.role)
                    repository.addChatMessage(currentUserId, p.id, "AI", checkIn)
                    repository.upsertChatThread(
                        userId = currentUserId,
                        contactId = p.id,
                        contactName = p.name,
                        contactHandle = p.handle,
                        contactRole = p.role.name,
                        relationshipLevel = (chatThreads.value.firstOrNull { it.contactId == p.id }?.relationshipLevel ?: 20L),
                        lastMessage = checkIn,
                        unreadCount = 1L,
                        isRequest = isReq
                    )
                    emitInAppAndPersistNotification(
                        type = if (isReq) "DM" else "CELEB",
                        title = if (isReq) "${p.name} sent a message request" else "${p.name} sent a DM",
                        actorHandle = p.handle,
                        senderId = p.id,
                        message = checkIn,
                        relatedConversationId = p.id,
                        deepLinkDestination = if (isReq) "dm_inbox" else "chat:${p.id}"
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

    fun registerFcmToken(token: String, context: Context? = null) {
        if (token.isBlank()) return
        val activeProf = currentProfile()?.activeProfileId?.ifBlank { "primary" } ?: "primary"
        viewModelScope.launch {
            if (context != null) {
                runCatching {
                    val dbId = context.getString(com.example.R.string.firestore_database_id)
                    val db = com.google.firebase.firestore.FirebaseFirestore.getInstance(dbId)
                    FcmTokenManager.persistDeviceToken(context, db, currentUserId, token, activeProf)
                }.onFailure {
                    repository.upsertFcmToken(currentUserId, token, profileId = activeProf)
                }
            } else {
                repository.upsertFcmToken(currentUserId, token, profileId = activeProf)
            }
        }
    }

    suspend fun deactivateFcmTokenNow(context: Context) {
        kotlinx.coroutines.withTimeoutOrNull(2_500L) {
            runCatching {
                val dbId = context.getString(com.example.R.string.firestore_database_id)
                val db = com.google.firebase.firestore.FirebaseFirestore.getInstance(dbId)
                FcmTokenManager.deactivateCurrentDeviceToken(db, currentUserId)
            }
        }
    }

    fun deactivateFcmTokenOnLogout(context: Context) {
        viewModelScope.launch {
            deactivateFcmTokenNow(context)
        }
    }

    fun markNotificationOpened(notificationDocId: String) {
        if (notificationDocId.isBlank()) return
        viewModelScope.launch {
            repository.markNotificationOpened(currentUserId, notificationDocId)
        }
    }

    fun sendTestNotification(context: Context) {
        val prefs = notificationPreferences.value
        val diag = NotificationChannels.inspectDeviceDiagnostics(context)
        if (!diag.postNotificationsGranted || !diag.areNotificationsEnabled) {
            _snackbarEvents.tryEmit(
                "Android notification permission is OFF for FameGram. Tap Enable or Open System Settings first."
            )
            return
        }
        val payload = DeepLinkPayload(
            destination = "notifications",
            title = "FameGram Notifications Ready",
            body = "Local device channel check succeeded across ${diag.channels.size} Android channels. Tap to view Activity.",
            type = "ADMIN_ANNOUNCEMENT",
            priority = "IMPORTANT",
            actorHandle = "famegram",
            eventId = "test_${System.currentTimeMillis()}"
        )
        val displayed = NotificationChannels.dispatchNotification(
            context = context,
            payload = payload,
            preferences = prefs,
            forceSystemTray = true
        )
        _snackbarEvents.tryEmit(
            if (displayed) "Device notification displayed in Android shade!"
            else "Android blocked the notification (check channel or Do Not Disturb settings)."
        )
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
        val effectiveProfileId = relatedProfileId.ifBlank {
            ProfileIsolationEngine.normalizeProfileId(currentProfile()?.activeProfileId)
        }
        repository.addNotification(
            userId = currentUserId,
            type = type,
            title = title,
            actorHandle = actorHandle,
            senderId = senderId,
            message = message,
            relatedPostId = relatedPostId,
            relatedConversationId = relatedConversationId,
            relatedProfileId = effectiveProfileId,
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

    fun toggleFollowPublicProfile(target: PublicProfileRecord) {
        val profile = currentProfile() ?: return
        val followKey = "pub_${target.ownerUserId}_${target.profileId}"
        viewModelScope.launch {
            val currentlyFollowing = followKey in profile.followingIds || target.profileId in profile.followingIds
            val updatedList = if (currentlyFollowing) {
                profile.followingIds - followKey - target.profileId
            } else {
                (profile.followingIds + followKey).distinct().take(200)
            }
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "followingIds" to updatedList,
                    "followingCount" to updatedList.size.toLong()
                )
            )
            _snackbarEvents.tryEmit(
                if (currentlyFollowing) "Unfollowed @${target.username}" else "Following @${target.username}"
            )
        }
    }

    // --- FAMEGRAM AI WORLD (STAGE 2: AI CHARACTER IDENTITY & CONTROLS) ---

    fun toggleFollowAiCharacter(character: AiCharacter) {
        val repo = aiWorldRepository ?: return
        val activePid = activeProfileIdFlow.value
        val currentlyFollowing = userAiCharacterStates.value[character.characterId]?.followed == true
        val nextFollowed = !currentlyFollowing
        viewModelScope.launch {
            val res = repo.setFollowAiCharacter(currentUserId, character.characterId, nextFollowed, activePid)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(
                    if (nextFollowed) "Following ${character.displayName} (AI)" else "Unfollowed @${character.username}"
                )
            }
        }
    }

    fun toggleMuteAiCharacter(character: AiCharacter) {
        val repo = aiWorldRepository ?: return
        val activePid = activeProfileIdFlow.value
        val currentlyMuted = userAiCharacterStates.value[character.characterId]?.muted == true
        val nextMuted = !currentlyMuted
        viewModelScope.launch {
            val res = repo.setMuteAiCharacter(currentUserId, character.characterId, nextMuted, activePid)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(
                    if (nextMuted) "Muted @${character.username} (AI)" else "Unmuted @${character.username}"
                )
            }
        }
    }

    fun setAiMemoryEnabled(character: AiCharacter, enabled: Boolean) {
        val repo = aiWorldRepository ?: return
        val activePid = activeProfileIdFlow.value
        viewModelScope.launch {
            val res = repo.setAiMemoryEnabled(currentUserId, character.characterId, enabled, activePid)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(
                    if (enabled) "Conversation memory enabled for ${character.displayName}"
                    else "Conversation memory paused for ${character.displayName}"
                )
            }
        }
    }

    fun clearAiConversationAndMemory(character: AiCharacter) {
        val repo = aiWorldRepository ?: return
        val activePid = activeProfileIdFlow.value
        viewModelScope.launch {
            val res = repo.clearConversationAndMemory(currentUserId, character.characterId, activePid)
            if (res.isSuccess) {
                _aiChatStatesByContact.update { it - character.characterId }
                _snackbarEvents.tryEmit("Cleared conversation & memory with ${character.displayName}")
            }
        }
    }

    fun openAiCharacterChat(character: AiCharacter) {
        openChat(character.toDirectoryPersona())
    }

    // --- AI DIRECT MESSAGES ---

    private fun updateAiChatState(
        contactId: String,
        transform: (AiChatUiState) -> AiChatUiState
    ) {
        _aiChatStatesByContact.update { current ->
            val prev = current[contactId] ?: AiChatUiState(contactId = contactId)
            current + (contactId to transform(prev).copy(contactId = contactId))
        }
    }

    fun syncActiveContact(persona: DirectoryPersona) {
        if (_activeContactId.value != persona.id) {
            _activeContactId.value = persona.id
            viewModelScope.launch {
                repository.markThreadRead(currentUserId, persona.id)
            }
        }
    }

    fun openChat(persona: DirectoryPersona) {
        _activeContactId.value = persona.id
        // Preserve any active streaming or retry state for this contact instead of wiping it
        _aiChatStatesByContact.update { current ->
            if (persona.id in current) current else current + (persona.id to AiChatUiState(contactId = persona.id))
        }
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
        // Detach active room view while allowing any in-flight AI reply to finish persisting safely
        _activeContactId.value = null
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
        if (trimmed.isEmpty()) return

        val existingState = _aiChatStatesByContact.value[persona.id]
        if (existingState?.isStreaming == true && !isRetry) return

        val nowMs = System.currentTimeMillis()
        val sig = "$messageType|$trimmed"
        val prevSend = lastDmSendByContact[persona.id]
        if (!isRetry && prevSend != null && prevSend.first == sig && (nowMs - prevSend.second) < 1_200L) {
            return
        }
        lastDmSendByContact[persona.id] = sig to nowMs

        // Cancel any stale job for this specific contact on retry (never touches other characters' jobs)
        if (isRetry) {
            activeAiJobs.remove(persona.id)?.cancel()
        }

        val job = viewModelScope.launch {
            val currentThread = chatThreads.value.firstOrNull { it.contactId == persona.id }
            val currentRel = currentThread?.relationshipLevel ?: 15L
            val existingMemory = currentThread?.memorySummary ?: ""
            val currentWarnings = currentThread?.warningCount ?: 0L
            val alreadyBlocked = ModerationEngine.isConversationBlocked(currentThread)

            // PHASE 9: Per-Conversation Abuse & Harassment Moderation BEFORE persisting or calling AI
            val modResult = ModerationEngine.evaluateOutgoingMessage(
                messageText = trimmed,
                currentWarningCount = currentWarnings,
                alreadyBlocked = alreadyBlocked
            )
            if (modResult.isViolation) {
                if (currentThread == null) {
                    repository.upsertChatThread(
                        userId = currentUserId,
                        contactId = persona.id,
                        contactName = persona.name,
                        contactHandle = persona.handle,
                        contactRole = persona.role.name,
                        relationshipLevel = currentRel,
                        lastMessage = "Safety warning issued (${modResult.nextWarningCount}/3)",
                        unreadCount = 0L
                    )
                }
                repository.updateChatThreadFlags(
                    userId = currentUserId,
                    contactId = persona.id,
                    updates = mapOf(
                        "warningCount" to modResult.nextWarningCount,
                        "moderationBlocked" to modResult.shouldBlockConversation,
                        "moderationBlockedReason" to modResult.sanitizedReasonSummary,
                        "lastViolationEpochMs" to nowMs
                    )
                )
                updateAiChatState(persona.id) {
                    AiChatUiState(
                        contactId = persona.id,
                        isStreaming = false,
                        streamingText = "",
                        moderationWarningBanner = modResult.warningMessage
                    )
                }
                _snackbarEvents.tryEmit(modResult.warningMessage)
                return@launch
            }

            if (!isRetry && !checkAndConsumeQuota(profile, QuotaAction.DIRECT_MESSAGE)) return@launch

            updateAiChatState(persona.id) {
                AiChatUiState(
                    contactId = persona.id,
                    isStreaming = true,
                    streamingText = "",
                    errorMessage = null,
                    lastFailedMessage = null,
                    moderationWarningBanner = null
                )
            }

            var receivedTerminalEvent = false
            try {
                // 1. Load conversation-isolated history strictly for THIS persona BEFORE adding new message
                val fetchedHistory = repository.getRecentChatMessages(
                    userId = currentUserId,
                    contactId = persona.id,
                    limit = 40L
                )
                val historySnapshot = if (fetchedHistory.isNotEmpty()) {
                    fetchedHistory
                } else if (_activeContactId.value == persona.id) {
                    activeMessages.value
                } else {
                    emptyList()
                }

                // 2. Persist user's message immediately so UI reflects it right away (skipped on Retry to prevent duplicates)
                if (!isRetry) {
                    repository.upsertChatThread(
                        userId = currentUserId,
                        contactId = persona.id,
                        contactName = persona.name,
                        contactHandle = persona.handle,
                        contactRole = persona.role.name,
                        relationshipLevel = currentRel,
                        lastMessage = trimmed,
                        unreadCount = 0L,
                        acceptRequestIfPresent = true
                    )
                    val saveUserRes = repository.addChatMessage(
                        userId = currentUserId,
                        contactId = persona.id,
                        sender = "PLAYER",
                        text = trimmed,
                        messageType = messageType,
                        mediaUri = mediaUri,
                        replyToText = replyToText,
                        voiceDurationSec = voiceDurationSec
                    )
                    if (saveUserRes.isFailure) {
                        Log.w(TAG, "Failed to persist player DM before AI stream for ${persona.id}")
                    }
                }

                val contextNote = if (replyToText.isNotBlank()) "Player is replying to: $replyToText" else ""

                // 3. Stream authentic Gemini AI reply using this character's distinct personality & isolated history
                aiChatRepository.streamPersonaReply(
                    persona = persona,
                    playerProfile = profile,
                    relationshipLevel = currentRel,
                    recentHistory = historySnapshot,
                    userMessage = trimmed,
                    memorySummary = existingMemory,
                    extraContext = contextNote
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Delta -> {
                            updateAiChatState(persona.id) {
                                it.copy(
                                    isStreaming = true,
                                    streamingText = event.accumulatedText,
                                    errorMessage = null
                                )
                            }
                        }
                        is AiStreamEvent.Completed -> {
                            receivedTerminalEvent = true
                            val relDelta = QuotaAndLoyaltyEngine.evaluateMessageRelationshipDelta(trimmed)
                            val nextRel = (currentRel + relDelta).coerceIn(0L, 100L)
                            val oldTier = QuotaAndLoyaltyEngine.tierForScore(currentRel)
                            val newTier = QuotaAndLoyaltyEngine.tierForScore(nextRel)
                            val updatedMemory = AiChatRepository.updateConversationMemory(
                                existingMemory = existingMemory,
                                latestUserMessage = trimmed,
                                latestAiReply = event.finalText
                            )
                            val nextUnread = if (_activeContactId.value == persona.id) {
                                0L
                            } else {
                                (currentThread?.unreadCount ?: 0L) + 1L
                            }

                            val saveAiRes = repository.addChatMessage(currentUserId, persona.id, "AI", event.finalText)
                            if (saveAiRes.isFailure) {
                                updateAiChatState(persona.id) {
                                    AiChatUiState(
                                        contactId = persona.id,
                                        isStreaming = false,
                                        streamingText = "",
                                        errorMessage = "Reply generated but could not be saved. Tap Retry.",
                                        lastFailedMessage = trimmed
                                    )
                                }
                                return@collect
                            }

                            repository.upsertChatThread(
                                userId = currentUserId,
                                contactId = persona.id,
                                contactName = persona.name,
                                contactHandle = persona.handle,
                                contactRole = persona.role.name,
                                relationshipLevel = nextRel,
                                lastMessage = event.finalText,
                                unreadCount = nextUnread,
                                memorySummary = updatedMemory
                            )
                            updateAiChatState(persona.id) { AiChatUiState(contactId = persona.id) }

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
                            receivedTerminalEvent = true
                            updateAiChatState(persona.id) {
                                AiChatUiState(
                                    contactId = persona.id,
                                    isStreaming = false,
                                    streamingText = "",
                                    errorMessage = event.message,
                                    lastFailedMessage = trimmed
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                receivedTerminalEvent = true
                Log.e(TAG, "sendAiMessage failed unexpectedly for ${persona.id}", e)
                updateAiChatState(persona.id) {
                    AiChatUiState(
                        contactId = persona.id,
                        isStreaming = false,
                        streamingText = "",
                        errorMessage = AiChatRepository.humanReadableAiError(e),
                        lastFailedMessage = trimmed
                    )
                }
            } finally {
                activeAiJobs.remove(persona.id)
                // Guarantee streaming lock is NEVER left stuck true for this contact
                val latest = _aiChatStatesByContact.value[persona.id]
                if (!receivedTerminalEvent && latest?.isStreaming == true) {
                    updateAiChatState(persona.id) {
                        AiChatUiState(
                            contactId = persona.id,
                            isStreaming = false,
                            streamingText = "",
                            errorMessage = "AI reply ended unexpectedly. Tap Retry to resend.",
                            lastFailedMessage = trimmed
                        )
                    }
                }
            }
        }
        activeAiJobs[persona.id] = job
    }

    fun submitModerationAppeal(thread: ChatThread, explanation: String) {
        val clean = explanation.trim()
        if (clean.length < 10) {
            _snackbarEvents.tryEmit("Please share at least 10 characters explaining your appeal.")
            return
        }
        viewModelScope.launch {
            val appeal = ModerationAppeal(
                userId = currentUserId,
                profileId = activeProfileIdFlow.value,
                contactId = thread.contactId,
                contactName = thread.contactName,
                warningCountAtBlock = thread.warningCount.coerceAtLeast(3L),
                blockReason = thread.moderationBlockedReason.ifBlank { "Repeated abusive behaviour (3/3)" },
                userExplanation = clean
            )
            val res = repository.submitModerationAppeal(currentUserId, appeal)
            if (res.isSuccess) {
                repository.updateChatThreadFlags(
                    userId = currentUserId,
                    contactId = thread.contactId,
                    updates = mapOf(
                        "appealStatus" to "SUBMITTED",
                        "appealMessage" to clean.take(300)
                    )
                )
                _snackbarEvents.tryEmit("Free moderation appeal submitted for ${thread.contactName}. Other conversations remain open.")
            } else {
                _snackbarEvents.tryEmit("Could not submit appeal right now. Please try again.")
            }
        }
    }

    fun dismissModerationWarningBanner() {
        val activeId = _activeContactId.value ?: return
        updateAiChatState(activeId) { it.copy(moderationWarningBanner = null) }
    }

    override fun onCleared() {
        activeAiJobs.values.forEach { it.cancel() }
        activeAiJobs.clear()
        super.onCleared()
    }

    // --- ONBOARDING, DISCOVERY PREFERENCES & PROMO CAP (PHASES 2, 3, 11, 13, 16) ---

    fun saveOnboardingProgress(
        step: Long,
        displayName: String? = null,
        username: String? = null,
        dateOfBirth: String? = null,
        genderOptional: String? = null,
        countryRegion: String? = null,
        bio: String? = null,
        avatarPreset: String? = null,
        privateAccount: Boolean? = null,
        interests: List<String>? = null,
        contentPreferences: List<String>? = null,
        completed: Boolean = false
    ) {
        val safeStep = step.coerceIn(0L, 6L)
        val safeDisplayName = displayName?.trim()?.takeIf { it.isNotBlank() }?.take(50)
        val safeUsername = username?.trim()?.lowercase()?.replace(Regex("[^a-z0-9._]"), "")
            ?.takeIf { it.length >= 3 }?.take(30)
        val safeDob = dateOfBirth?.trim()?.take(20)
        val safeGender = genderOptional?.trim()?.take(30)
        val safeCountry = countryRegion?.trim()?.take(40)
        val safeBio = bio?.trim()?.take(200)
        val safeAvatar = avatarPreset?.trim()?.takeIf { it.isNotBlank() }?.take(300)
        val safeInterests = interests?.take(15)
        val safeContentPrefs = contentPreferences?.take(12)

        // Immediately reflect progress/completion locally so the user transitions straight to Home Feed without ever stalling
        val prev = _localOnboardingOverride.value
        _localOnboardingOverride.value = LocalOnboardingOverride(
            completed = (prev?.completed == true) || completed,
            step = maxOf(prev?.step ?: 0L, safeStep),
            displayName = safeDisplayName ?: prev?.displayName,
            username = safeUsername ?: prev?.username,
            dateOfBirth = safeDob ?: prev?.dateOfBirth,
            genderOptional = safeGender ?: prev?.genderOptional,
            countryRegion = safeCountry ?: prev?.countryRegion,
            bio = safeBio ?: prev?.bio,
            avatarPreset = safeAvatar ?: prev?.avatarPreset,
            privateAccount = privateAccount ?: prev?.privateAccount,
            interests = safeInterests ?: prev?.interests,
            contentPreferences = safeContentPrefs ?: prev?.contentPreferences
        )

        viewModelScope.launch {
            val updates = mutableMapOf<String, Any>(
                "onboardingStep" to safeStep,
                "onboardingCompleted" to completed
            )
            safeDisplayName?.let { updates["displayName"] = it }
            safeUsername?.let { updates["username"] = it }
            safeDob?.let { updates["dateOfBirth"] = it }
            safeGender?.let { updates["genderOptional"] = it }
            safeCountry?.let { updates["countryRegion"] = it }
            safeBio?.let { updates["bio"] = it }
            safeAvatar?.let { updates["avatarPreset"] = it }
            privateAccount?.let { updates["privateAccount"] = it }
            safeInterests?.let { updates["interests"] = it }
            safeContentPrefs?.let { updates["contentPreferences"] = it }

            val primaryResult = repository.updateProfileCustomization(currentUserId, updates)
            if (primaryResult.isFailure && completed) {
                // Retry with minimal completion flag so onboardingCompleted = true persists even on legacy docs
                val fallbackResult = repository.markOnboardingCompletedMinimal(currentUserId, safeStep)
                if (fallbackResult.isFailure) {
                    _snackbarEvents.tryEmit("Profile setup finished! Cloud sync will retry automatically.")
                }
            }
        }
    }

    fun updateDiscoveryPreferences(
        creatorPreference: String,
        priorityTags: List<String>,
        prioritizeCelebrities: Boolean,
        prioritizeNewCreators: Boolean
    ) {
        val profile = currentProfile() ?: return
        val ent = QuotaAndLoyaltyEngine.entitlementsFor(profile)
        val safeCreatorPref = if (ent.supportsAdvancedDiscovery) {
            creatorPreference.uppercase().takeIf { it in setOf("ALL", "WOMEN", "MEN") } ?: "ALL"
        } else {
            "ALL"
        }
        viewModelScope.launch {
            val res = repository.updateProfileCustomization(
                currentUserId,
                mapOf(
                    "discoveryCreatorPreference" to safeCreatorPref,
                    "discoveryPriorityTags" to priorityTags.take(10),
                    "prioritizeCelebrities" to (if (ent.supportsAdvancedDiscovery) prioritizeCelebrities else false),
                    "prioritizeNewCreators" to (if (ent.supportsAdvancedDiscovery) prioritizeNewCreators else false)
                )
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Discovery preferences saved!")
            }
        }
    }

    fun recordPremiumPromoDismissed() {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            repository.updateProfileCustomization(
                currentUserId,
                mapOf(
                    "premiumPromoDismissedCount" to (profile.premiumPromoDismissedCount + 1L),
                    "premiumPromoLastShownEpochMs" to System.currentTimeMillis()
                )
            )
        }
    }

    fun updateLiveAndStorySettings(liveViewerCap: Long, storyTopViewersCount: Int) {
        viewModelScope.launch {
            repository.updateProfileCustomization(
                currentUserId,
                mapOf(
                    "liveViewerCap" to liveViewerCap.coerceIn(1_000L, 100_000_000L),
                    "storyTopViewersCount" to storyTopViewersCount.coerceIn(30, 100)
                )
            )
            _snackbarEvents.tryEmit("Live & Story analytics preferences updated!")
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

    fun declineMessageRequest(contactId: String) {
        viewModelScope.launch {
            repository.declineMessageRequest(currentUserId, contactId)
            _snackbarEvents.tryEmit("Message request declined")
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

    // --- 3-TIER MONTHLY SUBSCRIPTIONS (BASIC/PRO/MAX) + SEPARATE SANDBOX MONTHLY & ACCESS CODES ---

    fun submitPendingTierSubscription(
        tier: SubscriptionTier,
        purchaseToken: String,
        autoRenewing: Boolean
    ) {
        viewModelScope.launch {
            val res = repository.submitMonthlySubscriptionForVerification(
                userId = currentUserId,
                purchaseToken = purchaseToken,
                autoRenewing = autoRenewing,
                requestedTier = tier
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(
                    "FameGram ${tier.displayName} (${tier.priceDisplay}) received! Awaiting Google Play server verification."
                )
            } else {
                _snackbarEvents.tryEmit("Could not sync subscription token. Tap Restore Purchases to retry.")
            }
        }
    }

    fun submitPendingMonthlySubscription(purchaseToken: String, autoRenewing: Boolean) {
        submitPendingTierSubscription(SubscriptionTier.MAX, purchaseToken, autoRenewing)
    }

    fun submitPendingSandboxMonthlySubscription(purchaseToken: String, autoRenewing: Boolean = true) {
        viewModelScope.launch {
            val res = repository.submitSandboxMonthlyForVerification(
                userId = currentUserId,
                purchaseToken = purchaseToken,
                autoRenewing = autoRenewing
            )
            if (res.isSuccess) {
                _snackbarEvents.tryEmit(
                    "Sandbox Monthly (${QuotaAndLoyaltyEngine.SANDBOX_PRICE_DISPLAY}) received! Awaiting server verification."
                )
            } else {
                _snackbarEvents.tryEmit("Could not sync Sandbox subscription token. Tap Restore Purchases to retry.")
            }
        }
    }

    fun submitPendingSandboxPurchase(purchaseToken: String) {
        submitPendingSandboxMonthlySubscription(purchaseToken, autoRenewing = true)
    }

    fun onPlaySubscriptionVerified(productId: String, tierLabel: String) {
        if (productId == QuotaAndLoyaltyEngine.SANDBOX_MONTHLY_PRODUCT_ID) {
            _sandboxUnlockedEvent.value = true
            _snackbarEvents.tryEmit("FameGram Sandbox verified! Unlocking unlimited sandbox tools...")
        } else {
            _premiumUnlockedEvent.value = true
            val label = tierLabel.ifBlank { SubscriptionTier.fromProductId(productId)?.displayName ?: "Premium" }
            _snackbarEvents.tryEmit("FameGram $label verified! Entitlements synced live.")
        }
    }

    private val _isRedeemingCode = MutableStateFlow(false)
    val isRedeemingCode: StateFlow<Boolean> = _isRedeemingCode.asStateFlow()

    fun redeemAccessCode(code: String, onError: (String) -> Unit) {
        if (currentProfile() == null) {
            onError("Sign in to redeem an access code.")
            return
        }
        if (_isRedeemingCode.value) return
        val formatError = RedeemCodeEngine.validateFormat(code)
        if (formatError != null) {
            onError(formatError)
            return
        }
        viewModelScope.launch {
            _isRedeemingCode.value = true
            try {
                val res = repository.redeemAccessCodeViaBackend(code)
                res.onSuccess { outcome ->
                    if (!outcome.grantedTier.isNullOrBlank()) {
                        _premiumUnlockedEvent.value = true
                        emitInAppAndPersistNotification(
                            type = "MILESTONE",
                            title = "FameGram ${outcome.grantedTier} Activated!",
                            actorHandle = "famegram_vip",
                            message = outcome.message,
                            deepLinkDestination = "premium"
                        )
                    }
                    if (outcome.grantsSandbox) {
                        _sandboxUnlockedEvent.value = true
                        emitInAppAndPersistNotification(
                            type = "MILESTONE",
                            title = "Sandbox Membership Activated!",
                            actorHandle = "famegram_sandbox",
                            message = outcome.message,
                            deepLinkDestination = "sandbox"
                        )
                    }
                    _snackbarEvents.tryEmit(outcome.message)
                }.onFailure { err ->
                    val raw = err.localizedMessage.orEmpty()
                    val friendly = when {
                        raw.contains("UNAVAILABLE", ignoreCase = true) ||
                            raw.contains("DEADLINE", ignoreCase = true) ||
                            raw.contains("network", ignoreCase = true) ->
                            "Could not reach the redemption server. Check your connection and try again."
                        raw.isNotBlank() -> raw
                        else -> "Invalid or expired access code. Please check the code and retry."
                    }
                    onError(friendly)
                }
            } finally {
                _isRedeemingCode.value = false
            }
        }
    }

    fun syncRedeemedEntitlements() {
        if (currentProfile() == null) return
        viewModelScope.launch {
            repository.syncRedeemedEntitlementsViaBackend()
                .onSuccess { msg -> _snackbarEvents.tryEmit(msg) }
                .onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not sync entitlements right now.")
                }
        }
    }

    fun redeemPremiumAccessCode(code: String, onError: (String) -> Unit) {
        redeemAccessCode(code, onError)
    }

    fun applyLocalPromoProUnlock(expiresAtEpochMs: Long, message: String) {
        _localPromoProExpiry.value = expiresAtEpochMs
        _premiumUnlockedEvent.value = true
        _snackbarEvents.tryEmit(message)
    }

    fun applyGuestMigrationFields(fields: Map<String, Any>) {
        if (fields.isEmpty()) return
        viewModelScope.launch {
            val res = repository.updateProfileCustomization(currentUserId, fields)
            if (res.isSuccess) {
                _snackbarEvents.tryEmit("Guest profile linked and synced to your Google account!")
            }
        }
    }

    // --- MULTI-PROFILE MANAGEMENT UNDER ONE AUTHENTICATED ACCOUNT (PHASE 5) ---

    private fun PlayerProfile.toProfileSlot(slotId: String, isPrimary: Boolean): CreatorProfileSlot =
        ProfileIsolationEngine.snapshotToSlot(
            profile = this,
            ownerUid = currentUserId,
            slotId = slotId,
            isPrimary = isPrimary
        )

    fun createCreatorProfile(
        displayName: String,
        username: String,
        bio: String,
        category: String,
        switchImmediately: Boolean = false
    ) {
        val current = currentProfile() ?: return
        val activeTier = QuotaAndLoyaltyEngine.resolveActiveTier(current)
        val existingSlots = creatorProfiles.value
        val effectiveCount = existingSlots.size.coerceAtLeast(1)
        if (!QuotaAndLoyaltyEngine.canCreateAdditionalProfile(effectiveCount, activeTier)) {
            val limit = QuotaAndLoyaltyEngine.maxProfilesForTier(activeTier)
            _snackbarEvents.tryEmit(
                "${activeTier.displayName} plan allows up to $limit profile(s). Upgrade to Basic (2), Pro (3), or Max (6) to add more."
            )
            return
        }
        val cleanHandle = username.trim().lowercase().replace(Regex("[^a-z0-9._]"), "").take(30)
        if (cleanHandle.length < 3) {
            _snackbarEvents.tryEmit("Username must be at least 3 valid characters.")
            return
        }
        if (existingSlots.any { it.username.equals(cleanHandle, ignoreCase = true) }) {
            _snackbarEvents.tryEmit("You already have a profile with @$cleanHandle.")
            return
        }
        viewModelScope.launch {
            val currentSlotId = ProfileIsolationEngine.normalizeProfileId(current.activeProfileId)
            if (existingSlots.none { it.id == currentSlotId }) {
                val outgoingPrimary = current.toProfileSlot(
                    currentSlotId,
                    isPrimary = currentSlotId == ProfileIsolationEngine.PRIMARY_PROFILE_ID
                )
                _pendingLocalProfileSlots.update { list ->
                    if (list.any { it.id == outgoingPrimary.id }) list else list + outgoingPrimary
                }
                repository.upsertCreatorProfileSlot(currentUserId, outgoingPrimary)
            }
            val nowMs = System.currentTimeMillis()
            val newId = "prof_$nowMs"
            val newSlot = ProfileIsolationEngine.createFreshProfileSlot(
                profileId = newId,
                ownerUid = currentUserId,
                username = cleanHandle,
                displayName = displayName,
                bio = bio,
                category = category,
                nowMs = nowMs
            )
            _pendingLocalProfileSlots.update { list ->
                (list.filterNot { it.id == newSlot.id } + newSlot)
            }
            repository.upsertCreatorProfileSlot(currentUserId, newSlot).onSuccess {
                if (switchImmediately) {
                    performProfileSwitch(current = current, target = newSlot)
                } else {
                    _snackbarEvents.tryEmit("Created profile @$cleanHandle! Tap Switch to enter it.")
                }
            }.onFailure { err ->
                _pendingLocalProfileSlots.update { list -> list.filterNot { it.id == newSlot.id } }
                Log.e(TAG, "createCreatorProfile failed", err)
                _snackbarEvents.tryEmit(err.localizedMessage?.take(120) ?: "Could not create profile. Please try again.")
            }
        }
    }

    fun createCelebrityProfile(persona: DirectoryPersona) {
        val current = currentProfile() ?: return
        val activeTier = QuotaAndLoyaltyEngine.resolveActiveTier(current)
        val existingSlots = creatorProfiles.value
        val eligibility = CelebrityStarModeEngine.evaluate(current, existingSlots)
        if (!eligibility.allowed) {
            _snackbarEvents.tryEmit(eligibility.statusSummary)
            return
        }
        val effectiveCount = existingSlots.size.coerceAtLeast(1)
        if (!QuotaAndLoyaltyEngine.canCreateAdditionalProfile(effectiveCount, activeTier)) {
            val limit = QuotaAndLoyaltyEngine.maxProfilesForTier(activeTier)
            _snackbarEvents.tryEmit("Profile slot limit reached ($limit on ${activeTier.displayName}). Upgrade or delete an unused profile first.")
            return
        }
        if (existingSlots.any {
                it.celebrityPersonaId == persona.id ||
                    it.username.equals(persona.handle, ignoreCase = true)
            }
        ) {
            _snackbarEvents.tryEmit("You already have @${persona.handle} in your profiles!")
            return
        }

        viewModelScope.launch {
            val currentSlotId = ProfileIsolationEngine.normalizeProfileId(current.activeProfileId)
            if (existingSlots.none { it.id == currentSlotId }) {
                repository.upsertCreatorProfileSlot(
                    currentUserId,
                    current.toProfileSlot(currentSlotId, isPrimary = currentSlotId == ProfileIsolationEngine.PRIMARY_PROFILE_ID)
                )
            }
            val nowMs = System.currentTimeMillis()
            val newId = "celeb_${persona.id.take(24)}_$nowMs".take(48)
            val trialStart = if (activeTier == SubscriptionTier.BASIC) {
                current.celebrityTrialStartedAtEpochMs.takeIf { it > 0L } ?: nowMs
            } else {
                0L
            }
            val newSlot = ProfileIsolationEngine.createCelebrityProfileSlot(
                profileId = newId,
                ownerUid = currentUserId,
                persona = persona,
                trialStartedAtEpochMs = trialStart,
                nowMs = nowMs
            )
            _pendingLocalProfileSlots.update { list -> (list.filterNot { it.id == newSlot.id } + newSlot) }
            repository.upsertCreatorProfileSlot(currentUserId, newSlot).onSuccess { createdId ->
                if (activeTier == SubscriptionTier.BASIC && current.celebrityTrialStartedAtEpochMs == 0L) {
                    repository.updateProfileCustomization(
                        currentUserId,
                        mapOf("celebrityTrialStartedAtEpochMs" to trialStart)
                    )
                }
                _snackbarEvents.tryEmit(
                    if (activeTier == SubscriptionTier.BASIC) {
                        "Started 48h Celebrity Star trial as ${persona.name}! Switching..."
                    } else {
                        "Created Celebrity Star @${persona.handle}! Switching..."
                    }
                )
                performProfileSwitch(current = current, target = newSlot.copy(id = createdId))
            }.onFailure { err ->
                _pendingLocalProfileSlots.update { list -> list.filterNot { it.id == newSlot.id } }
                Log.e(TAG, "createCelebrityProfile failed", err)
                _snackbarEvents.tryEmit(err.localizedMessage?.take(140) ?: "Could not create Celebrity Star profile.")
            }
        }
    }

    fun switchCreatorProfile(targetProfileId: String) {
        val current = _optimisticActiveProfile.value ?: currentProfile() ?: return
        val currentSlotId = ProfileIsolationEngine.normalizeProfileId(current.activeProfileId)
        val cleanTargetId = ProfileIsolationEngine.normalizeProfileId(targetProfileId)
        if (cleanTargetId == currentSlotId) return

        val immediateTarget = _recentProfileSnapshots.value[cleanTargetId]
            ?: creatorProfiles.value.firstOrNull { it.id == cleanTargetId }
            ?: _pendingLocalProfileSlots.value.firstOrNull { it.id == cleanTargetId }

        if (immediateTarget != null) {
            performProfileSwitch(current = current, target = immediateTarget)
            return
        }

        viewModelScope.launch {
            val fetchedTarget = repository.getCreatorProfileSlot(currentUserId, cleanTargetId)
            if (fetchedTarget == null) {
                _snackbarEvents.tryEmit("Profile slot is still syncing—please tap Switch again.")
                return@launch
            }
            val latestCurrent = _optimisticActiveProfile.value ?: currentProfile() ?: current
            if (ProfileIsolationEngine.normalizeProfileId(latestCurrent.activeProfileId) == cleanTargetId) {
                return@launch
            }
            performProfileSwitch(current = latestCurrent, target = fetchedTarget)
        }
    }

    private fun performProfileSwitch(
        current: PlayerProfile,
        target: CreatorProfileSlot,
        skipSaveOutgoing: Boolean = false
    ) {
        val gen = switchGeneration.incrementAndGet()
        switchProfileJob?.cancel()

        val currentSlotId = ProfileIsolationEngine.normalizeProfileId(current.activeProfileId)
        val safeTargetId = ProfileIsolationEngine.normalizeProfileId(target.id)
        val outgoingSlot = current.toProfileSlot(
            currentSlotId,
            isPrimary = currentSlotId == ProfileIsolationEngine.PRIMARY_PROFILE_ID
        )

        val safeTargetUsername = target.username.trim().lowercase()
            .replace(Regex("[^a-z0-9._]"), "")
            .take(30)
            .ifBlank { "creator" }
        val safeTargetDisplayName = target.displayName.trim().take(50).ifBlank { "Creator" }
        val safeTargetBio = target.bio.trim().take(200)
        val safeTargetCategory = target.category.trim().take(40).ifBlank { "Digital Creator" }
        val safeTargetWebsite = target.website.trim().take(120)
        val safeReputation = target.reputation.coerceIn(0L, 100_000L)
        val isMaxTier = ProfileFrameEntitlementManager.canUseMaxCustomizations(current)
        val resolvedEquippedFrame = ProfileFrameEntitlementManager.resolveEffectiveEquippedFrameId(
            current.copy(
                equippedProfileFrameId = target.equippedProfileFrameId,
                preferredProfileFrameId = target.preferredProfileFrameId
            )
        ).orEmpty().take(40)
        val safeFrameColor = if (isMaxTier) target.profileFrameColor.take(16) else ""
        val safeFrameSpeed = if (isMaxTier) target.profileFrameAnimationSpeed.coerceIn(0.5f, 1.5f) else 1.0f
        val safeFrameIntensity = if (isMaxTier) target.profileFrameAnimationIntensity.coerceIn(0.3f, 1.3f) else 1.0f
        val preservedTrialStart = maxOf(current.celebrityTrialStartedAtEpochMs, target.celebrityTrialStartedAtEpochMs).coerceAtLeast(0L)
        val safeFollowingCount = target.followingIds.size.toLong().coerceAtLeast(target.followingCount).coerceAtLeast(0L)
        val safeGrowthHistory = target.growthHistory.ifEmpty { listOf(target.followerCount.coerceAtLeast(0L)) }.takeLast(60)
        val sanitizedTarget = target.copy(
            id = safeTargetId,
            username = safeTargetUsername,
            displayName = safeTargetDisplayName,
            bio = safeTargetBio,
            website = safeTargetWebsite,
            category = safeTargetCategory,
            reputation = safeReputation,
            equippedProfileFrameId = resolvedEquippedFrame,
            profileFrameColor = safeFrameColor,
            profileFrameAnimationSpeed = safeFrameSpeed,
            profileFrameAnimationIntensity = safeFrameIntensity,
            followingCount = safeFollowingCount,
            growthHistory = safeGrowthHistory
        )

        // Snapshot target (and outgoing unless deleting it) so rapid round-trips never lose state
        _recentProfileSnapshots.update { map ->
            if (skipSaveOutgoing) {
                (map - currentSlotId) + (safeTargetId to sanitizedTarget)
            } else {
                map + (currentSlotId to outgoingSlot) + (safeTargetId to sanitizedTarget)
            }
        }
        _pendingLocalProfileSlots.update { list ->
            val base = list.filterNot { it.id == outgoingSlot.id || it.id == sanitizedTarget.id }
            if (skipSaveOutgoing) base + sanitizedTarget else base + outgoingSlot + sanitizedTarget
        }

        // Apply instant optimistic profile switch synchronously (0ms UI latency)
        repository.activeProfileIdHint = safeTargetId
        _optimisticActiveProfile.value = current.copy(
            activeProfileId = safeTargetId,
            username = safeTargetUsername,
            displayName = safeTargetDisplayName,
            bio = safeTargetBio,
            website = safeTargetWebsite,
            category = safeTargetCategory,
            avatarPreset = sanitizedTarget.avatarPreset.ifBlank { "preset_studio" },
            coverBannerPreset = sanitizedTarget.coverBannerPreset.ifBlank { "preset_travel" },
            profileTheme = sanitizedTarget.profileTheme.ifBlank { "SUNSET" },
            profileLayout = sanitizedTarget.profileLayout.ifBlank { "GRID" },
            privateAccount = sanitizedTarget.privateAccount,
            interests = sanitizedTarget.interests,
            contentPreferences = sanitizedTarget.contentPreferences,
            verifiedBadge = sanitizedTarget.verifiedBadge,
            creatorBadgeTier = sanitizedTarget.creatorBadgeTier.ifBlank { "NONE" },
            isCelebrityProfile = sanitizedTarget.isCelebrityProfile,
            celebrityPersonaId = sanitizedTarget.celebrityPersonaId,
            celebrityTrialStartedAtEpochMs = preservedTrialStart,
            equippedProfileFrameId = resolvedEquippedFrame,
            preferredProfileFrameId = sanitizedTarget.preferredProfileFrameId.take(40),
            profileFrameColor = safeFrameColor,
            profileFrameAnimationSpeed = safeFrameSpeed,
            profileFrameAnimationIntensity = safeFrameIntensity,
            profileFrameUpdatedAt = sanitizedTarget.profileFrameUpdatedAt.coerceAtLeast(0L),
            followerCount = sanitizedTarget.followerCount.coerceAtLeast(0L),
            purchasedFollowers = sanitizedTarget.purchasedFollowers.coerceAtLeast(0L),
            followingCount = safeFollowingCount,
            coins = sanitizedTarget.coins.coerceAtLeast(0L),
            reputation = safeReputation,
            totalLikes = sanitizedTarget.totalLikes.coerceAtLeast(0L),
            totalComments = sanitizedTarget.totalComments.coerceAtLeast(0L),
            totalShares = sanitizedTarget.totalShares.coerceAtLeast(0L),
            totalReach = sanitizedTarget.totalReach.coerceAtLeast(0L),
            totalReelViews = sanitizedTarget.totalReelViews.coerceAtLeast(0L),
            totalStoryViews = sanitizedTarget.totalStoryViews.coerceAtLeast(0L),
            totalCoinsEarned = sanitizedTarget.totalCoinsEarned.coerceAtLeast(0L),
            totalCoinsSpent = sanitizedTarget.totalCoinsSpent.coerceAtLeast(0L),
            dailyLoginStreak = sanitizedTarget.dailyLoginStreak.coerceAtLeast(0L),
            lastLoginDayKey = sanitizedTarget.lastLoginDayKey.take(32),
            followingIds = sanitizedTarget.followingIds,
            closeFriendsIds = sanitizedTarget.closeFriendsIds,
            savedDirectoryPostIds = sanitizedTarget.savedDirectoryPostIds,
            blockedAccountIds = sanitizedTarget.blockedAccountIds,
            restrictedAccountIds = sanitizedTarget.restrictedAccountIds,
            reportedContentIds = sanitizedTarget.reportedContentIds,
            notInterestedIds = sanitizedTarget.notInterestedIds,
            completedTaskIds = sanitizedTarget.completedTaskIds,
            unlockedMilestoneIds = sanitizedTarget.unlockedMilestoneIds,
            highlights = sanitizedTarget.highlights,
            growthHistory = safeGrowthHistory,
            joinedCommunityIds = sanitizedTarget.joinedCommunityIds,
            recentSearches = sanitizedTarget.recentSearches,
            bioCommunityId = sanitizedTarget.bioCommunityId,
            bioCommunityName = sanitizedTarget.bioCommunityName
        )

        activeAiJobs.values.forEach { it.cancel() }
        activeAiJobs.clear()
        _activeContactId.value = null
        _activeCommunityId.value = null
        _searchProfileResults.value = emptyList()
        _aiChatStatesByContact.value = emptyMap()
        _likedDirectoryPosts.value = emptySet()
        _savedDirectoryPosts.value = sanitizedTarget.savedDirectoryPostIds.toSet()
        _snackbarEvents.tryEmit("Switched to @$safeTargetUsername")

        switchProfileJob = viewModelScope.launch {
            try {
                // 1. Persist outgoing slot (unless deleting it) & ensure target slot exist in parallel without slow public index awaits
                coroutineScope {
                    val saveOutgoingDeferred = if (!skipSaveOutgoing) {
                        async {
                            repository.upsertCreatorProfileSlot(currentUserId, outgoingSlot, skipPublicIndexAwait = true)
                        }
                    } else {
                        null
                    }
                    val ensureTargetDeferred = async {
                        if (repository.getCreatorProfileSlot(currentUserId, safeTargetId) == null) {
                            repository.upsertCreatorProfileSlot(currentUserId, sanitizedTarget, skipPublicIndexAwait = true)
                        } else {
                            Result.success(safeTargetId)
                        }
                    }
                    val saveOutgoing = saveOutgoingDeferred?.await()
                    if (saveOutgoing != null && saveOutgoing.isFailure) {
                        Log.w(TAG, "Outgoing slot save warning during switch", saveOutgoing.exceptionOrNull())
                    }
                    val ensureTargetRes = ensureTargetDeferred.await()
                    if (ensureTargetRes.isFailure) {
                        throw ensureTargetRes.exceptionOrNull() ?: IllegalStateException("Could not prepare target profile slot.")
                    }
                }

                if (switchGeneration.get() != gen) return@launch

                // 2. Atomic update of active identity + isolated stats + frames
                val atomicFields = mapOf<String, Any>(
                    "activeProfileId" to safeTargetId,
                    "username" to safeTargetUsername,
                    "displayName" to safeTargetDisplayName,
                    "bio" to safeTargetBio,
                    "website" to safeTargetWebsite,
                    "category" to safeTargetCategory,
                    "avatarPreset" to sanitizedTarget.avatarPreset.ifBlank { "preset_studio" }.take(300),
                    "coverBannerPreset" to sanitizedTarget.coverBannerPreset.ifBlank { "preset_travel" }.take(300),
                    "profileTheme" to sanitizedTarget.profileTheme.ifBlank { "SUNSET" },
                    "profileLayout" to sanitizedTarget.profileLayout.ifBlank { "GRID" },
                    "privateAccount" to sanitizedTarget.privateAccount,
                    "interests" to sanitizedTarget.interests.take(15),
                    "contentPreferences" to sanitizedTarget.contentPreferences.take(10),
                    "verifiedBadge" to sanitizedTarget.verifiedBadge,
                    "creatorBadgeTier" to sanitizedTarget.creatorBadgeTier.ifBlank { "NONE" },
                    "isCelebrityProfile" to sanitizedTarget.isCelebrityProfile,
                    "celebrityPersonaId" to sanitizedTarget.celebrityPersonaId.take(80),
                    "celebrityTrialStartedAtEpochMs" to preservedTrialStart,
                    "equippedProfileFrameId" to resolvedEquippedFrame,
                    "preferredProfileFrameId" to sanitizedTarget.preferredProfileFrameId.take(40),
                    "profileFrameColor" to safeFrameColor,
                    "profileFrameAnimationSpeed" to safeFrameSpeed,
                    "profileFrameAnimationIntensity" to safeFrameIntensity,
                    "profileFrameUpdatedAt" to sanitizedTarget.profileFrameUpdatedAt.coerceAtLeast(0L),
                    "followerCount" to sanitizedTarget.followerCount.coerceAtLeast(0L),
                    "purchasedFollowers" to sanitizedTarget.purchasedFollowers.coerceAtLeast(0L),
                    "followingCount" to safeFollowingCount,
                    "coins" to sanitizedTarget.coins.coerceAtLeast(0L),
                    "reputation" to safeReputation,
                    "totalLikes" to sanitizedTarget.totalLikes.coerceAtLeast(0L),
                    "totalComments" to sanitizedTarget.totalComments.coerceAtLeast(0L),
                    "totalShares" to sanitizedTarget.totalShares.coerceAtLeast(0L),
                    "totalReach" to sanitizedTarget.totalReach.coerceAtLeast(0L),
                    "totalReelViews" to sanitizedTarget.totalReelViews.coerceAtLeast(0L),
                    "totalStoryViews" to sanitizedTarget.totalStoryViews.coerceAtLeast(0L),
                    "totalCoinsEarned" to sanitizedTarget.totalCoinsEarned.coerceAtLeast(0L),
                    "totalCoinsSpent" to sanitizedTarget.totalCoinsSpent.coerceAtLeast(0L),
                    "dailyLoginStreak" to sanitizedTarget.dailyLoginStreak.coerceAtLeast(0L),
                    "lastLoginDayKey" to sanitizedTarget.lastLoginDayKey.take(32),
                    "followingIds" to sanitizedTarget.followingIds.take(200),
                    "closeFriendsIds" to sanitizedTarget.closeFriendsIds.take(100),
                    "savedDirectoryPostIds" to sanitizedTarget.savedDirectoryPostIds.take(200),
                    "blockedAccountIds" to sanitizedTarget.blockedAccountIds.take(200),
                    "restrictedAccountIds" to sanitizedTarget.restrictedAccountIds.take(200),
                    "reportedContentIds" to sanitizedTarget.reportedContentIds.take(200),
                    "notInterestedIds" to sanitizedTarget.notInterestedIds.take(200),
                    "completedTaskIds" to sanitizedTarget.completedTaskIds.take(100),
                    "unlockedMilestoneIds" to sanitizedTarget.unlockedMilestoneIds.take(100),
                    "highlights" to sanitizedTarget.highlights.take(50),
                    "growthHistory" to safeGrowthHistory,
                    "joinedCommunityIds" to sanitizedTarget.joinedCommunityIds.take(100),
                    "recentSearches" to sanitizedTarget.recentSearches.take(30),
                    "bioCommunityId" to sanitizedTarget.bioCommunityId.take(120),
                    "bioCommunityName" to sanitizedTarget.bioCommunityName.take(80)
                )
                val switchRes = repository.updateProfileCustomization(
                    userId = currentUserId,
                    fields = atomicFields
                )
                if (switchGeneration.get() != gen) return@launch
                if (switchRes.isSuccess) {
                    viewModelScope.launch {
                        repository.syncPublicProfileIndex(currentUserId, sanitizedTarget)
                    }
                    // Keep _optimisticActiveProfile until the Firestore snapshot stream naturally
                    // emits activeProfileId == safeTargetId (prevents flash-back to previous account).
                } else {
                    val errMsg = switchRes.exceptionOrNull()?.localizedMessage?.take(120)
                    _snackbarEvents.tryEmit(errMsg ?: "Could not sync switched profile to cloud.")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (switchGeneration.get() == gen) {
                    Log.w(TAG, "Background profile sync failed", e)
                    _snackbarEvents.tryEmit(e.localizedMessage?.take(120) ?: "Profile sync delayed—still active locally.")
                }
            }
        }
    }

    fun deleteSingleCreatorProfile(profileId: String, confirmUsername: String = "") {
        val current = currentProfile() ?: return
        val slots = creatorProfiles.value
        if (slots.size <= 1) {
            val msg = "You have only 1 profile. Use Delete Entire Account to erase your FameGram account."
            _identityDeletionState.value = com.example.engine.IdentityDeletionCoordinator.IdentityDeletionUiState(
                status = com.example.engine.IdentityDeletionCoordinator.IdentityActionStatus.ERROR,
                errorMessage = msg
            )
            _snackbarEvents.tryEmit(msg)
            return
        }
        val targetSlot = slots.firstOrNull { it.id == profileId }
        if (confirmUsername.isNotBlank() && targetSlot != null &&
            !com.example.engine.IdentityDeletionCoordinator.isExplicitConfirmationValid(confirmUsername, targetSlot.username)
        ) {
            val msg = "Confirmation username did not match @${targetSlot.username}."
            _identityDeletionState.value = com.example.engine.IdentityDeletionCoordinator.IdentityDeletionUiState(
                status = com.example.engine.IdentityDeletionCoordinator.IdentityActionStatus.ERROR,
                errorMessage = msg
            )
            _snackbarEvents.tryEmit(msg)
            return
        }
        viewModelScope.launch {
            val cleanDeleteId = ProfileIsolationEngine.normalizeProfileId(profileId)
            val currentSlotId = ProfileIsolationEngine.normalizeProfileId(current.activeProfileId)
            // Cancel any in-flight profile switch so its outgoing-slot write cannot resurrect the deleted profile
            switchGeneration.incrementAndGet()
            switchProfileJob?.cancel()
            switchProfileJob = null

            // Purge deleted profile from in-memory caches immediately
            _recentProfileSnapshots.update { it - cleanDeleteId }
            _pendingLocalProfileSlots.update { list -> list.filterNot { it.id == cleanDeleteId } }

            if (cleanDeleteId == currentSlotId) {
                val fallback = slots.firstOrNull { ProfileIsolationEngine.normalizeProfileId(it.id) != cleanDeleteId } ?: return@launch
                _identityDeletionState.value = com.example.engine.IdentityDeletionCoordinator.IdentityDeletionUiState(
                    status = com.example.engine.IdentityDeletionCoordinator.IdentityActionStatus.SWITCHING_BEFORE_DELETE,
                    message = "Switching active identity to @${fallback.username}..."
                )
                performProfileSwitch(current = current, target = fallback, skipSaveOutgoing = true)
                switchProfileJob?.join()
            }
            _identityDeletionState.value = com.example.engine.IdentityDeletionCoordinator.IdentityDeletionUiState(
                status = com.example.engine.IdentityDeletionCoordinator.IdentityActionStatus.DELETING_CLOUD_DATA,
                message = "Permanently deleting identity data..."
            )
            repository.deleteCreatorProfileSlot(currentUserId, cleanDeleteId).onSuccess {
                _recentProfileSnapshots.update { it - cleanDeleteId }
                _pendingLocalProfileSlots.update { list -> list.filterNot { it.id == cleanDeleteId } }
                _locallyHiddenProfileIds.value = _locallyHiddenProfileIds.value - cleanDeleteId - profileId
                _identityDeletionState.value = com.example.engine.IdentityDeletionCoordinator.IdentityActionStatus.COMPLETED.let { status ->
                    com.example.engine.IdentityDeletionCoordinator.IdentityDeletionUiState(
                        status = status,
                        message = "Creator identity permanently deleted."
                    )
                }
                _snackbarEvents.tryEmit("Profile deleted. Your FameGram account and subscription remain active.")
            }.onFailure { err ->
                val msg = err.localizedMessage?.take(140) ?: "Could not delete profile."
                _identityDeletionState.value = com.example.engine.IdentityDeletionCoordinator.IdentityDeletionUiState(
                    status = com.example.engine.IdentityDeletionCoordinator.IdentityActionStatus.ERROR,
                    errorMessage = msg
                )
                _snackbarEvents.tryEmit(msg)
            }
        }
    }

    fun dismissAccountDeletionError() {
        if (_accountDeletionState.value.status == com.example.model.AccountDeletionStatus.FAILED_REQUIRES_RETRY) {
            _accountDeletionState.value = com.example.model.AccountDeletionUiState()
        }
    }

    suspend fun createPreDeletionBackup(
        context: android.content.Context,
        themeModeId: String = "EDITORIAL_WHITE"
    ): Result<String> {
        val profile = currentProfile() ?: return Result.failure(IllegalStateException("Profile not loaded"))
        _accountDeletionState.value = com.example.model.AccountDeletionUiState(
            status = com.example.model.AccountDeletionStatus.BACKUP_PENDING,
            progressFraction = 0.2f,
            statusMessage = "Creating backup before deletion...",
            backupRequested = true
        )
        repository.writeAccountDeletionRequestStatus(
            userId = currentUserId,
            status = com.example.model.AccountDeletionStatus.BACKUP_PENDING,
            backupCreated = false
        )
        val nowMs = System.currentTimeMillis()
        val email = userEmail.ifBlank { profile.username }
        val snapshot = com.example.data.PersistentBackupManager.FameGramBackupSnapshot(
            savedAtEpochMs = nowMs,
            emailHash = com.example.data.PersistentBackupManager.hashEmail(email),
            linkedEmail = userEmail,
            firebaseUid = currentUserId,
            activeProfileId = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId),
            themeMode = themeModeId.ifBlank { "EDITORIAL_WHITE" },
            primaryProfile = profile,
            creatorProfiles = creatorProfiles.value,
            posts = posts.value,
            stories = stories.value,
            communities = communities.value.filter { it.ownerUserId == currentUserId },
            promotions = promotions.value
        )
        val localRes = com.example.data.PersistentBackupManager.writeBackupToPhoneStorage(context, snapshot)
        return if (localRes.isSuccess) {
            val savedPath = localRes.getOrNull().orEmpty().ifBlank { "Documents/FameGram" }
            _lastBackupEpochMs.value = nowMs
            _accountDeletionState.value = com.example.model.AccountDeletionUiState(
                status = com.example.model.AccountDeletionStatus.REQUESTED,
                progressFraction = 0.35f,
                backupRequested = true,
                backupFilePath = savedPath,
                statusMessage = "Backup saved safely to $savedPath"
            )
            Result.success(savedPath)
        } else {
            val errMsg = localRes.exceptionOrNull()?.message ?: "Could not save local backup file."
            _accountDeletionState.value = com.example.model.AccountDeletionUiState(
                status = com.example.model.AccountDeletionStatus.FAILED_REQUIRES_RETRY,
                lastError = errMsg,
                canRetry = true
            )
            Result.failure(localRes.exceptionOrNull() ?: IllegalStateException(errMsg))
        }
    }

    fun deleteAccountAndData(
        localFilesDir: File? = null,
        backupCreated: Boolean = false,
        onDeleted: () -> Unit
    ) {
        if (_isDeletingAccount.value) return
        val guard = com.example.engine.AccountLifecycleCoordinator.canSelfDeleteAccount(
            profile = currentProfile()
        )
        if (guard is com.example.engine.AccountLifecycleCoordinator.GuardResult.Blocked) {
            _accountDeletionState.value = com.example.model.AccountDeletionUiState(
                status = com.example.model.AccountDeletionStatus.FAILED_REQUIRES_RETRY,
                lastError = guard.message,
                canRetry = false
            )
            _snackbarEvents.tryEmit(guard.message)
            return
        }
        viewModelScope.launch {
            _isDeletingAccount.value = true
            try {
                // Immediate UI responsiveness + state lock so user cannot trigger duplicate actions
                _accountDeletionState.value = com.example.model.AccountDeletionUiState(
                    status = com.example.model.AccountDeletionStatus.DELETION_PENDING,
                    progressFraction = 0.25f,
                    backupRequested = backupCreated,
                    statusMessage = "Your account deletion is being processed."
                )
                repository.writeAccountDeletionRequestStatus(
                    userId = currentUserId,
                    status = com.example.model.AccountDeletionStatus.DELETION_PENDING,
                    backupCreated = backupCreated
                )

                activeAiJobs.values.forEach { it.cancel() }
                activeAiJobs.clear()
                _aiChatStatesByContact.value = emptyMap()
                _localOnboardingOverride.value = null

                // Check active subscription strictly for transparent Google Play Billing notice
                val activePlanLabel = repository.getActiveSubscriptionNoticeBeforeDelete(currentUserId)

                // Step 1: Complete cloud data cleanup (all subcollections, public profiles, communities, archive, admin state)
                val dataRes = repository.deleteAllUserData(
                    userId = currentUserId,
                    userEmail = userEmail
                ) { stage ->
                    _accountDeletionState.value = _accountDeletionState.value.copy(
                        status = stage,
                        progressFraction = 0.55f,
                        statusMessage = when (stage) {
                            com.example.model.AccountDeletionStatus.CLEANING_DATA -> "Removing account data & profiles..."
                            com.example.model.AccountDeletionStatus.CLEANING_MEDIA -> "Cleaning uploaded media..."
                            else -> "Your account deletion is being processed."
                        }
                    )
                }
                if (dataRes.isFailure) {
                    val err = com.example.core.UserFacingErrorMapper.messageFor(dataRes.exceptionOrNull())
                    repository.writeAccountDeletionRequestStatus(
                        userId = currentUserId,
                        status = com.example.model.AccountDeletionStatus.FAILED_REQUIRES_RETRY,
                        backupCreated = backupCreated,
                        errorMessage = err
                    )
                    _accountDeletionState.value = com.example.model.AccountDeletionUiState(
                        status = com.example.model.AccountDeletionStatus.FAILED_REQUIRES_RETRY,
                        backupRequested = backupCreated,
                        lastError = err,
                        canRetry = true
                    )
                    _snackbarEvents.tryEmit(err)
                    return@launch
                }

                // Step 2: Clean local app-private media, voice notes & captured clips
                _accountDeletionState.value = _accountDeletionState.value.copy(
                    status = com.example.model.AccountDeletionStatus.CLEANING_MEDIA,
                    progressFraction = 0.78f,
                    statusMessage = "Removing local media files..."
                )
                if (localFilesDir != null) {
                    listOf("creator_media", "voice_notes", "captured_media").forEach { dirName ->
                        runCatching { File(localFilesDir, dirName).deleteRecursively() }
                    }
                }

                // Step 3: Remove Firebase Auth account (reauthentication performed prior to this call)
                _accountDeletionState.value = _accountDeletionState.value.copy(
                    status = com.example.model.AccountDeletionStatus.AUTHENTICATION_REMOVAL,
                    progressFraction = 0.92f,
                    statusMessage = "Closing authentication account..."
                )
                try {
                    Firebase.auth.currentUser?.delete()?.await()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Auth delete requires recent login; cloud account already erased.", e)
                }

                // Clear in-memory caches so deleted identities never linger in UI state
                _optimisticActiveProfile.value = null
                _recentProfileSnapshots.value = emptyMap()
                _pendingLocalProfileSlots.value = emptyList()
                _optimisticPostCollabStatus.value = emptyMap()
                _optimisticStoryCollabStatus.value = emptyMap()

                _accountDeletionState.value = com.example.model.AccountDeletionUiState(
                    status = com.example.model.AccountDeletionStatus.COMPLETED,
                    progressFraction = 1f,
                    backupRequested = backupCreated,
                    activeSubscriptionNotice = activePlanLabel,
                    statusMessage = "Account permanently deleted."
                )

                val toastMsg = if (activePlanLabel != null) {
                    "Account deleted. Manage or cancel $activePlanLabel in Google Play Subscriptions."
                } else {
                    "Account deleted permanently."
                }
                _snackbarEvents.tryEmit(toastMsg)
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

    fun negotiateSponsorshipDeal(deal: BrandSponsorship) {
        if (deal.status != "OFFERED") return
        val profile = currentProfile() ?: return
        val engPct = if (profile.followerCount <= 0L) 2.5 else {
            (((profile.totalLikes + profile.totalComments).toDouble() / profile.followerCount.toDouble()) * 100.0)
                .coerceIn(1.0, 20.0)
        }
        val result = com.example.engine.ViralGameplayEngine.negotiateSponsorshipDeal(deal, engPct)
        viewModelScope.launch {
            if (result.accepted) {
                repository.updateSponsorshipRewardAndStatus(currentUserId, deal.id, result.newRewardCoins, "ACTIVE")
            }
            _snackbarEvents.tryEmit(result.message)
        }
    }

    private val _activeCloutWar = MutableStateFlow<com.example.engine.ViralGameplayEngine.CloutWarEvent?>(null)
    val activeCloutWar: StateFlow<com.example.engine.ViralGameplayEngine.CloutWarEvent?> = _activeCloutWar.asStateFlow()

    fun triggerCloutWar() {
        val profile = currentProfile() ?: return
        _activeCloutWar.value = com.example.engine.ViralGameplayEngine.generateCloutWarEvent(profile)
    }

    fun resolveCloutWar(choice: com.example.engine.ViralGameplayEngine.CloutWarChoice) {
        val event = _activeCloutWar.value ?: return
        val profile = currentProfile() ?: return
        val outcome = com.example.engine.ViralGameplayEngine.resolveCloutWarChoice(event, choice, profile.followerCount)
        _activeCloutWar.value = null
        viewModelScope.launch {
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "followerCount" to FieldValue.increment(outcome.followerDelta),
                    "coins" to FieldValue.increment(outcome.coinsDelta)
                )
            )
            _snackbarEvents.tryEmit("${outcome.headline} (+${formatCompactCount(outcome.followerDelta)} followers, +${outcome.coinsDelta} coins)")
        }
    }

    fun flexMilestonePlaque(plaqueTitle: String) {
        val profile = currentProfile() ?: return
        val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
        val nowMs = System.currentTimeMillis()
        viewModelScope.launch {
            val post = CreatorPost(
                userId = currentUserId,
                profileId = activePid,
                mediaType = "PHOTO",
                mediaKey = profile.avatarPreset.ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY },
                caption = "Unlocked the $plaqueTitle Creator Plaque on FameGram! Thank you to all ${formatCompactCount(profile.followerCount)} followers!",
                hashtags = listOf("#FameGramMilestone", "#CreatorTrophy"),
                targetViews = (profile.followerCount * 0.25).toLong().coerceAtLeast(150L),
                targetLikes = (profile.followerCount * 0.03).toLong().coerceAtLeast(18L),
                status = "PUBLISHED",
                publishedEpochMs = nowMs,
                lastSimulatedEpochMs = nowMs
            )
            repository.createPost(currentUserId, post).onSuccess {
                _snackbarEvents.tryEmit("Shared $plaqueTitle Trophy Flex Post!")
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

    private val _isGeneratingSandboxFollowers = MutableStateFlow(false)
    val isGeneratingSandboxFollowers: StateFlow<Boolean> = _isGeneratingSandboxFollowers.asStateFlow()

    fun purchaseSandboxFollowers(requestedFollowers: Long) {
        if (_isGeneratingSandboxFollowers.value) return
        val profile = currentProfile() ?: return
        val nowMs = System.currentTimeMillis()
        when (val validation = SandboxQuotaEngine.validateGenerationRequest(profile, requestedFollowers, nowMs)) {
            is SandboxQuotaEngine.ValidationResult.Invalid -> {
                _snackbarEvents.tryEmit(validation.message)
                return
            }
            is SandboxQuotaEngine.ValidationResult.Valid -> {
                viewModelScope.launch {
                    _isGeneratingSandboxFollowers.value = true
                    try {
                        val amount = validation.amount
                        val newFollowerCount = (profile.followerCount + amount)
                            .coerceAtMost(SandboxQuotaEngine.MAX_SAFE_TOTAL_FOLLOWERS)
                        val newPurchasedTotal = (profile.purchasedFollowers + amount)
                            .coerceAtMost(SandboxQuotaEngine.MAX_SAFE_TOTAL_FOLLOWERS)
                        // Sandbox active -> unlimited simulated coins; normal wallet balance is NEVER corrupted
                        val preservedCoins = profile.coins

                        val batchSize = amount.coerceAtMost(24L).toInt()
                        val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
                        val generatedUsers = FollowerSimulationEngine.generateSimulatedFollowers(
                            ownerUserId = currentUserId,
                            count = batchSize,
                            source = "SANDBOX"
                        ).map { it.copy(profileId = activePid) }

                        val saveRes = repository.updateGameplayStats(
                            userId = currentUserId,
                            fields = mapOf(
                                "followerCount" to newFollowerCount,
                                "purchasedFollowers" to newPurchasedTotal,
                                "sandboxQuotaDayKey" to validation.nextDayKey,
                                "sandboxAttemptsUsedToday" to validation.nextAttemptsUsedToday,
                                "sandboxFollowersTodayCount" to validation.nextFollowersTodayCount,
                                "sandboxGeneratedFollowersTotal" to validation.nextTotalSandboxFollowers,
                                "creatorBadgeTier" to MilestoneAndTaskCatalog.badgeTierFor(newFollowerCount),
                                "growthHistory" to (profile.growthHistory + newFollowerCount).takeLast(30)
                            )
                        )
                        if (saveRes.isFailure) {
                            // Failed attempts must NEVER consume quota or show false success
                            _snackbarEvents.tryEmit("Could not save generated followers right now. Your daily quota was not used.")
                            return@launch
                        }

                        runCatching { repository.addSimulatedFollowersBatch(currentUserId, generatedUsers) }
                        runCatching {
                            repository.addTransaction(
                                userId = currentUserId,
                                title = "Sandbox Follower Generator (+${formatCompactCount(amount)})",
                                category = "SANDBOX",
                                amount = 0L,
                                balanceAfter = preservedCoins
                            )
                        }

                        val sampleName = generatedUsers.firstOrNull()?.username ?: "arjun.creates"
                        runCatching {
                            repository.addNotification(
                                userId = currentUserId,
                                type = "FOLLOW",
                                actorHandle = sampleName,
                                message = "and ${formatCompactCount((amount - 1L).coerceAtLeast(0L))} simulated Sandbox followers joined!"
                            )
                        }
                        emitActivityCapsule(
                            title = "+${formatCompactCount(amount)} Sandbox followers",
                            subtitle = "Simulated audience updated",
                            category = ActivityCapsuleCategory.FOLLOWERS
                        )
                        _snackbarEvents.tryEmit("+${formatCompactCount(amount)} simulated Sandbox followers added!")
                    } finally {
                        _isGeneratingSandboxFollowers.value = false
                    }
                }
            }
        }
    }

    // --- PROMOTE POSTS & REELS (PHASE 2: OWNER-ONLY, ORGANIC DISCOVERY BOOST) ---

    fun launchPromotion(
        post: CreatorPost,
        plan: PromotionPlan,
        customCostOverride: Long? = null,
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val profile = currentProfile() ?: return
        if (_isLaunchingPromotion.value) return
        val hasUnlimitedSandboxCoins = EntitlementResolver.hasActiveSandbox(profile)
        val rawCost = customCostOverride?.coerceAtLeast(1L) ?: plan.defaultCoins
        val effectiveCost = if (hasUnlimitedSandboxCoins) 0L else rawCost
        if (post.userId.isNotBlank() && post.userId != currentUserId) {
            val msg = "You can only promote your own posts or reels."
            _snackbarEvents.tryEmit(msg)
            onComplete(false, msg)
            return
        }
        val validationError = PromotionAndWalletEngine.validatePromotionLaunch(
            ownerUserId = currentUserId,
            contentOwnerUserId = post.userId.ifBlank { currentUserId },
            contentId = post.id,
            plan = plan,
            costCoins = effectiveCost,
            currentCoins = profile.coins,
            existingCampaigns = promotions.value,
            hasActiveSandbox = hasUnlimitedSandboxCoins
        )
        if (validationError != null) {
            _snackbarEvents.tryEmit(validationError)
            onComplete(false, validationError)
            return
        }
        viewModelScope.launch {
            _isLaunchingPromotion.value = true
            try {
                val nowMs = System.currentTimeMillis()
                val preview = PromotionAndWalletEngine.buildPreview(
                    post = post,
                    plan = plan,
                    followerCount = profile.followerCount,
                    customCost = rawCost,
                    hasActiveSandbox = hasUnlimitedSandboxCoins
                )
                val idempotencyKey = PromotionAndWalletEngine.generateIdempotencyKey(
                    userId = currentUserId,
                    contentId = post.id,
                    plan = plan,
                    nowMs = nowMs
                )
                val campaign = PromotionCampaign(
                    userId = currentUserId,
                    profileId = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId),
                    contentId = post.id,
                    contentType = post.mediaType.ifBlank { "PHOTO" },
                    contentCaption = post.caption.take(120),
                    contentMediaKey = post.mediaKey.ifBlank { "preset_lifestyle" },
                    planId = plan.id,
                    coinsSpent = effectiveCost,
                    durationHours = plan.durationHours,
                    discoveryMultiplier = plan.discoveryMultiplier,
                    estimatedReachMin = preview.estimatedReachMin,
                    estimatedReachMax = preview.estimatedReachMax,
                    status = "ACTIVE",
                    idempotencyKey = idempotencyKey,
                    startedAtEpochMs = nowMs,
                    endsAtEpochMs = nowMs + plan.durationHours * 3_600_000L,
                    lastTickEpochMs = nowMs
                )
                val res = repository.launchPromotionAtomic(currentUserId, campaign)
                res.onSuccess {
                    emitInAppAndPersistNotification(
                        type = "PROMOTION",
                        title = "${plan.label} Active (${plan.durationHours}h)",
                        actorHandle = "famegram",
                        message = "Your ${post.mediaType.lowercase()} is now receiving boosted discovery exposure for ${plan.durationHours}h.",
                        relatedPostId = post.id,
                        deepLinkDestination = "wallet"
                    )
                    val costSummary = if (hasUnlimitedSandboxCoins) "Sandbox Unlimited Coins" else "-$effectiveCost coins"
                    val msg = "${plan.label} started ($costSummary). Organic reach will build over ${plan.durationHours}h."
                    _snackbarEvents.tryEmit(msg)
                    onComplete(true, msg)
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Could not launch promotion right now."
                    _snackbarEvents.tryEmit(msg)
                    onComplete(false, msg)
                }
            } finally {
                _isLaunchingPromotion.value = false
            }
        }
    }

    /**
     * Cross-promotes another owned CreatorProfileSlot using the active profile's Coins or Sandbox.
     * Followers and reach accrue organically onto the target sibling slot over the campaign window.
     */
    fun launchProfilePromotion(
        targetSlot: CreatorProfileSlot,
        plan: PromotionPlan,
        customCostOverride: Long? = null,
        onComplete: (Boolean, String) -> Unit = { _, _ -> }
    ) {
        val profile = currentProfile() ?: return
        if (_isLaunchingPromotion.value) return
        val activeSlotId = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
        val hasUnlimitedSandboxCoins = EntitlementResolver.hasActiveSandbox(profile)
        val rawCost = customCostOverride?.coerceAtLeast(1L) ?: plan.defaultCoins
        val effectiveCost = if (hasUnlimitedSandboxCoins) 0L else rawCost

        val validationError = PromotionAndWalletEngine.validateProfilePromotionLaunch(
            activeProfileId = activeSlotId,
            targetSlot = targetSlot,
            plan = plan,
            costCoins = effectiveCost,
            currentCoins = profile.coins,
            existingCampaigns = promotions.value,
            hasActiveSandbox = hasUnlimitedSandboxCoins
        )
        if (validationError != null) {
            _snackbarEvents.tryEmit(validationError)
            onComplete(false, validationError)
            return
        }

        viewModelScope.launch {
            _isLaunchingPromotion.value = true
            try {
                val nowMs = System.currentTimeMillis()
                val preview = PromotionAndWalletEngine.buildProfilePromotionPreview(
                    targetSlot = targetSlot,
                    plan = plan,
                    activeProfile = profile
                )
                val idempotencyKey = PromotionAndWalletEngine.generateIdempotencyKey(
                    userId = currentUserId,
                    contentId = targetSlot.id,
                    plan = plan,
                    nowMs = nowMs
                )
                val campaign = PromotionCampaign(
                    userId = currentUserId,
                    profileId = activeSlotId,
                    contentId = targetSlot.id,
                    contentType = "PROFILE",
                    promoType = PromotionAndWalletEngine.PROMO_TYPE_PROFILE,
                    promoChannel = "AD",
                    contentCaption = "Cross-promoting @${targetSlot.username} (${targetSlot.displayName})".take(120),
                    contentMediaKey = targetSlot.avatarPreset.ifBlank { "preset_studio" },
                    planId = plan.id,
                    planName = plan.title,
                    coinsSpent = effectiveCost,
                    durationHours = plan.durationHours,
                    discoveryMultiplier = plan.discoveryMultiplier,
                    estimatedReachMin = preview.estimatedReachMin,
                    estimatedReachMax = preview.estimatedReachMax,
                    status = "ACTIVE",
                    idempotencyKey = idempotencyKey,
                    startedAtEpochMs = nowMs,
                    endsAtEpochMs = nowMs + plan.durationHours * 3_600_000L,
                    lastTickEpochMs = nowMs
                )
                repository.launchPromotionAtomic(currentUserId, campaign).onSuccess {
                    emitInAppAndPersistNotification(
                        type = "PROMOTION",
                        title = "Promoting @${targetSlot.username}",
                        actorHandle = profile.username,
                        message = "Your ${plan.label} cross-promotion for @${targetSlot.username} is live for ${plan.durationHours}h!",
                        relatedProfileId = activeSlotId,
                        deepLinkDestination = "wallet"
                    )
                    val costSummary = if (hasUnlimitedSandboxCoins) "Sandbox Unlimited Coins" else "-$effectiveCost coins"
                    val msg = "Cross-promoting @${targetSlot.username} ($costSummary) for ${plan.durationHours}h!"
                    _snackbarEvents.tryEmit(msg)
                    onComplete(true, msg)
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Could not launch cross-profile promotion."
                    _snackbarEvents.tryEmit(msg)
                    onComplete(false, msg)
                }
            } finally {
                _isLaunchingPromotion.value = false
            }
        }
    }

    fun boostPostFromCommentEngagement(post: CreatorPost, action: String) {
        if (post.id.isBlank()) return
        val likesBump = if (action == "PIN") 3L else 2L
        val viewsBump = if (action == "PIN") 8L else 5L
        viewModelScope.launch {
            repository.updatePostInteraction(
                userId = currentUserId,
                postId = post.id,
                updates = mapOf(
                    "likesCount" to FieldValue.increment(likesBump),
                    "viewsCount" to FieldValue.increment(viewsBump)
                )
            )
            repository.updateGameplayStats(
                userId = currentUserId,
                fields = mapOf(
                    "totalLikes" to FieldValue.increment(likesBump),
                    "totalReach" to FieldValue.increment(viewsBump)
                )
            )
            _snackbarEvents.tryEmit(
                if (action == "PIN") "Comment pinned! Audience engagement boosted (+$likesBump likes)."
                else "Liked fan comment! Creator interaction boosted engagement."
            )
        }
    }

    private val bioCarryOverByProfile = mutableMapOf<String, Double>()

    private suspend fun tickBioLinkCommunityConversion(
        profile: PlayerProfile,
        newViewsDelta: Long,
        elapsedSimulatedMs: Long,
        nowMs: Long
    ) {
        val bioCommId = profile.bioCommunityId.trim()
        val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
        if (bioCommId.isBlank()) {
            bioCarryOverByProfile.remove(activePid)
            return
        }
        val repo = communityRepository ?: return
        val targetCommunity = communities.value.firstOrNull { it.id == bioCommId }
            ?: repo.getCommunityById(bioCommId)
            ?: return
        // Derive realistic simulated profile visits from fresh content reach + organic follower visits
        val contentDrivenVisits = (newViewsDelta * 0.065).toLong()
        val passiveHourlyRate = (profile.followerCount * 0.004).toLong().coerceAtMost(2_500L)
        val passiveVisits = ((passiveHourlyRate * elapsedSimulatedMs.coerceAtLeast(0L)) / WorldClockEngine.ONE_HOUR_MS)
            .coerceAtMost(8_000L)
        val totalProfileVisits = (contentDrivenVisits + passiveVisits).coerceAtLeast(0L)
        if (totalProfileVisits <= 0L) return

        val prevCarry = bioCarryOverByProfile[activePid] ?: 0.0
        val bioDelta = SmartAudienceConversionEngine.computeBioLinkConversionTick(
            profileVisitsDelta = totalProfileVisits,
            creatorCategory = profile.category,
            bioCommunity = targetCommunity,
            previousCarryOver = prevCarry
        )
        bioCarryOverByProfile[activePid] = bioDelta.nextCarryOver
        if (bioDelta.joinsDelta > 0L) {
            val syncKey = "bio_${activePid}_${bioCommId.take(16)}_${nowMs / 15_000L}"
            repo.applyCommunityGrowthAtomic(
                communityId = bioCommId,
                joinedDelta = bioDelta.joinsDelta,
                lostDelta = 0L,
                source = "BIO",
                syncKey = syncKey,
                nowEpochMs = nowMs
            )
        }
    }

    /**
     * FameGram 5.0 Living Community Tick:
     * Fixes the critical Community Inactivity Bug by advancing post engagement (likes, reactions,
     * bounded contextual comments, shares, saves, event participants), polls, community health/loyalty,
     * online/daily active cohorts, contextual chat bursts, and member discussion posts across
     * ALL owned/joined communities (not just the currently open screen).
     */
    private suspend fun tickLivingCommunities(profile: PlayerProfile, nowMs: Long) {
        val repo = communityRepository ?: return
        val activeId = _activeCommunityId.value?.takeIf { it.isNotBlank() }
        val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)

        val candidates = buildList {
            if (activeId != null) {
                val activeComm = communities.value.firstOrNull { it.id == activeId }
                    ?: _fetchedActiveCommunity.value?.takeIf { it.id == activeId }
                if (activeComm != null) add(activeComm)
            }
            communities.value
                .filter { !it.isSimulatedSeed }
                .filter { comm ->
                    comm.ownerUid == currentUserId ||
                        CommunityDiscoveryEngine.isProfileMember(comm, profile) ||
                        (comm.id == profile.bioCommunityId && profile.bioCommunityId.isNotBlank())
                }
                .sortedByDescending { it.reconciledMemberCount }
                .forEach { add(it) }
        }.distinctBy { it.id }.take(6)

        candidates.forEach { comm ->
            tickSingleLivingCommunityInternal(
                repo = repo,
                comm = comm,
                isCurrentlyOpen = comm.id == activeId,
                activeProfileId = activePid,
                nowMs = nowMs
            )
        }
    }

    private suspend fun tickSingleLivingCommunityInternal(
        repo: CommunityRepository,
        comm: Community,
        isCurrentlyOpen: Boolean,
        @Suppress("UNUSED_PARAMETER") activeProfileId: String,
        nowMs: Long
    ) {
        val recentPosts = if (isCurrentlyOpen && activeCommunityPosts.value.isNotEmpty()) {
            activeCommunityPosts.value.take(12)
        } else {
            repo.getRecentCommunityPosts(comm.id, limitCount = 12L)
        }
        val chatCount = if (isCurrentlyOpen) activeCommunityChat.value.size else 0
        val healthReport = LivingCommunityEngine.computeCommunityHealth(
            community = comm,
            recentPosts = recentPosts,
            recentChatCount = chatCount,
            nowMs = nowMs
        )
        val cohorts = LivingCommunityEngine.computeAudienceCohorts(
            totalSimulatedMembers = comm.effectiveSimulatedMemberCount,
            healthReport = healthReport,
            nowMs = nowMs
        )
        val warScore = LivingCommunityEngine.computeNormalizedWarScore(
            community = comm.copy(
                healthScore = healthReport.score,
                loyaltyScore = healthReport.loyaltyScore,
                onlineSimulatedCount = cohorts.onlineNowMembers,
                dailyActiveSimulatedCount = cohorts.dailyActiveMembers
            ),
            category = LivingCommunityEngine.CompetitionCategory.HIGHEST_ENGAGEMENT,
            nowMs = nowMs
        )

        val shouldPersistHealth = !comm.isSimulatedSeed &&
            comm.ownerUid == currentUserId &&
            (nowMs - comm.lastEngagementTickEpochMs >= 18_000L ||
                kotlin.math.abs(comm.healthScore - healthReport.score) >= 2 ||
                comm.onlineSimulatedCount == 0L && cohorts.onlineNowMembers > 0L)
        if (shouldPersistHealth) {
            repo.updateCommunityHealthAndStatsAtomic(
                communityId = comm.id,
                healthScore = healthReport.score,
                loyaltyScore = healthReport.loyaltyScore,
                onlineSimulatedCount = cohorts.onlineNowMembers,
                dailyActiveSimulatedCount = cohorts.dailyActiveMembers,
                warScore = warScore,
                nowMs = nowMs
            )
        }

        // Advance post engagement & polls for up to 8 recent non-seed posts
        recentPosts.filterNot { it.id.startsWith("seed_") }.take(8).forEach { post ->
            val engDelta = LivingCommunityEngine.simulateCommunityPostEngagement(
                post = post,
                community = comm,
                healthReport = healthReport,
                cohorts = cohorts,
                nowMs = nowMs
            )
            if (engDelta.hasChanges) {
                repo.applyCommunityPostEngagementAtomic(comm.id, post.id, engDelta)
            }
            if (post.postType == "POLL" && !post.isPollClosed(nowMs)) {
                val simDelta = SmartAudienceConversionEngine.computeSimulatedPollVoteDelta(
                    post = post,
                    community = comm,
                    nowMs = nowMs
                )
                if (simDelta.hasChanges) {
                    repo.applySimulatedPollVotesAtomic(
                        communityId = comm.id,
                        postId = post.id,
                        optionDeltas = simDelta.optionVoteDeltas,
                        totalNewVoters = simDelta.totalNewSimulatedVoters,
                        nowMs = nowMs
                    )
                }
            }
        }

        // Generate bounded contextual chat messages for the currently open community
        if (isCurrentlyOpen && !comm.isSimulatedSeed && cohorts.onlineNowMembers >= 1L) {
            val lastChatMs = lastSimChatTickByCommunity[comm.id] ?: 0L
            val currentChannel = _selectedCommunityChannel.value.ifBlank { "General" }
            val channelMsgs = activeCommunityChat.value.filter { it.channelName.equals(currentChannel, ignoreCase = true) }
            val needsInitialSpark = channelMsgs.size < 3 && (nowMs - lastChatMs >= 12_000L)
            val needsPeriodicBuzz = nowMs - lastChatMs >= 42_000L && healthReport.score >= 25
            if (needsInitialSpark || needsPeriodicBuzz) {
                lastSimChatTickByCommunity[comm.id] = nowMs
                val batch = LivingCommunityEngine.generateContextualChatBatch(
                    community = comm,
                    channelName = currentChannel,
                    healthReport = healthReport,
                    cohorts = cohorts,
                    recentPosts = recentPosts,
                    recentMessages = channelMsgs,
                    desiredCount = if (needsInitialSpark) 3 else 2,
                    nowMs = nowMs
                )
                if (batch.isNotEmpty()) {
                    repo.addSimulatedChatMessagesBatch(comm, batch)
                }
            }
        }

        // Occasionally generate a realistic simulated member discussion post in healthy owned communities
        if (!comm.isSimulatedSeed &&
            comm.ownerUid == currentUserId &&
            healthReport.score >= 45 &&
            comm.effectiveSimulatedMemberCount >= 200L
        ) {
            val lastSimPostMs = lastSimMemberPostByCommunity[comm.id] ?: 0L
            val existingSimCount = recentPosts.count { it.isSimulatedAiAuthor }
            if (existingSimCount < 3 && nowMs - lastSimPostMs >= 10L * 60_000L) {
                lastSimMemberPostByCommunity[comm.id] = nowMs
                val simPost = LivingCommunityEngine.buildSimulatedMemberDiscussionPost(
                    community = comm,
                    healthReport = healthReport,
                    nowMs = nowMs
                )
                if (simPost != null) {
                    repo.publishSimulatedMemberPost(comm.id, simPost)
                }
            }
        }
    }

    private suspend fun tickActivePromotions(
        profile: PlayerProfile,
        nowMs: Long,
        forcedAdvanceMs: Long,
        justAppliedViewsByContentId: Map<String, Long> = emptyMap()
    ) {
        // Include ACTIVE campaigns AND any completed campaigns that still have unsynced pending members to retry!
        val candidateCampaigns = promotions.value.filter {
            it.status == "ACTIVE" || it.pendingMembersToSync > 0L
        }
        if (candidateCampaigns.isEmpty()) return
        val postsById = posts.value.associateBy { it.id }
        val storiesById = stories.value.associateBy { it.id }
        val communitiesById = communities.value.associateBy { it.id }

        candidateCampaigns.forEach { campaign ->
            val targetPost = postsById[campaign.contentId]
            val targetStory = storiesById[campaign.contentId]
            val isCommunityPromo = campaign.promoType == "COMMUNITY" && campaign.targetCommunityId.isNotBlank()
            val isProfilePromo = campaign.promoType == PromotionAndWalletEngine.PROMO_TYPE_PROFILE && campaign.contentType == "PROFILE"
            if (targetPost == null && targetStory == null && !isCommunityPromo && !isProfilePromo) return@forEach

            val effectiveNow = if (forcedAdvanceMs > 0L) nowMs + forcedAdvanceMs else nowMs
            // Guard against device clock rollback: never rewind or duplicate prior ticks
            if (campaign.lastTickEpochMs > 0L && effectiveNow < campaign.lastTickEpochMs && campaign.pendingMembersToSync <= 0L) {
                return@forEach
            }

            val delta = PromotionAndWalletEngine.computeCampaignTick(
                campaign = campaign,
                post = targetPost,
                followerCount = profile.followerCount,
                nowMs = effectiveNow
            )
            val promoUpdates = mutableMapOf<String, Any>(
                "lastTickEpochMs" to maxOf(campaign.lastTickEpochMs, delta.newLastTickEpochMs)
            )
            val effectiveViewsDelta = if (campaign.status != "ACTIVE") {
                0L
            } else if (campaign.planId == "ORGANIC") {
                // Organic Story/Post/Reel community promo tracks actual Story/Post views delta + just-applied tick delta
                val freshlyApplied = justAppliedViewsByContentId[campaign.contentId] ?: 0L
                val currentItemViews = (targetStory?.viewsCount ?: targetPost?.viewsCount ?: 0L) + freshlyApplied
                maxOf(freshlyApplied, (currentItemViews - campaign.reach).coerceAtLeast(0L))
            } else {
                delta.reachDelta
            }
            val effectiveImpressionsDelta = if (campaign.planId == "ORGANIC") {
                (effectiveViewsDelta * 1.24).toLong().coerceAtLeast(effectiveViewsDelta)
            } else {
                maxOf(delta.impressionsDelta, effectiveViewsDelta)
            }

            if (campaign.status == "ACTIVE") {
                if (campaign.planId == "ORGANIC") {
                    if (effectiveViewsDelta > 0L) {
                        promoUpdates["impressions"] = FieldValue.increment(effectiveImpressionsDelta)
                        promoUpdates["reach"] = FieldValue.increment(effectiveViewsDelta)
                    }
                } else {
                    if (effectiveImpressionsDelta > 0L) promoUpdates["impressions"] = FieldValue.increment(effectiveImpressionsDelta)
                    if (delta.reachDelta > 0L) promoUpdates["reach"] = FieldValue.increment(delta.reachDelta)
                    if (delta.playsDelta > 0L) promoUpdates["plays"] = FieldValue.increment(delta.playsDelta)
                    if (delta.likesDelta > 0L) promoUpdates["likes"] = FieldValue.increment(delta.likesDelta)
                    if (delta.commentsDelta > 0L) promoUpdates["comments"] = FieldValue.increment(delta.commentsDelta)
                    if (delta.sharesDelta > 0L) promoUpdates["shares"] = FieldValue.increment(delta.sharesDelta)
                    if (delta.savesDelta > 0L) promoUpdates["saves"] = FieldValue.increment(delta.savesDelta)
                    if (delta.profileVisitsDelta > 0L) promoUpdates["profileVisits"] = FieldValue.increment(delta.profileVisitsDelta)
                    if (delta.followsDelta > 0L) promoUpdates["followsAttributed"] = FieldValue.increment(delta.followsDelta)
                }
            }

            var joinedThisTick = 0L
            var followersGainedThisTick = 0L
            if (isCommunityPromo && (effectiveViewsDelta > 0L || campaign.pendingMembersToSync > 0L)) {
                val repo = communityRepository
                val targetCommunity = communitiesById[campaign.targetCommunityId]
                    ?: repo?.getCommunityById(campaign.targetCommunityId)
                if (targetCommunity != null) {
                    val priorPromos = promotions.value.count {
                        it.id != campaign.id && it.targetCommunityId == campaign.targetCommunityId
                    }
                    val channel = SmartAudienceConversionEngine.PromoChannel.fromId(campaign.promoChannel)
                    val conv = SmartAudienceConversionEngine.computeConversionTickV2(
                        uniqueReachDelta = effectiveViewsDelta,
                        impressionsDelta = effectiveImpressionsDelta,
                        totalEligibleSoFar = campaign.eligibleNonMemberReach,
                        totalJoinedSoFar = campaign.membersJoined,
                        previousCarryOver = campaign.conversionCarryOver,
                        creatorCategory = profile.category,
                        promoCaption = campaign.contentCaption,
                        community = targetCommunity,
                        channel = channel,
                        hasInteractiveCta = true,
                        adPlanId = campaign.planId,
                        recentPromosForSameCommunity = priorPromos,
                        cohortOffset = campaign.cohortOffset
                    )
                    if (conv.uniqueReachDelta > 0L) promoUpdates["uniqueReach"] = FieldValue.increment(conv.uniqueReachDelta)
                    if (conv.eligibleNonMemberReachDelta > 0L) promoUpdates["eligibleNonMemberReach"] = FieldValue.increment(conv.eligibleNonMemberReachDelta)
                    if (conv.existingMembersReachedDelta > 0L) promoUpdates["existingMembersReached"] = FieldValue.increment(conv.existingMembersReachedDelta)
                    if (conv.clicksDelta > 0L) promoUpdates["ctaClicks"] = FieldValue.increment(conv.clicksDelta)
                    if (conv.communityVisitsDelta > 0L) promoUpdates["communityVisits"] = FieldValue.increment(conv.communityVisitsDelta)
                    if (conv.followersGainedDelta > 0L) {
                        followersGainedThisTick = conv.followersGainedDelta
                        promoUpdates["followersGained"] = FieldValue.increment(conv.followersGainedDelta)
                        promoUpdates["followsAttributed"] = FieldValue.increment(conv.followersGainedDelta)
                    }
                    promoUpdates["conversionCarryOver"] = conv.nextCarryOver
                    promoUpdates["conversionRatePct"] = conv.conversionRatePct
                    val totalToSync = campaign.pendingMembersToSync.coerceAtLeast(0L) + conv.joinsDelta
                    if (totalToSync > 0L && repo != null) {
                        val tickId = "p_${campaign.id.take(18)}_${effectiveNow / 5_000L}_${totalToSync}"
                        val syncResult = repo.applyCommunityGrowthAtomic(
                            communityId = campaign.targetCommunityId,
                            joinedDelta = totalToSync,
                            lostDelta = 0L,
                            source = channel.id,
                            syncKey = tickId,
                            nowEpochMs = effectiveNow
                        )
                        if (syncResult.isSuccess) {
                            // Report confirmed campaign joins ONLY after Firestore community update succeeds
                            val confirmedAdded = syncResult.getOrDefault(totalToSync).coerceAtLeast(0L)
                            joinedThisTick = confirmedAdded
                            if (confirmedAdded > 0L) {
                                promoUpdates["membersJoined"] = FieldValue.increment(confirmedAdded)
                                promoUpdates["syncedMembersJoined"] = FieldValue.increment(confirmedAdded)
                            }
                            promoUpdates["pendingMembersToSync"] = 0L
                            promoUpdates["lastAppliedTickId"] = tickId
                        } else {
                            // Retain pending unsynced delta so the next tick retries cleanly without loss or duplication
                            joinedThisTick = 0L
                            promoUpdates["pendingMembersToSync"] = totalToSync
                        }
                    } else {
                        joinedThisTick = 0L
                    }
                }
            }
            val shouldNotifyCompletion = delta.completedNow && campaign.status == "ACTIVE" && !campaign.completedNotificationSent
            if (delta.completedNow && campaign.status == "ACTIVE") {
                promoUpdates["status"] = "COMPLETED"
            }
            if (shouldNotifyCompletion) {
                promoUpdates["completedNotificationSent"] = true
            }

            if (promoUpdates.size > 1 || (delta.completedNow && campaign.status == "ACTIVE")) {
                repository.updatePromotionMetrics(currentUserId, campaign.id, promoUpdates)
            }

            // Apply organic promoted engagement to the underlying post & profile (for paid post/reel boosts)
            if (targetPost != null && campaign.planId != "ORGANIC" && campaign.status == "ACTIVE") {
                val postUpdates = mutableMapOf<String, Any>()
                if (delta.reachDelta > 0L) postUpdates["viewsCount"] = FieldValue.increment(delta.reachDelta)
                if (delta.likesDelta > 0L) postUpdates["likesCount"] = FieldValue.increment(delta.likesDelta)
                if (delta.commentsDelta > 0L) postUpdates["commentsCount"] = FieldValue.increment(delta.commentsDelta)
                if (delta.sharesDelta > 0L) postUpdates["sharesCount"] = FieldValue.increment(delta.sharesDelta)
                if (delta.savesDelta > 0L) postUpdates["savesCount"] = FieldValue.increment(delta.savesDelta)
                if (postUpdates.isNotEmpty()) {
                    repository.updatePostInteraction(currentUserId, targetPost.id, postUpdates)
                }
            }

            if (isProfilePromo && campaign.status == "ACTIVE") {
                if (delta.reachDelta > 0L || delta.followsDelta > 0L) {
                    repository.applyProfileSlotPromotionGrowthAtomic(
                        userId = currentUserId,
                        targetProfileId = campaign.contentId,
                        reachDelta = delta.reachDelta,
                        followersDelta = delta.followsDelta
                    )
                }
            } else {
                val pUpdates = mutableMapOf<String, Any>()
                if (campaign.status == "ACTIVE") {
                    if (delta.reachDelta > 0L) pUpdates["totalReach"] = FieldValue.increment(delta.reachDelta)
                    if (delta.likesDelta > 0L) pUpdates["totalLikes"] = FieldValue.increment(delta.likesDelta)
                    if (delta.commentsDelta > 0L) pUpdates["totalComments"] = FieldValue.increment(delta.commentsDelta)
                    if (delta.sharesDelta > 0L) pUpdates["totalShares"] = FieldValue.increment(delta.sharesDelta)
                    val totalFollowsDelta = delta.followsDelta + followersGainedThisTick
                    if (totalFollowsDelta > 0L) pUpdates["followerCount"] = FieldValue.increment(totalFollowsDelta)
                }
                if (pUpdates.isNotEmpty()) {
                    repository.updateGameplayStats(currentUserId, pUpdates)
                }
            }

            if (shouldNotifyCompletion) {
                val msg = when {
                    isCommunityPromo -> {
                        val totalReach = campaign.reach + effectiveViewsDelta
                        val totalJoined = campaign.membersJoined + joinedThisTick
                        "Your ${campaign.targetCommunityName.ifBlank { "community" }} promotion finished: ${formatCompactCount(totalReach)} reached, +${formatCompactCount(totalJoined)} new members!"
                    }
                    isProfilePromo -> {
                        "Cross-profile promotion finished: ${formatCompactCount(campaign.reach + delta.reachDelta)} reach and +${formatCompactCount(campaign.followsAttributed + delta.followsDelta)} followers delivered!"
                    }
                    else -> {
                        "Your ${campaign.planId.lowercase()} boost finished with ${formatCompactCount(campaign.reach + delta.reachDelta)} reach and ${formatCompactCount(campaign.followsAttributed + delta.followsDelta)} new followers."
                    }
                }
                emitInAppAndPersistNotification(
                    type = "PROMOTION",
                    title = if (isCommunityPromo) "Community Promotion Completed" else "Promotion Completed",
                    actorHandle = "famegram",
                    message = msg,
                    relatedPostId = campaign.contentId,
                    deepLinkDestination = if (isCommunityPromo) "community:${campaign.targetCommunityId}" else "wallet",
                    eventId = "promo_done_${campaign.id}"
                )
            }
        }
    }

    // --- DISCOVERY FEEDBACK & GLOBAL SEARCH HISTORY ---

    fun markContentNotInterested(contentId: String) {
        val profile = currentProfile() ?: return
        if (contentId.isBlank()) return
        viewModelScope.launch {
            val updated = (profile.notInterestedIds + contentId).distinct().takeLast(120)
            repository.updateSafetyAndSavedState(
                userId = currentUserId,
                fields = mapOf("notInterestedIds" to updated)
            )
            _snackbarEvents.tryEmit("Got it — we'll show less like that in your feed.")
        }
    }

    fun saveRecentSearch(query: String) {
        val profile = currentProfile() ?: return
        val clean = query.trim().take(60)
        if (clean.length < 2) return
        viewModelScope.launch {
            val updated = (listOf(clean) + profile.recentSearches.filterNot { it.equals(clean, ignoreCase = true) }).take(15)
            repository.updateSafetyAndSavedState(
                userId = currentUserId,
                fields = mapOf("recentSearches" to updated)
            )
        }
    }

    fun clearRecentSearches() {
        viewModelScope.launch {
            repository.updateSafetyAndSavedState(
                userId = currentUserId,
                fields = mapOf("recentSearches" to emptyList<String>())
            )
            _snackbarEvents.tryEmit("Search history cleared.")
        }
    }

    // --- COMMUNITIES (PHASE 9) ---

    private fun appendLocalFallbackChat(communityId: String, messages: List<CommunityChatMessage>) {
        if (messages.isEmpty()) return
        val current = _localFallbackCommunityChatByCommId.value.toMutableMap()
        val existing = current[communityId].orEmpty()
        val dedup = LinkedHashMap<String, CommunityChatMessage>()
        existing.forEach { dedup[it.id] = it }
        messages.forEach { dedup[it.id] = it }
        current[communityId] = dedup.values.sortedBy { it.createdAtEpochMs }.takeLast(80)
        _localFallbackCommunityChatByCommId.value = current
    }

    private suspend fun ensureCommunityChatHydrated(comm: Community, channelName: String) {
        val nowMs = System.currentTimeMillis()
        val existingForChannel = activeCommunityChat.value.filter { it.channelName.equals(channelName, ignoreCase = true) }
        val simCount = comm.effectiveSimulatedMemberCount.coerceAtLeast(
            if (comm.reconciledMemberCount > 1L) comm.reconciledMemberCount - 1L else 0L
        )
        if (existingForChannel.size >= 2 || simCount < 10L) return
        val posts = activeCommunityPosts.value
        val health = LivingCommunityEngine.computeCommunityHealth(comm, posts, existingForChannel.size, nowMs)
        val cohorts = LivingCommunityEngine.computeAudienceCohorts(simCount, health, nowMs)
        val desired = when {
            simCount >= 100_000L -> 4
            simCount >= 1_000L -> 3
            else -> 2
        }
        val batch = LivingCommunityEngine.generateContextualChatBatch(
            community = comm,
            channelName = channelName,
            healthReport = health,
            cohorts = cohorts,
            recentPosts = posts,
            recentMessages = existingForChannel,
            desiredCount = desired,
            nowMs = nowMs
        )
        if (batch.isNotEmpty()) {
            appendLocalFallbackChat(comm.id, batch)
            if (!comm.isSimulatedSeed) {
                communityRepository?.addSimulatedChatMessagesBatch(comm, batch)
            }
        }
    }

    fun openCommunity(communityId: String) {
        _activeCommunityId.value = communityId
        _selectedCommunityChannel.value = "General"
        if (communityId.isBlank()) {
            _fetchedActiveCommunity.value = null
            return
        }
        val cached = communities.value.firstOrNull { it.id == communityId }
        if (cached != null) {
            _fetchedActiveCommunity.value = cached
        }
        viewModelScope.launch {
            val resolved = cached ?: communityRepository?.getCommunityById(communityId)?.also {
                if (_activeCommunityId.value == communityId) {
                    _fetchedActiveCommunity.value = it
                }
            }
            val repo = communityRepository
            val profile = currentProfile()
            if (resolved != null) {
                // Immediately hydrate contextual chat so eligible communities never stall at Chat (0)
                ensureCommunityChatHydrated(resolved, "General")
                if (repo != null && profile != null) {
                    val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
                    tickSingleLivingCommunityInternal(
                        repo = repo,
                        comm = resolved,
                        isCurrentlyOpen = true,
                        activeProfileId = activePid,
                        nowMs = System.currentTimeMillis()
                    )
                }
            }
        }
    }

    fun selectCommunityChannel(channelName: String) {
        val clean = channelName.trim().ifBlank { "General" }.take(32)
        _selectedCommunityChannel.value = clean
        val comm = activeCommunity.value ?: return
        viewModelScope.launch {
            ensureCommunityChatHydrated(comm, clean)
        }
    }

    fun sendCommunityChatMessage(
        communityId: String,
        channelName: String,
        text: String,
        replyToHandle: String = "",
        replyToSnippet: String = ""
    ) {
        val cleanText = text.trim()
        if (cleanText.isBlank()) return
        val profile = currentProfile() ?: return
        val repo = communityRepository
        val comm = communities.value.firstOrNull { it.id == communityId }
            ?: _fetchedActiveCommunity.value?.takeIf { it.id == communityId }
            ?: return
        val role = comm.roleFor(currentUserId)?.id ?: "MEMBER"
        val nowMs = System.currentTimeMillis()
        val optimisticMsg = CommunityChatMessage(
            id = "chat_${currentUserId.take(6)}_$nowMs",
            communityId = communityId,
            channelName = channelName,
            senderUid = currentUserId,
            senderHandle = profile.username.ifBlank { "creator" },
            senderDisplayName = profile.displayName.ifBlank { profile.username },
            senderRole = role,
            isSimulated = false,
            text = cleanText,
            replyToHandle = replyToHandle,
            replyToSnippet = replyToSnippet,
            createdAtEpochMs = nowMs
        )
        viewModelScope.launch {
            val sendResult = if (repo != null && !comm.isSimulatedSeed) {
                repo.sendCommunityChatMessage(
                    community = comm,
                    channelName = channelName,
                    senderHandle = profile.username.ifBlank { "creator" },
                    senderDisplayName = profile.displayName.ifBlank { profile.username },
                    senderRole = role,
                    text = cleanText,
                    replyToHandle = replyToHandle,
                    replyToSnippet = replyToSnippet
                )
            } else {
                Result.success(Unit)
            }
            if (sendResult.isFailure) {
                // Keep conversation flowing smoothly locally if Firestore chat subcollection rules aren't deployed yet
                appendLocalFallbackChat(communityId, listOf(optimisticMsg))
            } else if (comm.isSimulatedSeed || repo == null) {
                appendLocalFallbackChat(communityId, listOf(optimisticMsg))
            }
            // Trigger contextual simulated member reply shortly after owner/member speaks
            val simMembers = comm.effectiveSimulatedMemberCount.coerceAtLeast(
                if (comm.reconciledMemberCount > 1L) comm.reconciledMemberCount - 1L else 0L
            )
            if (simMembers >= 15L) {
                kotlinx.coroutines.delay(1_400L)
                val replyNow = System.currentTimeMillis()
                val latestMsgs = activeCommunityChat.value.filter { it.channelName.equals(channelName, ignoreCase = true) }
                val health = LivingCommunityEngine.computeCommunityHealth(comm, activeCommunityPosts.value, latestMsgs.size, replyNow)
                val cohorts = LivingCommunityEngine.computeAudienceCohorts(simMembers, health, replyNow)
                val replyBatch = LivingCommunityEngine.generateContextualChatBatch(
                    community = comm,
                    channelName = channelName,
                    healthReport = health,
                    cohorts = cohorts,
                    recentPosts = activeCommunityPosts.value,
                    recentMessages = latestMsgs,
                    desiredCount = if (simMembers >= 50_000L) 2 else 1,
                    nowMs = replyNow
                )
                if (replyBatch.isNotEmpty()) {
                    appendLocalFallbackChat(communityId, replyBatch)
                    if (!comm.isSimulatedSeed && repo != null) {
                        repo.addSimulatedChatMessagesBatch(comm, replyBatch)
                    }
                }
            }
        }
    }

    fun reactToCommunityChat(communityId: String, messageId: String, emoji: String) {
        val repo = communityRepository ?: return
        viewModelScope.launch {
            repo.reactToCommunityChatMessage(communityId, messageId, emoji)
        }
    }

    fun togglePinCommunityChat(communityId: String, messageId: String, pinned: Boolean) {
        val repo = communityRepository ?: return
        viewModelScope.launch {
            repo.togglePinCommunityChatMessage(communityId, messageId, pinned).onSuccess {
                _snackbarEvents.tryEmit(if (pinned) "Message pinned to channel." else "Message unpinned.")
            }
        }
    }

    fun updateCommunityChannels(communityId: String, channels: List<String>) {
        val repo = communityRepository ?: return
        viewModelScope.launch {
            repo.updateCommunityChannels(communityId, channels).onSuccess {
                _snackbarEvents.tryEmit("Updated community channels!")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(CreatorEcosystemEngine.userSafeErrorMessage(err, "Could not update channels."))
            }
        }
    }

    fun claimCommunityEventReward(communityId: String, eventPostId: String, eventTitle: String) {
        val repo = communityRepository ?: return
        viewModelScope.launch {
            repo.claimCommunityEventRewardAtomic(communityId, eventPostId).onSuccess { coins ->
                emitActivityCapsule(
                    title = "+$coins Coins • Event Completed",
                    subtitle = eventTitle.take(40),
                    category = ActivityCapsuleCategory.ACHIEVEMENT
                )
                _snackbarEvents.tryEmit("Claimed +$coins Creator Coins for $eventTitle!")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(CreatorEcosystemEngine.userSafeErrorMessage(err, "Could not claim event reward."))
            }
        }
    }

    /**
     * Strictly idempotent settlement for Live Experience 3.0 post-live rewards.
     * Credits confirmed coins, adds new followers, and optionally funnels new community members
     * once per unique [settlementKey].
     */
    fun settleLiveStreamRewards(
        settlementKey: String,
        streamTitle: String,
        newFollowersGained: Long,
        newCommunityMembersGained: Long,
        linkedCommunityId: String,
        confirmedCoins: Long
    ) {
        val cleanKey = settlementKey.trim()
        if (cleanKey.isBlank() || cleanKey in settledLiveSessionIds) return
        val profile = currentProfile() ?: return
        settledLiveSessionIds.add(cleanKey)

        viewModelScope.launch {
            val safeFollowersDelta = newFollowersGained.coerceIn(0L, 50_000_000L)
            val safeCoinsDelta = confirmedCoins.coerceIn(0L, 1_000_000L)
            val nextFollowers = CreatorEcosystemEngine.safeAddNonNegative(profile.followerCount, safeFollowersDelta)
            val nextCoins = CreatorEcosystemEngine.safeAddNonNegative(profile.coins, safeCoinsDelta, 2_000_000_000L)
            val nextEarned = CreatorEcosystemEngine.safeAddNonNegative(profile.totalCoinsEarned, safeCoinsDelta, 2_000_000_000L)
            val nextRep = (profile.reputation + (if (safeFollowersDelta >= 100L) 3L else 1L)).coerceAtMost(1_000L)

            val updates = mutableMapOf<String, Any>(
                "followerCount" to nextFollowers,
                "coins" to nextCoins,
                "totalCoinsEarned" to nextEarned,
                "reputation" to nextRep
            )
            if (safeFollowersDelta >= 5L) {
                updates["growthHistory"] = (profile.growthHistory + nextFollowers).takeLast(30)
            }
            repository.updateGameplayStats(currentUserId, updates)
            if (safeCoinsDelta > 0L) {
                repository.addTransaction(
                    userId = currentUserId,
                    title = "Live Stream Revenue: ${streamTitle.take(36)}",
                    category = "LIVE_REVENUE",
                    amount = safeCoinsDelta,
                    balanceAfter = nextCoins
                )
            }
            if (linkedCommunityId.isNotBlank() && newCommunityMembersGained > 0L) {
                communityRepository?.applyCommunityGrowthAtomic(
                    communityId = linkedCommunityId,
                    joinedDelta = newCommunityMembersGained,
                    lostDelta = 0L,
                    source = "LIVE",
                    syncKey = "live_$cleanKey",
                    nowEpochMs = System.currentTimeMillis()
                )
            }
            evaluateMilestones(profile, nextFollowers, nextCoins)
            if (safeCoinsDelta > 0L || safeFollowersDelta > 0L) {
                emitActivityCapsule(
                    title = "Live Rewards Settled",
                    subtitle = "+${formatCompactCount(safeFollowersDelta)} followers • +${formatCompactCount(safeCoinsDelta)} coins",
                    category = ActivityCapsuleCategory.ACHIEVEMENT
                )
            }
        }
    }

    /**
     * Strictly idempotent claim for Creator Ecosystem missions in Creator Studio.
     */
    fun claimEcosystemMission(mission: CreatorEcosystemEngine.CreatorMission) {
        if (!mission.isCompleted || mission.id in _claimedEcosystemMissionIds.value) return
        val profile = currentProfile() ?: return
        _claimedEcosystemMissionIds.value = _claimedEcosystemMissionIds.value + mission.id
        viewModelScope.launch {
            val nextCoins = CreatorEcosystemEngine.safeAddNonNegative(profile.coins, mission.rewardCoins, 2_000_000_000L)
            val nextEarned = CreatorEcosystemEngine.safeAddNonNegative(profile.totalCoinsEarned, mission.rewardCoins, 2_000_000_000L)
            val nextRep = (profile.reputation + mission.rewardReputation).coerceAtMost(1_000L)
            repository.updateGameplayStats(
                currentUserId,
                mapOf(
                    "coins" to nextCoins,
                    "totalCoinsEarned" to nextEarned,
                    "reputation" to nextRep
                )
            )
            repository.addTransaction(
                userId = currentUserId,
                title = "Mission: ${mission.title}",
                category = "MISSION",
                amount = mission.rewardCoins,
                balanceAfter = nextCoins
            )
            emitActivityCapsule(
                title = "+${mission.rewardCoins} Coins Claimed",
                subtitle = mission.title,
                category = ActivityCapsuleCategory.ACHIEVEMENT
            )
            _snackbarEvents.tryEmit("Claimed +${mission.rewardCoins} Coins & +${mission.rewardReputation} Rep!")
        }
    }

    fun createCommunity(
        name: String,
        description: String,
        category: String,
        coverPreset: String,
        isPrivate: Boolean,
        rules: List<String>,
        onCreated: (String) -> Unit = {}
    ) {
        val profile = currentProfile() ?: return
        val repo = communityRepository
        if (repo == null) {
            _snackbarEvents.tryEmit("Communities service unavailable right now.")
            return
        }
        val activeTier = QuotaAndLoyaltyEngine.resolveActiveTier(profile)
        val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
        val ownedCount = CommunityDiscoveryEngine.countOwnedByActiveProfile(communities.value, profile)
        if (!QuotaAndLoyaltyEngine.canCreateAdditionalCommunity(ownedCount, activeTier)) {
            val limit = QuotaAndLoyaltyEngine.maxCommunitiesForTier(activeTier)
            _snackbarEvents.tryEmit(
                "${activeTier.displayName} plan allows up to $limit community(s). Upgrade to Basic (2) or Pro/Max (Unlimited) to create more."
            )
            return
        }
        viewModelScope.launch {
            repo.createCommunity(
                name = name,
                description = description,
                category = category,
                coverMediaKey = coverPreset,
                visibility = if (isPrivate) "PRIVATE" else "PUBLIC",
                rules = rules.joinToString("\n"),
                ownerHandle = profile.username.ifBlank { profile.displayName },
                interestTags = (listOf(category) + profile.interests).distinct().take(6),
                ownerProfileId = activePid
            ).onSuccess { cid ->
                val nextJoined = (profile.joinedCommunityIds + cid).distinct().take(60)
                repository.updateSafetyAndSavedState(currentUserId, mapOf("joinedCommunityIds" to nextJoined))
                _snackbarEvents.tryEmit("Community \"$name\" created!")
                onCreated(cid)
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not create community.")
            }
        }
    }

    fun setBioCommunity(community: Community?) {
        val profile = currentProfile() ?: return
        val cid = community?.id.orEmpty()
        val cname = community?.name.orEmpty()
        viewModelScope.launch {
            repository.updateProfileCustomization(
                userId = currentUserId,
                fields = mapOf(
                    "bioCommunityId" to cid,
                    "bioCommunityName" to cname
                )
            ).onSuccess {
                val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
                repository.syncPublicProfileIndex(
                    currentUserId,
                    profile.copy(bioCommunityId = cid, bioCommunityName = cname)
                        .toProfileSlot(activePid, isPrimary = activePid == ProfileIsolationEngine.PRIMARY_PROFILE_ID)
                )
                _snackbarEvents.tryEmit(
                    if (cid.isNotBlank()) "Added \"$cname\" to @${profile.username}'s bio!"
                    else "Removed community link from bio."
                )
            }
        }
    }

    /**
     * Equips a Pro or Max animated profile frame after verifying subscription entitlement.
     * - Free & Basic plans cannot equip any animated frame (preview-only).
     * - Pro unlocks the 3 Pro frames.
     * - Max unlocks all 12 frames plus custom accent color, speed, and intensity.
     */
    fun equipProfileFrame(
        frameId: String,
        customColorHex: String = "",
        animationSpeed: Float = 1.0f,
        animationIntensity: Float = 1.0f
    ) {
        if (_isEquippingFrame.value) return
        val profile = currentProfile() ?: return
        val cleanId = frameId.trim()
        _frameEquipError.value = null
        if (cleanId.isEmpty()) {
            removeProfileFrame()
            return
        }
        val spec = ProfileFrameRegistry.findById(cleanId)
        if (spec == null) {
            val msg = "Selected profile frame is unavailable."
            _frameEquipError.value = msg
            _snackbarEvents.tryEmit(msg)
            return
        }
        if (!ProfileFrameEntitlementManager.canEquipFrame(profile, cleanId)) {
            val neededPlan = if (spec.requiredTier == com.example.ui.frames.ProfileFrameTier.MAX) "Max" else "Pro"
            val msg = "${spec.name} requires FameGram $neededPlan."
            _frameEquipError.value = msg
            _snackbarEvents.tryEmit(msg)
            return
        }
        val allowCustom = ProfileFrameEntitlementManager.canUseMaxCustomizations(profile)
        val safeColor = if (allowCustom) customColorHex.trim().take(16) else ""
        val safeSpeed = if (allowCustom) animationSpeed.coerceIn(0.5f, 1.6f) else 1.0f
        val safeIntensity = if (allowCustom) animationIntensity.coerceIn(0.3f, 1.4f) else 1.0f
        val nowMs = System.currentTimeMillis()

        viewModelScope.launch {
            _isEquippingFrame.value = true
            try {
                val fields = mapOf<String, Any>(
                    "equippedProfileFrameId" to cleanId,
                    "preferredProfileFrameId" to cleanId,
                    "profileFrameColor" to safeColor,
                    "profileFrameAnimationSpeed" to safeSpeed,
                    "profileFrameAnimationIntensity" to safeIntensity,
                    "profileFrameUpdatedAt" to nowMs
                )
                repository.updateProfileCustomization(currentUserId, fields).onSuccess {
                    val updated = profile.copy(
                        equippedProfileFrameId = cleanId,
                        preferredProfileFrameId = cleanId,
                        profileFrameColor = safeColor,
                        profileFrameAnimationSpeed = safeSpeed,
                        profileFrameAnimationIntensity = safeIntensity,
                        profileFrameUpdatedAt = nowMs
                    )
                    val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
                    val slot = updated.toProfileSlot(activePid, isPrimary = activePid == ProfileIsolationEngine.PRIMARY_PROFILE_ID)
                    runCatching { repository.upsertCreatorProfileSlot(currentUserId, slot) }
                    runCatching { repository.syncPublicProfileIndex(currentUserId, slot) }
                    _frameEquipError.value = null
                    emitActivityCapsule(
                        title = "${spec.name} equipped",
                        subtitle = "Live across your profile & feed",
                        category = ActivityCapsuleCategory.ACHIEVEMENT
                    )
                    _snackbarEvents.tryEmit("${spec.name} frame equipped!")
                }.onFailure { err ->
                    val raw = err.localizedMessage.orEmpty()
                    val friendly = if (raw.contains("PERMISSION_DENIED", ignoreCase = true)) {
                        "Unable to save frame due to a server permission check. Ensure your plan is synced and retry."
                    } else {
                        CreatorEcosystemEngine.userSafeErrorMessage(err, "Could not save profile frame right now. Please retry.")
                    }
                    _frameEquipError.value = friendly
                    _snackbarEvents.tryEmit(friendly)
                }
            } finally {
                _isEquippingFrame.value = false
            }
        }
    }

    fun removeProfileFrame(clearPreference: Boolean = false) {
        if (_isEquippingFrame.value) return
        val profile = currentProfile() ?: return
        val nowMs = System.currentTimeMillis()
        _frameEquipError.value = null
        viewModelScope.launch {
            _isEquippingFrame.value = true
            try {
                val nextPref = if (clearPreference) "" else profile.preferredProfileFrameId
                val fields = mapOf<String, Any>(
                    "equippedProfileFrameId" to "",
                    "preferredProfileFrameId" to nextPref,
                    "profileFrameColor" to "",
                    "profileFrameAnimationSpeed" to 1.0f,
                    "profileFrameAnimationIntensity" to 1.0f,
                    "profileFrameUpdatedAt" to nowMs
                )
                repository.updateProfileCustomization(currentUserId, fields).onSuccess {
                    val updated = profile.copy(
                        equippedProfileFrameId = "",
                        preferredProfileFrameId = nextPref,
                        profileFrameColor = "",
                        profileFrameAnimationSpeed = 1.0f,
                        profileFrameAnimationIntensity = 1.0f,
                        profileFrameUpdatedAt = nowMs
                    )
                    val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
                    val slot = updated.toProfileSlot(activePid, isPrimary = activePid == ProfileIsolationEngine.PRIMARY_PROFILE_ID)
                    runCatching { repository.upsertCreatorProfileSlot(currentUserId, slot) }
                    runCatching { repository.syncPublicProfileIndex(currentUserId, slot) }
                    _frameEquipError.value = null
                    _snackbarEvents.tryEmit("Restored default clean circular avatar.")
                }.onFailure { err ->
                    val friendly = CreatorEcosystemEngine.userSafeErrorMessage(err, "Could not remove frame right now. Please retry.")
                    _frameEquipError.value = friendly
                    _snackbarEvents.tryEmit(friendly)
                }
            } finally {
                _isEquippingFrame.value = false
            }
        }
    }

    fun restorePreferredProfileFrame() {
        val profile = currentProfile() ?: return
        val pref = profile.preferredProfileFrameId.trim()
        if (pref.isNotBlank() && ProfileFrameEntitlementManager.canEquipFrame(profile, pref)) {
            equipProfileFrame(
                frameId = pref,
                customColorHex = profile.profileFrameColor,
                animationSpeed = profile.profileFrameAnimationSpeed,
                animationIntensity = profile.profileFrameAnimationIntensity
            )
        } else {
            _snackbarEvents.tryEmit("No eligible saved frame to restore.")
        }
    }

    fun updateCommunityDetails(
        communityId: String,
        name: String,
        description: String,
        rules: String,
        isPrivate: Boolean
    ) {
        val repo = communityRepository ?: return
        viewModelScope.launch {
            repo.updateCommunityDetails(communityId, name, description, rules, isPrivate).onSuccess {
                _snackbarEvents.tryEmit("Updated community details!")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not update community.")
            }
        }
    }

    fun deleteCommunity(communityId: String, onDeleted: () -> Unit = {}) {
        val profile = currentProfile() ?: return
        val repo = communityRepository ?: return
        viewModelScope.launch {
            repo.deleteCommunity(communityId).onSuccess {
                if (profile.bioCommunityId == communityId) {
                    setBioCommunity(null)
                }
                _snackbarEvents.tryEmit("Community deleted.")
                onDeleted()
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not delete community.")
            }
        }
    }

    fun launchCommunityAdCampaign(community: Community, plan: PromotionPlan) {
        if (_isLaunchingPromotion.value) return
        val profile = currentProfile() ?: return
        val hasUnlimitedSimulatedCoins = EntitlementResolver.hasActiveSandbox(profile)
        val effectiveCost = if (hasUnlimitedSimulatedCoins) 0L else plan.defaultCoinCost
        if (!EntitlementResolver.canAffordVirtualSpend(profile, plan.defaultCoinCost)) {
            _snackbarEvents.tryEmit("Need ${plan.defaultCoinCost} Creator Coins (available: ${profile.coins}).")
            return
        }
        val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
        val priorPromos = promotions.value.count { it.targetCommunityId == community.id }
        val projection = SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = profile.followerCount,
            creatorCategory = profile.category,
            promoCaption = "Join ${community.name}: ${community.description}",
            community = community,
            channel = SmartAudienceConversionEngine.PromoChannel.AD,
            hasInteractiveCta = true,
            adPlanId = plan.id,
            recentPromosForSameCommunity = priorPromos
        )
        val nowMs = System.currentTimeMillis()
        val campaign = PromotionCampaign(
            userId = currentUserId,
            profileId = activePid,
            contentId = community.id,
            contentType = "COMMUNITY",
            promoType = "COMMUNITY",
            promoChannel = "AD",
            targetCommunityId = community.id,
            targetCommunityName = community.name,
            contentCaption = "Join ${community.name} (${community.category})",
            contentMediaKey = community.coverPreset.ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY },
            planId = plan.id,
            planName = "${plan.title} • Community Ad",
            coinsSpent = effectiveCost,
            discoveryMultiplier = plan.discoveryMultiplier,
            estimatedReachMin = (projection.projectedViews * 0.80).toLong().coerceAtLeast(plan.estimatedMinReach),
            estimatedReachMax = (projection.projectedViews * 1.15).toLong().coerceAtLeast(plan.estimatedMaxReach),
            durationHours = plan.durationHours,
            startedAtEpochMs = nowMs,
            endsAtEpochMs = nowMs + plan.durationHours * WorldClockEngine.ONE_HOUR_MS,
            status = "ACTIVE",
            idempotencyKey = PromotionAndWalletEngine.generateIdempotencyKey(currentUserId, community.id, plan, nowMs),
            cohortOffset = community.effectiveSimulatedMemberCount,
            lastTickEpochMs = nowMs
        )
        viewModelScope.launch {
            _isLaunchingPromotion.value = true
            try {
                repository.launchPromotionAtomic(currentUserId, campaign).onSuccess {
                    val walletNote = if (hasUnlimitedSimulatedCoins) " (Sandbox Simulated Coins)" else ""
                    _snackbarEvents.tryEmit(
                        "FameGram Ad live for ${community.name}$walletNote! Est. +${formatCompactCount(projection.projectedJoins)} new members over ${plan.durationHours}h."
                    )
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not launch community ad.")
                }
            } finally {
                _isLaunchingPromotion.value = false
            }
        }
    }

    fun shareCommunityToFeed(community: Community, format: String) {
        if (_isLaunchingPromotion.value) return
        val profile = currentProfile() ?: return
        val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
        val nowMs = System.currentTimeMillis()
        val channel = SmartAudienceConversionEngine.PromoChannel.fromId(format)
        val priorPromos = promotions.value.count { it.targetCommunityId == community.id }
        val caption = "Join my community ${community.name}! ${community.description.take(120)}"
        val projection = SmartAudienceConversionEngine.projectCommunityPromo(
            followerCount = profile.followerCount,
            creatorCategory = profile.category,
            promoCaption = caption,
            community = community,
            channel = channel,
            hasInteractiveCta = true,
            recentPromosForSameCommunity = priorPromos
        )
        viewModelScope.launch {
            _isLaunchingPromotion.value = true
            try {
                when (channel) {
                    SmartAudienceConversionEngine.PromoChannel.STORY -> {
                        val story = CreatorStory(
                            userId = currentUserId,
                            profileId = activePid,
                            mediaType = "PHOTO",
                            mediaKey = community.coverPreset.ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY },
                            overlayText = "Join ${community.name} on FameGram!",
                            linkUrl = "famegram://community/${community.id}",
                            promotedCommunityId = community.id,
                            promotedCommunityName = community.name,
                            targetViews = projection.projectedViews,
                            targetReactions = (projection.projectedViews * 0.11).toLong().coerceAtLeast(3L),
                            targetFollowers = projection.projectedFollowersGained.coerceAtLeast(1L),
                            expiresAtEpochMs = nowMs + 24L * 3600_000L,
                            publishedEpochMs = nowMs,
                            lastSimulatedEpochMs = nowMs
                        )
                        repository.createStory(currentUserId, story).onSuccess { storyId ->
                            val tracker = PromotionCampaign(
                                userId = currentUserId,
                                profileId = activePid,
                                contentId = storyId,
                                contentType = "STORY",
                                promoType = "COMMUNITY",
                                promoChannel = "STORY",
                                targetCommunityId = community.id,
                                targetCommunityName = community.name,
                                contentCaption = "Story Promo: ${community.name}",
                                contentMediaKey = story.mediaKey,
                                planId = "ORGANIC",
                                planName = "Story Promo",
                                coinsSpent = 0L,
                                discoveryMultiplier = 1.35,
                                estimatedReachMin = (projection.projectedViews * 0.80).toLong().coerceAtLeast(50L),
                                estimatedReachMax = projection.projectedViews,
                                durationHours = 24L,
                                startedAtEpochMs = nowMs,
                                endsAtEpochMs = nowMs + 24L * 3600_000L,
                                status = "ACTIVE",
                                idempotencyKey = "org_story_${storyId.take(24)}_$nowMs",
                                cohortOffset = community.effectiveSimulatedMemberCount,
                                lastTickEpochMs = nowMs
                            )
                            repository.createOrganicCommunityPromoTracker(currentUserId, tracker).onSuccess {
                                _snackbarEvents.tryEmit(
                                    "Shared ${community.name} to your Story! Est. +${formatCompactCount(projection.projectedJoins)} members as views roll in."
                                )
                            }.onFailure { err ->
                                _snackbarEvents.tryEmit(err.localizedMessage ?: "Story posted, but promo tracking failed.")
                            }
                        }.onFailure { err ->
                            _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not share to Story.")
                        }
                    }
                    else -> {
                        val mediaType = if (channel == SmartAudienceConversionEngine.PromoChannel.REEL) "REEL" else "PHOTO"
                        val post = CreatorPost(
                            userId = currentUserId,
                            profileId = activePid,
                            mediaType = mediaType,
                            mediaKey = community.coverPreset.ifBlank { MediaLibraryCatalog.DEFAULT_PRESET_KEY },
                            caption = caption,
                            hashtags = listOf("#FameGramCommunity", "#${community.category.replace(" ", "")}"),
                            promotedCommunityId = community.id,
                            promotedCommunityName = community.name,
                            targetViews = projection.projectedViews,
                            targetLikes = (projection.projectedViews * 0.085).toLong().coerceAtLeast(4L),
                            targetComments = (projection.projectedViews * 0.014).toLong().coerceAtLeast(1L),
                            targetShares = (projection.projectedViews * 0.018).toLong().coerceAtLeast(1L),
                            targetFollowers = projection.projectedFollowersGained.coerceAtLeast(1L),
                            status = "PUBLISHED",
                            publishedEpochMs = nowMs,
                            lastSimulatedEpochMs = nowMs
                        )
                        repository.createPost(currentUserId, post).onSuccess { postId ->
                            val tracker = PromotionCampaign(
                                userId = currentUserId,
                                profileId = activePid,
                                contentId = postId,
                                contentType = mediaType,
                                promoType = "COMMUNITY",
                                promoChannel = channel.id,
                                targetCommunityId = community.id,
                                targetCommunityName = community.name,
                                contentCaption = "${channel.label} Promo: ${community.name}",
                                contentMediaKey = post.mediaKey,
                                planId = "ORGANIC",
                                planName = "${channel.label} Promo",
                                coinsSpent = 0L,
                                discoveryMultiplier = if (mediaType == "REEL") 1.52 else 1.20,
                                estimatedReachMin = (projection.projectedViews * 0.80).toLong().coerceAtLeast(60L),
                                estimatedReachMax = projection.projectedViews,
                                durationHours = 48L,
                                startedAtEpochMs = nowMs,
                                endsAtEpochMs = nowMs + 48L * 3600_000L,
                                status = "ACTIVE",
                                idempotencyKey = "org_${channel.id.lowercase()}_${postId.take(24)}_$nowMs",
                                cohortOffset = community.effectiveSimulatedMemberCount,
                                lastTickEpochMs = nowMs
                            )
                            repository.createOrganicCommunityPromoTracker(currentUserId, tracker).onSuccess {
                                _snackbarEvents.tryEmit(
                                    "Shared ${community.name} as a $mediaType! Est. +${formatCompactCount(projection.projectedJoins)} new members."
                                )
                            }.onFailure { err ->
                                _snackbarEvents.tryEmit(err.localizedMessage ?: "Posted to feed, but promo tracker failed.")
                            }
                        }.onFailure { err ->
                            _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not publish community promotion.")
                        }
                    }
                }
            } finally {
                _isLaunchingPromotion.value = false
            }
        }
    }

    fun toggleJoinCommunity(community: Community) {
        val profile = currentProfile() ?: return
        val repo = communityRepository
        if (repo == null) {
            _snackbarEvents.tryEmit("Communities service unavailable right now.")
            return
        }
        val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
        val isJoined = CommunityDiscoveryEngine.isProfileMember(community, profile)
        viewModelScope.launch {
            repo.joinOrLeaveCommunityStatus(
                community = community,
                currentlyJoined = isJoined,
                activeProfileId = activePid
            ).onSuccess { status ->
                when (status) {
                    "JOINED" -> {
                        val nextJoined = (profile.joinedCommunityIds + community.id).distinct().take(60)
                        repository.updateSafetyAndSavedState(currentUserId, mapOf("joinedCommunityIds" to nextJoined))
                        _snackbarEvents.tryEmit("Joined ${community.name}!")
                    }
                    "REQUESTED" -> {
                        _snackbarEvents.tryEmit("Join request sent to ${community.name} (private community).")
                    }
                    else -> {
                        val nextJoined = profile.joinedCommunityIds - community.id
                        repository.updateSafetyAndSavedState(currentUserId, mapOf("joinedCommunityIds" to nextJoined))
                        _snackbarEvents.tryEmit(
                            if (isJoined) "Left ${community.name}" else "Cancelled join request for ${community.name}"
                        )
                    }
                }
            }.onFailure { err ->
                Log.e(TAG, "toggleJoinCommunity failed for ${community.id}", err)
                _snackbarEvents.tryEmit(
                    err.localizedMessage ?: "Couldn't update community membership. Please try again."
                )
            }
        }
    }

    fun respondToCommunityJoinRequest(communityId: String, requesterKey: String, approve: Boolean) {
        val repo = communityRepository ?: return
        viewModelScope.launch {
            repo.respondToJoinRequest(communityId, requesterKey, approve).onSuccess {
                _snackbarEvents.tryEmit(if (approve) "Approved join request!" else "Declined join request.")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not update join request.")
            }
        }
    }

    fun claimCommunityReward(
        communityId: String,
        rewardId: String,
        isMission: Boolean,
        rewardTitle: String,
        coinReward: Long,
        reputationReward: Long = 0L
    ) {
        val repo = communityRepository ?: return
        viewModelScope.launch {
            repo.claimCommunityRewardAtomic(
                communityId = communityId,
                rewardId = rewardId,
                isMission = isMission,
                rewardTitle = rewardTitle,
                coinReward = coinReward,
                reputationReward = reputationReward
            ).onSuccess { coinsAwarded ->
                _snackbarEvents.tryEmit("Claimed +$coinsAwarded Creator Coins for $rewardTitle!")
            }.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not claim community reward.")
            }
        }
    }

    fun publishCommunityPost(
        communityId: String,
        postType: String,
        text: String,
        mediaKey: String = "",
        pollQuestion: String = "",
        pollOptions: List<String> = emptyList(),
        eventTitle: String = "",
        eventDateLabel: String = "",
        pollDurationHours: Long = 0L,
        channelName: String = "General",
        eventType: String = "Q_AND_A",
        eventDurationMinutes: Long = 60L,
        eventRewardCoins: Long = 100L,
        eventRules: String = "",
        allowMultipleChoice: Boolean = false
    ) {
        val profile = currentProfile() ?: return
        val repo = communityRepository ?: return
        val community = communities.value.firstOrNull { it.id == communityId }
            ?: _fetchedActiveCommunity.value?.takeIf { it.id == communityId }
            ?: return
        if (postType == "POLL") {
            val pollErr = CreatorEcosystemEngine.validateCommunityPoll(pollQuestion, pollOptions)
            if (pollErr != null) {
                _snackbarEvents.tryEmit(pollErr)
                return
            }
        }
        val effectiveText = if (postType == "EVENT" && eventTitle.isNotBlank()) {
            if (text.isBlank()) eventTitle else "$eventTitle\n$text"
        } else text
        val role = community.roleFor(currentUserId)?.id ?: "MEMBER"
        viewModelScope.launch {
            repo.publishCommunityPost(
                community = community,
                authorHandle = profile.username,
                authorDisplayName = profile.displayName.ifBlank { profile.username },
                authorRole = role,
                postType = postType,
                text = effectiveText,
                mediaKey = mediaKey,
                mediaType = if (mediaKey.isNotBlank()) "PHOTO" else "NONE",
                pollQuestion = pollQuestion,
                pollOptions = pollOptions,
                pollDurationHours = pollDurationHours,
                eventTimeLabel = eventDateLabel,
                channelName = channelName,
                eventType = eventType,
                eventDurationMinutes = eventDurationMinutes,
                eventRewardCoins = eventRewardCoins,
                eventRules = eventRules,
                allowMultipleChoice = allowMultipleChoice
            ).onSuccess {
                val label = when (postType) {
                    "POLL" -> "Poll published to ${community.name}!"
                    "EVENT" -> "Event launched in ${community.name}!"
                    else -> "Published to ${community.name}!"
                }
                _snackbarEvents.tryEmit(label)
                // Gently spark living audience reactions shortly after publishing so healthy communities respond naturally
                kotlinx.coroutines.delay(2_200L)
                val activePid = ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId)
                tickSingleLivingCommunityInternal(
                    repo = repo,
                    comm = community,
                    isCurrentlyOpen = _activeCommunityId.value == communityId,
                    activeProfileId = activePid,
                    nowMs = System.currentTimeMillis()
                )
            }.onFailure { err ->
                _snackbarEvents.tryEmit(CreatorEcosystemEngine.userSafeErrorMessage(err, "Could not post to community."))
            }
        }
    }

    fun toggleLikeCommunityPost(communityId: String, postId: String, @Suppress("UNUSED_PARAMETER") currentlyLiked: Boolean) {
        val post = activeCommunityPosts.value.firstOrNull { it.id == postId } ?: return
        viewModelScope.launch {
            communityRepository?.toggleLikeCommunityPost(communityId, post)
        }
    }

    fun commentOnCommunityPost(communityId: String, postId: String, commentText: String) {
        val profile = currentProfile() ?: return
        if (commentText.isBlank()) return
        val post = activeCommunityPosts.value.firstOrNull { it.id == postId } ?: return
        viewModelScope.launch {
            communityRepository?.addCommentToCommunityPost(communityId, post, profile.username, commentText)
        }
    }

    fun voteCommunityPoll(communityId: String, post: CommunityPost, optionIndex: Int) {
        viewModelScope.launch {
            communityRepository?.voteCommunityPoll(communityId, post, optionIndex)?.onSuccess {
                _snackbarEvents.tryEmit("Vote recorded!")
            }?.onFailure { err ->
                _snackbarEvents.tryEmit(err.localizedMessage ?: "Could not record vote.")
            }
        }
    }

    fun reportOrHideCommunityPost(communityId: String, postId: String, hideForModeration: Boolean) {
        val post = activeCommunityPosts.value.firstOrNull { it.id == postId } ?: return
        viewModelScope.launch {
            communityRepository?.reportOrHideCommunityPost(communityId, post, hideForModeration)
            _snackbarEvents.tryEmit(if (hideForModeration) "Post hidden by moderator." else "Community post reported for review.")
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
        coverBannerPreset: String? = null,
        coverOffsetY: Double? = null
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
                "profileLayout" to profileLayout
                // Blue Tick verifiedBadge is strictly application/admin-only and never client-toggled
            )
            if (coverBannerPreset != null) {
                fields["coverBannerPreset"] = coverBannerPreset.take(300)
            }
            if (coverOffsetY != null) {
                fields["coverOffsetY"] = coverOffsetY.coerceIn(0.0, 1.0)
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
