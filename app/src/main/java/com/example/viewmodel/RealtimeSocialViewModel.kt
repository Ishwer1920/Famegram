package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiChatRepository
import com.example.data.AiStreamEvent
import com.example.data.RealtimeSocialRepository
import com.example.engine.CelebrityCatalog
import com.example.engine.LiveAudienceSimulationEngine
import com.example.engine.LiveAudienceState
import com.example.engine.LiveGrowthConfig
import com.example.engine.LiveGrowthPhase
import com.example.engine.LiveQuickReaction
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.model.CallSession
import com.example.model.ChatMessage
import com.example.model.DirectoryPersona
import com.example.model.GroupChatThread
import com.example.model.LiveChatMessage
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import com.example.webrtc.CallConnectionPhase
import com.example.webrtc.LiveStreamQuality
import com.example.webrtc.RealtimeMediaConfig
import com.example.webrtc.RealtimeSessionEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val RT_STOP_TIMEOUT_MS = 5_000L

data class FloatingLiveReaction(
    val id: Long,
    val reaction: LiveQuickReaction
)

data class PostLiveSummaryState(
    val sessionId: String,
    val settlementKey: String,
    val title: String,
    val category: String,
    val coverMediaKey: String,
    val linkedCommunityId: String,
    val linkedCommunityName: String,
    val durationSeconds: Long,
    val uniqueViewers: Long,
    val peakConcurrentViewers: Long,
    val avgConcurrentViewers: Long,
    val totalComments: Long,
    val totalReactions: Long,
    val newFollowersGained: Long,
    val newCommunityMembersGained: Long,
    val simulatedGiftsCount: Long,
    val simulatedGiftCoins: Long,
    val confirmedRevenueCoins: Long,
    val retentionPct: Int,
    val endedAtEpochMs: Long
)

data class ActiveLiveUiState(
    val sessionId: String? = null,
    val title: String = "",
    val category: String = "Just Chatting",
    val audience: String = "PUBLIC",
    val coverMediaKey: String = "preset_studio",
    val linkedCommunityId: String = "",
    val linkedCommunityName: String = "",
    val isStarting: Boolean = false,
    val startError: String? = null,
    val isLive: Boolean = false,
    val cameraEnabled: Boolean = false,
    val micEnabled: Boolean = false,
    val useFrontCamera: Boolean = true,
    val slowChatEnabled: Boolean = false,
    val realViewerCount: Long = 0L,
    val simulatedViewerCount: Long = 0L,
    val uniqueViewers: Long = 0L,
    val peakConcurrentViewers: Long = 0L,
    val avgConcurrentViewers: Long = 0L,
    val totalComments: Long = 0L,
    val simulatedGiftsCount: Long = 0L,
    val simulatedGiftCoins: Long = 0L,
    val simulatedPeakTarget: Long = 0L,
    val configuredViewerCap: Long = LiveAudienceSimulationEngine.DEFAULT_MAX_CONCURRENT_VIEWERS,
    val audienceTierLabel: String = "Rising Creator",
    val audiencePhaseLabel: String = LiveGrowthPhase.STARTING.label,
    val discoveryBoostLabel: String = "Standard Discovery",
    val likeCount: Long = 0L,
    val floatingReactions: List<FloatingLiveReaction> = emptyList(),
    val guestRequestHandles: List<String> = emptyList(),
    val activeGuests: List<DirectoryPersona> = emptyList(),
    val mutedHandles: Set<String> = emptySet(),
    val pinnedCommentText: String = "",
    val liveGoalLabel: String = "",
    val liveGoalTarget: Long = 0L,
    val activeLivePollQuestion: String = "",
    val activeLivePollOptions: List<String> = emptyList(),
    val activeLivePollVotes: List<Long> = emptyList(),
    val userVotedLivePollIndex: Int? = null,
    val elapsedSeconds: Long = 0L,
    val quality: LiveStreamQuality = LiveStreamQuality.AUTO_HD,
    val transportNotice: String = RealtimeMediaConfig.humanReadableTransportNotice(),
    val postLiveSummary: PostLiveSummaryState? = null
)

data class ActiveCallUiState(
    val callId: String? = null,
    val peer: DirectoryPersona? = null,
    val callType: String = "VIDEO", // VOICE or VIDEO
    val direction: String = "OUTGOING", // OUTGOING or INCOMING
    val phase: CallConnectionPhase = CallConnectionPhase.RINGING,
    val micMuted: Boolean = false,
    val cameraEnabled: Boolean = true,
    val useFrontCamera: Boolean = true,
    val speakerEnabled: Boolean = true,
    val durationSeconds: Long = 0L,
    val transportNotice: String = RealtimeMediaConfig.humanReadableTransportNotice()
)

data class GroupAiUiState(
    val groupId: String? = null,
    val responderName: String = "",
    val isStreaming: Boolean = false,
    val streamingText: String = "",
    val errorMessage: String? = null,
    val lastFailedPrompt: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class RealtimeSocialViewModel(
    private val repository: RealtimeSocialRepository,
    private val aiChatRepository: AiChatRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _activeLive = MutableStateFlow(ActiveLiveUiState())
    val activeLive: StateFlow<ActiveLiveUiState> = _activeLive.asStateFlow()

    private val _activeCall = MutableStateFlow<ActiveCallUiState?>(null)
    val activeCall: StateFlow<ActiveCallUiState?> = _activeCall.asStateFlow()

    private val _activeGroupId = MutableStateFlow<String?>(null)
    val activeGroupId: StateFlow<String?> = _activeGroupId.asStateFlow()

    private val _groupAiStates = MutableStateFlow<Map<String, GroupAiUiState>>(emptyMap())
    val activeGroupAiState: StateFlow<GroupAiUiState> = combine(
        _activeGroupId,
        _groupAiStates
    ) { gid, states ->
        if (gid == null) GroupAiUiState() else states[gid] ?: GroupAiUiState(groupId = gid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(RT_STOP_TIMEOUT_MS), GroupAiUiState())

    private var liveLoopJob: Job? = null
    private var callTimerJob: Job? = null
    private val groupAiJobs = mutableMapOf<String, Job>()
    private var lastPlayerLiveChatMs: Long = 0L
    private var reactionSeq: Long = 0L

    private val _activeProfileId = MutableStateFlow(com.example.engine.ProfileIsolationEngine.PRIMARY_PROFILE_ID)

    fun syncActiveProfileId(profileId: String) {
        val normalized = com.example.engine.ProfileIsolationEngine.normalizeProfileId(profileId)
        if (_activeProfileId.value != normalized) {
            _activeProfileId.value = normalized
            _activeLive.value = ActiveLiveUiState()
            _activeCall.value = null
            _activeGroupId.value = null
        }
    }

    val liveSessions: StateFlow<List<LiveStreamSession>> = combine(
        repository.observeLiveSessions(currentUserId),
        _activeProfileId
    ) { list, pid ->
        list.filter { com.example.engine.ProfileIsolationEngine.belongsToActiveProfile(it.profileId, pid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(RT_STOP_TIMEOUT_MS), emptyList())

    val activeLiveChat: StateFlow<List<LiveChatMessage>> = _activeLive
        .flatMapLatest { state ->
            val sid = state.sessionId
            if (sid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeLiveChat(currentUserId, sid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(RT_STOP_TIMEOUT_MS), emptyList())

    val callHistory: StateFlow<List<CallSession>> = combine(
        repository.observeCallHistory(currentUserId),
        _activeProfileId
    ) { list, pid ->
        list.filter { com.example.engine.ProfileIsolationEngine.belongsToActiveProfile(it.profileId, pid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(RT_STOP_TIMEOUT_MS), emptyList())

    val groupChats: StateFlow<List<GroupChatThread>> = combine(
        repository.observeGroupChats(currentUserId),
        _activeProfileId
    ) { list, pid ->
        list.filter { com.example.engine.ProfileIsolationEngine.belongsToActiveProfile(it.profileId, pid) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(RT_STOP_TIMEOUT_MS), emptyList())

    val activeGroupMessages: StateFlow<List<ChatMessage>> = _activeGroupId
        .flatMapLatest { gid ->
            if (gid.isNullOrBlank()) flowOf(emptyList())
            else repository.observeGroupMessages(currentUserId, gid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(RT_STOP_TIMEOUT_MS), emptyList())

    // --- GO LIVE CONTROLS ---

    fun clearLiveStartError() {
        _activeLive.update { it.copy(startError = null) }
    }

    fun dismissPostLiveSummary() {
        _activeLive.update { it.copy(postLiveSummary = null) }
    }

    fun startLiveStream(
        profile: PlayerProfile,
        title: String,
        category: String,
        audience: String,
        coverMediaKey: String,
        cameraEnabled: Boolean,
        micEnabled: Boolean,
        useFrontCamera: Boolean,
        adminViewerCap: Long = LiveAudienceSimulationEngine.DEFAULT_MAX_CONCURRENT_VIEWERS,
        adminGrowthScaleFactor: Double = 1.0,
        linkedCommunityId: String = "",
        linkedCommunityName: String = "",
        linkedCommunityMembers: Long = 0L,
        initialGoalLabel: String = "",
        initialGoalTarget: Long = 0L
    ) {
        // Prevent duplicate live sessions
        val curState = _activeLive.value
        if (curState.isLive || curState.isStarting) return

        val titleError = com.example.engine.CreatorEcosystemEngine.validateLiveTitle(title)
        if (titleError != null) {
            _activeLive.update { it.copy(startError = titleError) }
            _events.tryEmit(titleError)
            return
        }
        val cleanTitle = title.trim()
        _activeLive.update { it.copy(isStarting = true, startError = null, postLiveSummary = null) }

        viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val offer = RealtimeSessionEngine.createLocalSignalingOfferPayload(
                sessionId = "live_${nowMs}",
                mediaType = "LIVE_BROADCAST",
                cameraEnabled = cameraEnabled,
                micEnabled = micEnabled
            )
            val session = LiveStreamSession(
                userId = currentUserId,
                profileId = com.example.engine.ProfileIsolationEngine.normalizeProfileId(profile.activeProfileId),
                hostUsername = profile.username,
                hostDisplayName = profile.displayName,
                hostAvatarKey = profile.avatarPreset,
                title = cleanTitle,
                category = category,
                audience = audience,
                coverMediaKey = coverMediaKey,
                linkedCommunityId = linkedCommunityId,
                linkedCommunityName = linkedCommunityName,
                status = "LIVE",
                cameraEnabled = cameraEnabled,
                micEnabled = micEnabled,
                usingFrontCamera = useFrontCamera,
                viewerCount = 0L,
                simulatedViewerCount = 0L,
                likeCount = 0L,
                transportMode = RealtimeMediaConfig.transportModeLabel(),
                signalingOffer = offer,
                startedAtEpochMs = nowMs
            )
            val effectiveCap = minOf(profile.liveViewerCap, adminViewerCap).coerceIn(
                LiveAudienceSimulationEngine.MIN_CONFIGURABLE_CAP,
                LiveAudienceSimulationEngine.DEFAULT_MAX_CONCURRENT_VIEWERS
            )
            val activeTier = QuotaAndLoyaltyEngine.resolveActiveTier(profile)
            val growthConfig = LiveGrowthConfig(
                followerCount = profile.followerCount,
                reputation = profile.reputation,
                category = category,
                subscriptionTier = activeTier,
                configuredGlobalCap = effectiveCap,
                adminGrowthScaleFactor = adminGrowthScaleFactor,
                seed = nowMs,
                linkedCommunityMembers = linkedCommunityMembers
            )
            // STRICT RULE: Every live stream starts at 0 concurrent viewers
            val initialAudienceState = LiveAudienceSimulationEngine.createInitialState(growthConfig)
            val discoveryLabel = when (activeTier) {
                com.example.engine.SubscriptionTier.FREE -> "Organic Discovery"
                com.example.engine.SubscriptionTier.BASIC -> "Basic Discovery Boost (${"%.2f".format(initialAudienceState.discoveryBoosterMultiplier)}x)"
                com.example.engine.SubscriptionTier.PRO -> "Pro Discovery Boost (${"%.2f".format(initialAudienceState.discoveryBoosterMultiplier)}x)"
                com.example.engine.SubscriptionTier.MAX -> "Max Discovery Boost (${"%.2f".format(initialAudienceState.discoveryBoosterMultiplier)}x)"
            }
            val res = repository.createLiveSession(currentUserId, session)
            res.onSuccess { sessionId ->
                _activeLive.value = ActiveLiveUiState(
                    sessionId = sessionId,
                    title = cleanTitle,
                    category = category,
                    audience = audience,
                    coverMediaKey = coverMediaKey,
                    linkedCommunityId = linkedCommunityId,
                    linkedCommunityName = linkedCommunityName,
                    isStarting = false,
                    startError = null,
                    isLive = true,
                    cameraEnabled = cameraEnabled,
                    micEnabled = micEnabled,
                    useFrontCamera = useFrontCamera,
                    slowChatEnabled = false,
                    realViewerCount = 0L,
                    simulatedViewerCount = 0L,
                    uniqueViewers = 0L,
                    peakConcurrentViewers = 0L,
                    avgConcurrentViewers = 0L,
                    totalComments = 0L,
                    simulatedGiftsCount = 0L,
                    simulatedGiftCoins = 0L,
                    simulatedPeakTarget = initialAudienceState.targetSessionCeiling,
                    configuredViewerCap = effectiveCap,
                    audienceTierLabel = initialAudienceState.tierLabel,
                    audiencePhaseLabel = initialAudienceState.phase.label,
                    discoveryBoostLabel = discoveryLabel,
                    likeCount = 0L,
                    floatingReactions = emptyList(),
                    guestRequestHandles = emptyList(),
                    activeGuests = emptyList(),
                    liveGoalLabel = initialGoalLabel.trim().take(60),
                    liveGoalTarget = initialGoalTarget.coerceAtLeast(0L),
                    elapsedSeconds = 0L,
                    quality = LiveStreamQuality.AUTO_HD,
                    postLiveSummary = null
                )
                repository.appendLiveChatMessage(
                    userId = currentUserId,
                    sessionId = sessionId,
                    msg = LiveChatMessage(
                        userId = currentUserId,
                        senderHandle = "famegram",
                        senderName = "FameGram Live",
                        avatarColorHex = "#D9733F",
                        text = buildString {
                            append("Live started at 0 viewers ($audience • ${initialAudienceState.tierLabel}).")
                            if (linkedCommunityName.isNotBlank()) append(" Notifying $linkedCommunityName!")
                        },
                        messageType = "SYSTEM",
                        isSimulatedAccount = false
                    )
                )
                startLiveSessionLoop(sessionId, growthConfig, initialAudienceState, cleanTitle, category, linkedCommunityName)
            }.onFailure { err ->
                val msg = com.example.engine.CreatorEcosystemEngine.userSafeErrorMessage(err, "Could not start live stream. Please try again.")
                _activeLive.update { it.copy(isStarting = false, isLive = false, startError = msg) }
                _events.tryEmit(msg)
            }
        }
    }

    private fun startLiveSessionLoop(
        sessionId: String,
        growthConfig: LiveGrowthConfig,
        initialState: LiveAudienceState,
        streamTitle: String,
        category: String,
        linkedCommunityName: String
    ) {
        liveLoopJob?.cancel()
        liveLoopJob = viewModelScope.launch {
            val simCast = CelebrityCatalog.DIRECTORY.shuffled().take(14)
            val rng = kotlin.random.Random(growthConfig.seed xor 0x51A7L)
            var audienceState = initialState
            var simIdx = 0
            var secondsSinceLastChat = 0L
            var cumulativeViewerSeconds = 0L
            var prevViewers = 0L

            while (_activeLive.value.isLive && _activeLive.value.sessionId == sessionId) {
                delay(1_000L)
                val cur = _activeLive.value
                secondsSinceLastChat++

                // Realistic non-linear seeded growth starting from 0 (aggregate counter only)
                audienceState = LiveAudienceSimulationEngine.advanceOneSecond(audienceState, growthConfig)
                val nextSec = audienceState.elapsedSeconds
                val nextSimulatedViewers = audienceState.currentSimulatedViewers
                val inflow = (nextSimulatedViewers - prevViewers).coerceAtLeast(0L)
                val churnAdditions = if (nextSimulatedViewers > 15L && nextSec % 5L == 0L) {
                    (nextSimulatedViewers * 0.025).toLong().coerceAtLeast(1L)
                } else 0L
                val nextUnique = maxOf(cur.uniqueViewers + inflow + churnAdditions, nextSimulatedViewers)
                val nextPeak = maxOf(cur.peakConcurrentViewers, nextSimulatedViewers)
                cumulativeViewerSeconds += nextSimulatedViewers
                val nextAvg = (cumulativeViewerSeconds / nextSec.coerceAtLeast(1L)).coerceAtMost(nextPeak)
                prevViewers = nextSimulatedViewers

                val chatInterval = LiveAudienceSimulationEngine.simulatedChatIntervalSeconds(
                    currentViewers = nextSimulatedViewers,
                    slowChatEnabled = cur.slowChatEnabled
                )

                val likeDelta = LiveAudienceSimulationEngine.computeReactionLikeBurst(nextSimulatedViewers)
                val nextLikes = cur.likeCount + likeDelta

                // Advance active live poll votes organically if host started a poll
                val updatedPollVotes = if (cur.activeLivePollOptions.size >= 2 && nextSimulatedViewers > 0L && nextSec % 3L == 0L) {
                    val voteBurst = (kotlin.math.ln(nextSimulatedViewers.toDouble() + 2.0) * 1.4).toLong().coerceIn(1L, 180L)
                    cur.activeLivePollVotes.mapIndexed { idx, v ->
                        val share = if (idx == 0) 0.48 else (0.52 / (cur.activeLivePollOptions.size - 1).coerceAtLeast(1))
                        v + (voteBurst * share * rng.nextDouble(0.7, 1.3)).toLong().coerceAtLeast(0L)
                    }
                } else {
                    cur.activeLivePollVotes
                }

                // Roll occasional simulated gift
                val giftRoll = if (nextSec % 6L == 0L) {
                    LiveAudienceSimulationEngine.rollSimulatedGift(nextSimulatedViewers, rng)
                } else null
                val nextGiftsCount = cur.simulatedGiftsCount + (if (giftRoll != null) 1L else 0L)
                val nextGiftCoins = cur.simulatedGiftCoins + (giftRoll?.second ?: 0L)

                if (nextSimulatedViewers > 0L && secondsSinceLastChat >= chatInterval && simCast.isNotEmpty()) {
                    secondsSinceLastChat = 0L
                    val persona = simCast[simIdx % simCast.size]
                    if (persona.handle !in cur.mutedHandles) {
                        val pickedReaction = LiveAudienceSimulationEngine.pickSimulatedReaction(category, persona)
                        val isJoinEvent = simIdx % 4 == 0
                        val msgText = when {
                            giftRoll != null -> "Sent ${giftRoll.first} (+${giftRoll.second} Sim Coins) 🎁"
                            isJoinEvent -> "${persona.name} joined the live (Sim)"
                            else -> "${LiveAudienceSimulationEngine.buildContextualLiveComment(streamTitle, category, linkedCommunityName, nextSimulatedViewers, simIdx)} ${pickedReaction.emoji}"
                        }
                        val nextRequests = if (!isJoinEvent && simIdx == 5 && persona.handle !in cur.guestRequestHandles) {
                            cur.guestRequestHandles + persona.handle
                        } else {
                            cur.guestRequestHandles
                        }
                        val nextFloating = (cur.floatingReactions + FloatingLiveReaction(++reactionSeq, pickedReaction))
                            .takeLast(8)
                        val commentIncrement = if (isJoinEvent) 0L else 1L

                        _activeLive.value = cur.copy(
                            elapsedSeconds = nextSec,
                            simulatedViewerCount = nextSimulatedViewers,
                            uniqueViewers = nextUnique,
                            peakConcurrentViewers = nextPeak,
                            avgConcurrentViewers = nextAvg,
                            totalComments = cur.totalComments + commentIncrement,
                            simulatedGiftsCount = nextGiftsCount,
                            simulatedGiftCoins = nextGiftCoins,
                            audiencePhaseLabel = audienceState.phase.label,
                            likeCount = nextLikes,
                            floatingReactions = nextFloating,
                            guestRequestHandles = nextRequests,
                            activeLivePollVotes = updatedPollVotes
                        )
                        repository.appendLiveChatMessage(
                            userId = currentUserId,
                            sessionId = sessionId,
                            msg = LiveChatMessage(
                                userId = currentUserId,
                                senderHandle = persona.handle,
                                senderName = persona.name,
                                avatarColorHex = persona.avatarColorHex,
                                text = msgText,
                                messageType = if (giftRoll != null) "GIFT" else if (isJoinEvent) "JOIN" else "CHAT",
                                isSimulatedAccount = true
                            )
                        )
                        repository.updateLiveSession(
                            currentUserId,
                            sessionId,
                            mapOf(
                                "simulatedViewerCount" to nextSimulatedViewers,
                                "uniqueViewers" to nextUnique,
                                "peakConcurrentViewers" to nextPeak,
                                "avgConcurrentViewers" to nextAvg,
                                "likeCount" to nextLikes,
                                "totalComments" to (cur.totalComments + commentIncrement),
                                "simulatedGiftsCount" to nextGiftsCount,
                                "simulatedGiftCoins" to nextGiftCoins,
                                "guestRequestCount" to nextRequests.size.toLong()
                            )
                        )
                    } else {
                        _activeLive.value = cur.copy(
                            elapsedSeconds = nextSec,
                            simulatedViewerCount = nextSimulatedViewers,
                            uniqueViewers = nextUnique,
                            peakConcurrentViewers = nextPeak,
                            avgConcurrentViewers = nextAvg,
                            simulatedGiftsCount = nextGiftsCount,
                            simulatedGiftCoins = nextGiftCoins,
                            audiencePhaseLabel = audienceState.phase.label,
                            likeCount = nextLikes,
                            activeLivePollVotes = updatedPollVotes
                        )
                    }
                    simIdx++
                } else {
                    _activeLive.value = cur.copy(
                        elapsedSeconds = nextSec,
                        simulatedViewerCount = nextSimulatedViewers,
                        uniqueViewers = nextUnique,
                        peakConcurrentViewers = nextPeak,
                        avgConcurrentViewers = nextAvg,
                        simulatedGiftsCount = nextGiftsCount,
                        simulatedGiftCoins = nextGiftCoins,
                        audiencePhaseLabel = audienceState.phase.label,
                        likeCount = nextLikes,
                        activeLivePollVotes = updatedPollVotes
                    )
                }
            }
        }
    }

    fun pinLiveComment(text: String) {
        val clean = text.trim().take(120)
        _activeLive.update { it.copy(pinnedCommentText = clean) }
    }

    fun clearPinnedLiveComment() {
        _activeLive.update { it.copy(pinnedCommentText = "") }
    }

    fun setLiveGoal(label: String, target: Long) {
        val clean = label.trim().take(60)
        _activeLive.update { it.copy(liveGoalLabel = clean, liveGoalTarget = target.coerceAtLeast(10L)) }
    }

    fun startLivePoll(question: String, options: List<String>) {
        val cleanOptions = options.map { it.trim().take(50) }.filter { it.isNotBlank() }.distinct().take(4)
        if (question.trim().length < 3 || cleanOptions.size < 2) {
            _events.tryEmit("Enter a poll question and at least 2 options.")
            return
        }
        _activeLive.update {
            it.copy(
                activeLivePollQuestion = question.trim().take(100),
                activeLivePollOptions = cleanOptions,
                activeLivePollVotes = List(cleanOptions.size) { 0L },
                userVotedLivePollIndex = null
            )
        }
        _events.tryEmit("Live poll launched!")
    }

    fun voteLivePoll(optionIndex: Int) {
        _activeLive.update { cur ->
            if (cur.userVotedLivePollIndex != null || optionIndex !in cur.activeLivePollOptions.indices) cur
            else {
                val updated = cur.activeLivePollVotes.toMutableList()
                updated[optionIndex] = updated[optionIndex] + 1L
                cur.copy(activeLivePollVotes = updated, userVotedLivePollIndex = optionIndex)
            }
        }
    }

    fun closeLivePoll() {
        _activeLive.update {
            it.copy(
                activeLivePollQuestion = "",
                activeLivePollOptions = emptyList(),
                activeLivePollVotes = emptyList(),
                userVotedLivePollIndex = null
            )
        }
    }

    fun toggleSlowChatMode() {
        val cur = _activeLive.value
        val next = !cur.slowChatEnabled
        _activeLive.value = cur.copy(slowChatEnabled = next)
        cur.sessionId?.let { sid ->
            viewModelScope.launch {
                repository.updateLiveSession(currentUserId, sid, mapOf("slowChatEnabled" to next))
                repository.appendLiveChatMessage(
                    userId = currentUserId,
                    sessionId = sid,
                    msg = LiveChatMessage(
                        userId = currentUserId,
                        senderHandle = "famegram",
                        senderName = "Moderation",
                        avatarColorHex = "#D9733F",
                        text = if (next) {
                            "Slow Chat Mode enabled (8s cooldown & calmer AI chat pace)."
                        } else {
                            "Slow Chat Mode disabled. Live chat returned to normal speed."
                        },
                        messageType = "SYSTEM",
                        isSimulatedAccount = false
                    )
                )
            }
        }
    }

    fun toggleLiveCamera() {
        val cur = _activeLive.value
        val next = !cur.cameraEnabled
        _activeLive.value = cur.copy(cameraEnabled = next)
        cur.sessionId?.let { sid ->
            viewModelScope.launch {
                repository.updateLiveSession(currentUserId, sid, mapOf("cameraEnabled" to next))
            }
        }
    }

    fun toggleLiveMic() {
        val cur = _activeLive.value
        val next = !cur.micEnabled
        _activeLive.value = cur.copy(micEnabled = next)
        cur.sessionId?.let { sid ->
            viewModelScope.launch {
                repository.updateLiveSession(currentUserId, sid, mapOf("micEnabled" to next))
            }
        }
    }

    fun flipLiveCamera() {
        val cur = _activeLive.value
        val next = !cur.useFrontCamera
        _activeLive.value = cur.copy(useFrontCamera = next)
        cur.sessionId?.let { sid ->
            viewModelScope.launch {
                repository.updateLiveSession(currentUserId, sid, mapOf("usingFrontCamera" to next))
            }
        }
    }

    fun sendLiveComment(profile: PlayerProfile, text: String) {
        val clean = text.trim()
        val cur = _activeLive.value
        val sid = cur.sessionId ?: return
        if (clean.isEmpty()) return

        val nowMs = System.currentTimeMillis()
        val cooldownSec = LiveAudienceSimulationEngine.remainingSlowChatCooldownSeconds(
            slowChatEnabled = cur.slowChatEnabled,
            lastMessageEpochMs = lastPlayerLiveChatMs,
            nowEpochMs = nowMs
        )
        if (cooldownSec > 0L) {
            _events.tryEmit("Slow Chat Mode active — wait ${cooldownSec}s before sending another message.")
            return
        }
        lastPlayerLiveChatMs = nowMs

        viewModelScope.launch {
            repository.appendLiveChatMessage(
                userId = currentUserId,
                sessionId = sid,
                msg = LiveChatMessage(
                    userId = currentUserId,
                    senderHandle = profile.username,
                    senderName = profile.displayName,
                    avatarColorHex = "#D9733F",
                    text = clean,
                    messageType = "CHAT",
                    isSimulatedAccount = false
                )
            )
        }
    }

    fun sendLiveQuickReaction(reaction: LiveQuickReaction) {
        val cur = _activeLive.value
        val sid = cur.sessionId ?: return
        val nextLikes = cur.likeCount + 1L
        val nextFloating = (cur.floatingReactions + FloatingLiveReaction(++reactionSeq, reaction)).takeLast(10)
        _activeLive.value = cur.copy(
            likeCount = nextLikes,
            floatingReactions = nextFloating
        )
        viewModelScope.launch {
            repository.updateLiveSession(currentUserId, sid, mapOf("likeCount" to nextLikes))
        }
    }

    fun sendLiveHeartReaction() {
        sendLiveQuickReaction(LiveQuickReaction.HEART)
    }

    fun inviteGuestToLive(persona: DirectoryPersona) {
        val cur = _activeLive.value
        val sid = cur.sessionId ?: return
        if (cur.activeGuests.any { it.id == persona.id }) return
        val updatedGuests = (cur.activeGuests + persona).take(5)
        val remainingReqs = cur.guestRequestHandles.filterNot { it == persona.handle }
        _activeLive.value = cur.copy(
            activeGuests = updatedGuests,
            guestRequestHandles = remainingReqs
        )
        viewModelScope.launch {
            repository.updateLiveSession(
                currentUserId,
                sid,
                mapOf(
                    "guestHandles" to updatedGuests.map { it.handle },
                    "guestRequestCount" to remainingReqs.size.toLong()
                )
            )
            repository.appendLiveChatMessage(
                userId = currentUserId,
                sessionId = sid,
                msg = LiveChatMessage(
                    userId = currentUserId,
                    senderHandle = persona.handle,
                    senderName = persona.name,
                    avatarColorHex = persona.avatarColorHex,
                    text = "${persona.name} joined the stage as a live guest (Simulated)",
                    messageType = "SYSTEM",
                    isSimulatedAccount = true
                )
            )
        }
    }

    fun removeGuestFromLive(personaId: String) {
        val cur = _activeLive.value
        val sid = cur.sessionId ?: return
        val updated = cur.activeGuests.filterNot { it.id == personaId }
        _activeLive.value = cur.copy(activeGuests = updated)
        viewModelScope.launch {
            repository.updateLiveSession(currentUserId, sid, mapOf("guestHandles" to updated.map { it.handle }))
        }
    }

    fun muteLiveViewer(handle: String) {
        val cur = _activeLive.value
        val sid = cur.sessionId ?: return
        val nextMuted = cur.mutedHandles + handle
        _activeLive.value = cur.copy(mutedHandles = nextMuted)
        viewModelScope.launch {
            repository.updateLiveSession(currentUserId, sid, mapOf("mutedHandles" to nextMuted.toList()))
            _events.tryEmit("@$handle muted from this live chat.")
        }
    }

    fun endLiveStream(
        onSettleRewards: (PostLiveSummaryState) -> Unit = {}
    ) {
        liveLoopJob?.cancel()
        val cur = _activeLive.value
        val sid = cur.sessionId
        if (!cur.isLive || sid == null) {
            _activeLive.value = ActiveLiveUiState()
            return
        }
        val endedAt = System.currentTimeMillis()
        val settlement = LiveAudienceSimulationEngine.computeLiveSettlementMetrics(
            durationSeconds = cur.elapsedSeconds.coerceAtLeast(1L),
            uniqueViewers = cur.uniqueViewers,
            peakConcurrentViewers = cur.peakConcurrentViewers,
            avgConcurrentViewers = cur.avgConcurrentViewers,
            totalComments = cur.totalComments,
            totalReactions = cur.likeCount,
            simulatedGiftsCount = cur.simulatedGiftsCount,
            simulatedGiftCoins = cur.simulatedGiftCoins,
            hasLinkedCommunity = cur.linkedCommunityId.isNotBlank()
        )
        val settlementKey = "live_settle_${sid}_$endedAt"
        val summary = PostLiveSummaryState(
            sessionId = sid,
            settlementKey = settlementKey,
            title = cur.title,
            category = cur.category,
            coverMediaKey = cur.coverMediaKey,
            linkedCommunityId = cur.linkedCommunityId,
            linkedCommunityName = cur.linkedCommunityName,
            durationSeconds = settlement.durationSeconds,
            uniqueViewers = settlement.uniqueViewers,
            peakConcurrentViewers = settlement.peakConcurrentViewers,
            avgConcurrentViewers = settlement.avgConcurrentViewers,
            totalComments = settlement.totalComments,
            totalReactions = settlement.totalReactions,
            newFollowersGained = settlement.newFollowersGained,
            newCommunityMembersGained = settlement.newCommunityMembersGained,
            simulatedGiftsCount = settlement.simulatedGiftsCount,
            simulatedGiftCoins = settlement.simulatedGiftCoins,
            confirmedRevenueCoins = settlement.confirmedRevenueCoins,
            retentionPct = settlement.retentionPct,
            endedAtEpochMs = endedAt
        )

        _activeLive.value = ActiveLiveUiState(postLiveSummary = summary)
        onSettleRewards(summary)

        viewModelScope.launch {
            repository.updateLiveSession(
                currentUserId,
                sid,
                mapOf(
                    "status" to "ENDED",
                    "endedAtEpochMs" to endedAt,
                    "durationSeconds" to settlement.durationSeconds,
                    "uniqueViewers" to settlement.uniqueViewers,
                    "peakConcurrentViewers" to settlement.peakConcurrentViewers,
                    "avgConcurrentViewers" to settlement.avgConcurrentViewers,
                    "totalComments" to settlement.totalComments,
                    "likeCount" to settlement.totalReactions,
                    "newFollowersGained" to settlement.newFollowersGained,
                    "newCommunityMembersGained" to settlement.newCommunityMembersGained,
                    "simulatedGiftsCount" to settlement.simulatedGiftsCount,
                    "simulatedGiftCoins" to settlement.simulatedGiftCoins,
                    "confirmedRevenueCoins" to settlement.confirmedRevenueCoins,
                    "retentionPct" to settlement.retentionPct,
                    "revenueSettled" to true,
                    "settlementKey" to settlementKey
                )
            )
            _events.tryEmit("Live stream ended — summary ready!")
        }
    }

    // --- VOICE & VIDEO CALLING ---

    fun startOutgoingCall(peer: DirectoryPersona, callType: String) {
        callTimerJob?.cancel()
        val isVideo = callType == "VIDEO"
        viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val offer = RealtimeSessionEngine.createLocalSignalingOfferPayload(
                sessionId = "call_${nowMs}",
                mediaType = callType,
                cameraEnabled = isVideo,
                micEnabled = true
            )
            val session = CallSession(
                userId = currentUserId,
                peerId = peer.id,
                peerName = peer.name,
                peerHandle = peer.handle,
                peerAvatarHex = peer.avatarColorHex,
                callType = callType,
                direction = "OUTGOING",
                status = "RINGING",
                sdpOffer = offer,
                transportMode = RealtimeMediaConfig.transportModeLabel(),
                isSimulatedPeer = true,
                startedAtEpochMs = nowMs
            )
            val res = repository.createCallSession(currentUserId, session)
            val callId = res.getOrNull() ?: "local_$nowMs"
            _activeCall.value = ActiveCallUiState(
                callId = callId,
                peer = peer,
                callType = callType,
                direction = "OUTGOING",
                phase = CallConnectionPhase.RINGING,
                micMuted = false,
                cameraEnabled = isVideo,
                useFrontCamera = true,
                speakerEnabled = isVideo,
                durationSeconds = 0L
            )
            // Advance through signaling phases cleanly
            callTimerJob = viewModelScope.launch {
                delay(1_800L)
                updateCallPhase(callId, CallConnectionPhase.CONNECTING)
                delay(1_200L)
                updateCallPhase(callId, CallConnectionPhase.CONNECTED)
                while (_activeCall.value?.callId == callId && _activeCall.value?.phase == CallConnectionPhase.CONNECTED) {
                    delay(1_000L)
                    _activeCall.value = _activeCall.value?.let { it.copy(durationSeconds = it.durationSeconds + 1L) }
                }
            }
        }
    }

    fun simulateIncomingCall(peer: DirectoryPersona, callType: String = "VIDEO") {
        callTimerJob?.cancel()
        viewModelScope.launch {
            val nowMs = System.currentTimeMillis()
            val session = CallSession(
                userId = currentUserId,
                peerId = peer.id,
                peerName = peer.name,
                peerHandle = peer.handle,
                peerAvatarHex = peer.avatarColorHex,
                callType = callType,
                direction = "INCOMING",
                status = "RINGING",
                transportMode = RealtimeMediaConfig.transportModeLabel(),
                isSimulatedPeer = true,
                startedAtEpochMs = nowMs
            )
            val callId = repository.createCallSession(currentUserId, session).getOrNull() ?: "in_$nowMs"
            _activeCall.value = ActiveCallUiState(
                callId = callId,
                peer = peer,
                callType = callType,
                direction = "INCOMING",
                phase = CallConnectionPhase.RINGING,
                cameraEnabled = callType == "VIDEO",
                speakerEnabled = callType == "VIDEO"
            )
        }
    }

    fun acceptIncomingCall() {
        val cur = _activeCall.value ?: return
        val callId = cur.callId ?: return
        callTimerJob?.cancel()
        callTimerJob = viewModelScope.launch {
            updateCallPhase(callId, CallConnectionPhase.CONNECTING)
            delay(800L)
            updateCallPhase(callId, CallConnectionPhase.CONNECTED)
            while (_activeCall.value?.callId == callId && _activeCall.value?.phase == CallConnectionPhase.CONNECTED) {
                delay(1_000L)
                _activeCall.value = _activeCall.value?.let { it.copy(durationSeconds = it.durationSeconds + 1L) }
            }
        }
    }

    fun declineOrEndCall() {
        callTimerJob?.cancel()
        val cur = _activeCall.value ?: return
        val callId = cur.callId
        val finalStatus = when {
            cur.direction == "INCOMING" && cur.phase == CallConnectionPhase.RINGING -> "DECLINED"
            cur.durationSeconds == 0L && cur.phase == CallConnectionPhase.RINGING -> "MISSED"
            else -> "ENDED"
        }
        _activeCall.value = null
        if (callId != null && !callId.startsWith("local_") && !callId.startsWith("in_")) {
            viewModelScope.launch {
                repository.updateCallSession(
                    currentUserId,
                    callId,
                    mapOf(
                        "status" to finalStatus,
                        "durationSeconds" to cur.durationSeconds,
                        "endedAtEpochMs" to System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun toggleCallMic() {
        _activeCall.value = _activeCall.value?.let { it.copy(micMuted = !it.micMuted) }
    }

    fun toggleCallCamera() {
        _activeCall.value = _activeCall.value?.let { it.copy(cameraEnabled = !it.cameraEnabled) }
    }

    fun flipCallCamera() {
        _activeCall.value = _activeCall.value?.let { it.copy(useFrontCamera = !it.useFrontCamera) }
    }

    fun toggleCallSpeaker() {
        _activeCall.value = _activeCall.value?.let { it.copy(speakerEnabled = !it.speakerEnabled) }
    }

    private suspend fun updateCallPhase(callId: String, phase: CallConnectionPhase) {
        _activeCall.value = _activeCall.value?.copy(phase = phase)
        if (!callId.startsWith("local_") && !callId.startsWith("in_")) {
            repository.updateCallSession(currentUserId, callId, mapOf("status" to phase.name))
        }
    }

    // --- GROUP CHATS ---

    fun openGroupChat(groupId: String) {
        _activeGroupId.value = groupId
    }

    fun closeGroupChat() {
        _activeGroupId.value = null
    }

    fun createGroupChat(name: String, members: List<DirectoryPersona>, onCreated: (String) -> Unit = {}) {
        if (members.isEmpty()) {
            _events.tryEmit("Select at least one participant for the group.")
            return
        }
        viewModelScope.launch {
            val group = GroupChatThread(
                userId = currentUserId,
                name = name.trim().ifBlank { "Creator Squad" },
                avatarColorHex = members.first().avatarColorHex,
                adminUserId = currentUserId,
                memberIds = members.map { it.id },
                memberNames = members.map { it.name },
                lastMessage = "Group created with ${members.size} creator(s)"
            )
            repository.createGroupChat(currentUserId, group).onSuccess { gid ->
                _events.tryEmit("Group '${group.name}' created!")
                openGroupChat(gid)
                onCreated(gid)
            }.onFailure {
                _events.tryEmit("Could not create group chat.")
            }
        }
    }

    fun addMemberToGroup(group: GroupChatThread, persona: DirectoryPersona) {
        if (persona.id in group.memberIds) return
        viewModelScope.launch {
            repository.updateGroupChat(
                currentUserId,
                group.id,
                mapOf(
                    "memberIds" to (group.memberIds + persona.id),
                    "memberNames" to (group.memberNames + persona.name)
                )
            )
            _events.tryEmit("Added ${persona.name} to ${group.name}")
        }
    }

    fun removeMemberFromGroup(group: GroupChatThread, personaId: String) {
        val idx = group.memberIds.indexOf(personaId)
        if (idx < 0) return
        val nextIds = group.memberIds.filterNot { it == personaId }
        val nextNames = group.memberNames.filterIndexed { i, _ -> i != idx }
        viewModelScope.launch {
            repository.updateGroupChat(
                currentUserId,
                group.id,
                mapOf("memberIds" to nextIds, "memberNames" to nextNames)
            )
            _events.tryEmit("Participant removed from ${group.name}")
        }
    }

    private fun updateGroupAiState(groupId: String, transform: (GroupAiUiState) -> GroupAiUiState) {
        _groupAiStates.update { cur ->
            val prev = cur[groupId] ?: GroupAiUiState(groupId = groupId)
            cur + (groupId to transform(prev).copy(groupId = groupId))
        }
    }

    fun sendGroupMessage(
        group: GroupChatThread,
        profile: PlayerProfile,
        text: String,
        messageType: String = "TEXT",
        mediaUri: String = "",
        voiceDurationSec: Long = 0L,
        isRetry: Boolean = false
    ) {
        val clean = text.trim()
        if (clean.isEmpty() && mediaUri.isBlank()) return
        val promptText = clean.ifBlank {
            if (messageType == "VOICE") "Voice message (${voiceDurationSec}s)" else "Shared media"
        }

        if (_groupAiStates.value[group.id]?.isStreaming == true && !isRetry) return
        if (isRetry) {
            groupAiJobs.remove(group.id)?.cancel()
        }

        val job = viewModelScope.launch {
            val historySnapshot = if (_activeGroupId.value == group.id) activeGroupMessages.value else emptyList()
            if (!isRetry) {
                repository.appendGroupMessage(
                    userId = currentUserId,
                    groupId = group.id,
                    sender = "PLAYER",
                    senderName = profile.displayName,
                    text = promptText,
                    messageType = messageType,
                    mediaUri = mediaUri,
                    voiceDurationSec = voiceDurationSec
                )
            }

            // Pick a group member persona to respond authentically via Gemini Firebase AI Logic
            val responder = group.memberIds.mapNotNull { CelebrityCatalog.findById(it) }.firstOrNull()
                ?: return@launch

            updateGroupAiState(group.id) {
                GroupAiUiState(
                    groupId = group.id,
                    responderName = responder.name,
                    isStreaming = true,
                    streamingText = "",
                    errorMessage = null,
                    lastFailedPrompt = null
                )
            }

            var receivedTerminal = false
            try {
                val groupContext = "This is a FameGram group chat named '${group.name}' with members: ${group.memberNames.joinToString(", ")}. Reply naturally to the player as ${responder.name}."
                aiChatRepository.streamPersonaReply(
                    persona = responder,
                    playerProfile = profile,
                    relationshipLevel = 35L,
                    recentHistory = historySnapshot,
                    userMessage = promptText,
                    extraContext = groupContext
                ).collect { event ->
                    when (event) {
                        is AiStreamEvent.Delta -> {
                            updateGroupAiState(group.id) {
                                it.copy(
                                    responderName = responder.name,
                                    isStreaming = true,
                                    streamingText = event.accumulatedText,
                                    errorMessage = null
                                )
                            }
                        }
                        is AiStreamEvent.Completed -> {
                            receivedTerminal = true
                            repository.appendGroupMessage(
                                userId = currentUserId,
                                groupId = group.id,
                                sender = "AI",
                                senderName = responder.name,
                                text = event.finalText
                            )
                            updateGroupAiState(group.id) { GroupAiUiState(groupId = group.id) }
                        }
                        is AiStreamEvent.Error -> {
                            receivedTerminal = true
                            updateGroupAiState(group.id) {
                                GroupAiUiState(
                                    groupId = group.id,
                                    responderName = responder.name,
                                    isStreaming = false,
                                    streamingText = "",
                                    errorMessage = event.message,
                                    lastFailedPrompt = promptText
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                receivedTerminal = true
                updateGroupAiState(group.id) {
                    GroupAiUiState(
                        groupId = group.id,
                        responderName = responder.name,
                        isStreaming = false,
                        streamingText = "",
                        errorMessage = AiChatRepository.humanReadableAiError(e),
                        lastFailedPrompt = promptText
                    )
                }
            } finally {
                groupAiJobs.remove(group.id)
                if (!receivedTerminal && _groupAiStates.value[group.id]?.isStreaming == true) {
                    updateGroupAiState(group.id) {
                        GroupAiUiState(
                            groupId = group.id,
                            responderName = responder.name,
                            isStreaming = false,
                            streamingText = "",
                            errorMessage = "AI reply ended unexpectedly. Tap Retry.",
                            lastFailedPrompt = promptText
                        )
                    }
                }
            }
        }
        groupAiJobs[group.id] = job
    }

    // --- POST EDITING & STORY ARCHIVE/POLLS ---

    fun editOwnPost(
        postId: String,
        caption: String,
        location: String,
        altText: String,
        audience: String,
        commentsHidden: Boolean
    ) {
        viewModelScope.launch {
            repository.editPostDetails(currentUserId, postId, caption, location, altText, audience, commentsHidden)
                .onSuccess { _events.tryEmit("Post updated!") }
                .onFailure { _events.tryEmit("Failed to update post.") }
        }
    }

    fun archiveOwnStory(storyId: String) {
        viewModelScope.launch {
            repository.updateStoryArchiveOrHighlight(currentUserId, storyId, archived = true)
                .onSuccess { _events.tryEmit("Story saved to Archive!") }
        }
    }

    fun addStoryToHighlight(storyId: String, title: String) {
        viewModelScope.launch {
            repository.updateStoryArchiveOrHighlight(currentUserId, storyId, highlightTitle = title.trim().ifBlank { "Highlights" })
                .onSuccess { _events.tryEmit("Added to Story Highlights!") }
        }
    }

    fun voteOnStoryPoll(storyId: String, currentVotes: List<Long>, optionIndex: Int) {
        val mutable = currentVotes.toMutableList()
        while (mutable.size <= optionIndex) mutable.add(0L)
        mutable[optionIndex] = mutable[optionIndex] + 1L
        viewModelScope.launch {
            repository.updateStoryArchiveOrHighlight(currentUserId, storyId, pollVotes = mutable)
        }
    }

    override fun onCleared() {
        liveLoopJob?.cancel()
        callTimerJob?.cancel()
        groupAiJobs.values.forEach { it.cancel() }
        groupAiJobs.clear()
        super.onCleared()
    }
}
