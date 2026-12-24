package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.PlayerProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

/**
 * Persistent on-device Guest Mode state (Phase 2).
 *
 * NOTE: Firebase Anonymous Authentication (`signInAnonymously()`) is unprovisioned on this
 * backend environment, so Guest Mode persists locally via SharedPreferences with a stable
 * `guest_<uuid>` identity and supports safe upgrade/migration into a verified Google account
 * without overwriting or duplicating existing cloud accounts.
 */
data class GuestSessionData(
    val active: Boolean = false,
    val guestId: String = "",
    val displayName: String = "Guest Creator",
    val username: String = "guest_creator",
    val bio: String = "Exploring FameGram in Guest Mode.",
    val avatarPreset: String = "preset_studio",
    val coverBannerPreset: String = "preset_travel",
    val countryRegion: String = "India",
    val interests: List<String> = emptyList(),
    val contentPreferences: List<String> = emptyList(),
    val onboardingCompleted: Boolean = false,
    val onboardingStep: Long = 0L,
    val darkMode: Boolean = true,
    val privateAccount: Boolean = false,
    val followerCount: Long = 0L,
    val followingIds: List<String> = emptyList(),
    val coins: Long = 50L,
    val reputation: Long = 10L,
    val isPremium: Boolean = false,
    val subscriptionTier: String = "FREE",
    val premiumSource: String = "NONE",
    val premiumExpiresAtEpochMs: Long = 0L,
    val difficultyMode: String = "NORMAL",
    val momentumScore: Int = 65,
    val streakDays: Int = 1,
    val lastPostEpochMs: Long = 0L,
    val lastDecayCheckEpochMs: Long = 0L,
    val recentEventsJson: String = "",
    val equippedProfileFrameId: String = "",
    val profileFrameColor: String = "",
    val profileFrameAnimationSpeed: Float = 1.0f,
    val profileFrameAnimationIntensity: Float = 1.0f,
    val metricsHistoryJson: String = "",
    val recentPostTimestampsCsv: String = "",
    val numberDisplayMode: String = "ANALOG"
) {
    fun toPlayerProfile(): PlayerProfile = PlayerProfile(
        id = guestId,
        userId = guestId,
        username = username,
        displayName = displayName,
        bio = bio,
        category = if (isPremium) "Pro Creator" else "Creator",
        avatarPreset = avatarPreset,
        coverBannerPreset = coverBannerPreset,
        darkMode = darkMode,
        privateAccount = privateAccount,
        followerCount = followerCount,
        followingCount = followingIds.size.toLong(),
        coins = coins,
        reputation = reputation,
        onboardingCompleted = onboardingCompleted,
        onboardingStep = onboardingStep,
        countryRegion = countryRegion,
        interests = interests,
        contentPreferences = contentPreferences,
        followingIds = followingIds,
        growthHistory = listOf(0L, followerCount).distinct(),
        isPremium = isPremium,
        subscriptionTier = if (isPremium) subscriptionTier.ifBlank { "PRO" } else "FREE",
        premiumSubscriptionStatus = if (isPremium) "ACTIVE" else "NONE",
        premiumSource = if (isPremium) premiumSource.ifBlank { "REDEEM_CODE" } else "NONE",
        premiumExpiresAtEpochMs = premiumExpiresAtEpochMs,
        equippedProfileFrameId = equippedProfileFrameId,
        profileFrameColor = profileFrameColor,
        profileFrameAnimationSpeed = profileFrameAnimationSpeed,
        profileFrameAnimationIntensity = profileFrameAnimationIntensity
    )
}

enum class GuestMigrationDecision {
    CREATE_NEW_CLOUD_FROM_GUEST,
    KEEP_EXISTING_CLOUD_ACCOUNT,
    MERGE_GUEST_PROFILE_INTO_CLOUD
}

object GuestMigrationPlanner {
    /**
     * Pure helper determining whether a Google UID already has a cloud account and
     * building the safe non-destructive field map for migration.
     */
    fun buildMigrationFields(
        guest: GuestSessionData,
        existingCloudProfile: PlayerProfile?,
        decision: GuestMigrationDecision
    ): Map<String, Any> {
        return when (decision) {
            GuestMigrationDecision.KEEP_EXISTING_CLOUD_ACCOUNT -> emptyMap()
            GuestMigrationDecision.CREATE_NEW_CLOUD_FROM_GUEST,
            GuestMigrationDecision.MERGE_GUEST_PROFILE_INTO_CLOUD -> {
                val mergedInterests = ((existingCloudProfile?.interests ?: emptyList()) + guest.interests)
                    .distinct()
                    .take(15)
                val mergedPrefs = ((existingCloudProfile?.contentPreferences ?: emptyList()) + guest.contentPreferences)
                    .distinct()
                    .take(10)
                val safeHandle = guest.username.trim().lowercase()
                    .replace(Regex("[^a-z0-9._]"), "")
                    .take(30)
                    .ifBlank { existingCloudProfile?.username ?: "new_creator" }
                val safeName = guest.displayName.trim().take(50)
                    .ifBlank { existingCloudProfile?.displayName ?: "New Creator" }

                mapOf(
                    "displayName" to safeName,
                    "username" to safeHandle,
                    "bio" to guest.bio.trim().take(200),
                    "avatarPreset" to guest.avatarPreset.ifBlank { "preset_studio" },
                    "coverBannerPreset" to guest.coverBannerPreset.ifBlank { "preset_travel" },
                    "countryRegion" to guest.countryRegion.ifBlank { "India" },
                    "darkMode" to guest.darkMode,
                    "privateAccount" to guest.privateAccount,
                    "interests" to mergedInterests,
                    "contentPreferences" to mergedPrefs,
                    "onboardingCompleted" to (guest.onboardingCompleted || (existingCloudProfile?.onboardingCompleted == true)),
                    "onboardingStep" to maxOf(guest.onboardingStep, existingCloudProfile?.onboardingStep ?: 0L)
                )
            }
        }
    }
}

class GuestSessionManager(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    private val _session = MutableStateFlow(loadFromPrefs())
    val session: StateFlow<GuestSessionData> = _session.asStateFlow()

    fun startOrResumeGuestSession(): GuestSessionData {
        val current = loadFromPrefs()
        val guestId = current.guestId.ifBlank { "guest_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
        val handle = current.username.ifBlank { "guest_${guestId.takeLast(5)}" }
        val updated = current.copy(
            active = true,
            guestId = guestId,
            username = handle
        )
        saveToPrefs(updated)
        _session.value = updated
        return updated
    }

    fun updateGuestProfile(
        displayName: String = _session.value.displayName,
        username: String = _session.value.username,
        bio: String = _session.value.bio,
        avatarPreset: String = _session.value.avatarPreset,
        countryRegion: String = _session.value.countryRegion,
        privateAccount: Boolean = _session.value.privateAccount,
        interests: List<String> = _session.value.interests,
        contentPreferences: List<String> = _session.value.contentPreferences,
        onboardingStep: Long = _session.value.onboardingStep,
        onboardingCompleted: Boolean = _session.value.onboardingCompleted
    ) {
        val cleanHandle = username.trim().lowercase().replace(Regex("[^a-z0-9._]"), "")
            .take(30)
            .ifBlank { _session.value.username.ifBlank { "guest_creator" } }
        val updated = _session.value.copy(
            active = true,
            displayName = displayName.trim().take(50).ifBlank { "Guest Creator" },
            username = cleanHandle,
            bio = bio.trim().take(200),
            avatarPreset = avatarPreset.ifBlank { "preset_studio" },
            countryRegion = countryRegion.ifBlank { "India" },
            privateAccount = privateAccount,
            interests = interests.distinct().take(15),
            contentPreferences = contentPreferences.distinct().take(10),
            onboardingStep = onboardingStep,
            onboardingCompleted = onboardingCompleted
        )
        saveToPrefs(updated)
        _session.value = updated
    }

    fun toggleGuestDarkMode(dark: Boolean) {
        val updated = _session.value.copy(darkMode = dark)
        saveToPrefs(updated)
        _session.value = updated
    }

    fun toggleGuestFollow(personaId: String) {
        val cur = _session.value
        val next = if (personaId in cur.followingIds) {
            cur.followingIds - personaId
        } else {
            (cur.followingIds + personaId).distinct().take(50)
        }
        val updated = cur.copy(followingIds = next)
        saveToPrefs(updated)
        _session.value = updated
    }

    fun unlockPro(expiresAtEpochMs: Long, source: String = "REDEEM_CODE") {
        val updated = _session.value.copy(
            isPremium = true,
            subscriptionTier = "MAX",
            premiumSource = source,
            premiumExpiresAtEpochMs = expiresAtEpochMs
        )
        saveToPrefs(updated)
        _session.value = updated
    }

    fun updateEquippedFrame(
        frameId: String,
        customTintHex: String = "",
        speed: Float = 1.0f,
        intensity: Float = 1.0f
    ) {
        val updated = _session.value.copy(
            equippedProfileFrameId = frameId.trim(),
            profileFrameColor = customTintHex.trim(),
            profileFrameAnimationSpeed = speed.coerceIn(0.6f, 1.6f),
            profileFrameAnimationIntensity = intensity.coerceIn(0.5f, 1.4f)
        )
        saveToPrefs(updated)
        _session.value = updated
    }

    fun addFollowers(delta: Long) {
        if (delta == 0L) return
        val cur = _session.value
        val nextCount = (cur.followerCount + delta).coerceAtLeast(0L)
        val repDelta = if (delta > 0L) (delta / 5L).coerceAtLeast(1L) else -(kotlin.math.abs(delta) / 8L).coerceAtLeast(1L)
        val updated = cur.copy(
            followerCount = nextCount,
            reputation = (cur.reputation + repDelta).coerceIn(0L, 100_000L)
        )
        saveToPrefs(updated)
        _session.value = updated
    }

    fun addCoins(delta: Long) {
        if (delta == 0L) return
        val cur = _session.value
        val updated = cur.copy(coins = (cur.coins + delta).coerceAtLeast(0L))
        saveToPrefs(updated)
        _session.value = updated
    }

    fun setDifficultyMode(modeId: String) {
        val normalized = if (modeId.equals("HARDCORE", ignoreCase = true)) "HARDCORE" else "NORMAL"
        val updated = _session.value.copy(difficultyMode = normalized)
        saveToPrefs(updated)
        _session.value = updated
    }

    fun setNumberDisplayMode(modeId: String) {
        val normalized = if (modeId.equals("DIGITAL", ignoreCase = true)) "DIGITAL" else "ANALOG"
        com.example.core.NumberDisplayFormatter.setModeById(normalized)
        val updated = _session.value.copy(numberDisplayMode = normalized)
        saveToPrefs(updated)
        _session.value = updated
    }

    fun applyFollowerOutcome(
        newFollowerCount: Long,
        newMomentumScore: Int,
        newStreakDays: Int = _session.value.streakDays,
        lastPostEpochMs: Long = _session.value.lastPostEpochMs,
        lastDecayCheckEpochMs: Long = _session.value.lastDecayCheckEpochMs,
        event: com.example.engine.FollowerEvent? = null
    ) {
        val cur = _session.value
        val existingEvents = com.example.engine.FollowerEvent.decodeList(cur.recentEventsJson)
        val nextEvents = if (event != null) {
            listOf(event) + existingEvents.filterNot { it.id == event.id }
        } else {
            existingEvents
        }.take(25)
        val repShift = ((newFollowerCount - cur.followerCount) / 6L)
        val updated = cur.copy(
            followerCount = newFollowerCount.coerceAtLeast(0L),
            reputation = (cur.reputation + repShift).coerceIn(0L, 100_000L),
            momentumScore = newMomentumScore.coerceIn(0, 100),
            streakDays = newStreakDays.coerceIn(0, 365),
            lastPostEpochMs = lastPostEpochMs,
            lastDecayCheckEpochMs = lastDecayCheckEpochMs,
            recentEventsJson = com.example.engine.FollowerEvent.encodeList(nextEvents)
        )
        saveToPrefs(updated)
        _session.value = updated
    }

    fun touchDecayCheck(nowEpochMs: Long = System.currentTimeMillis()) {
        val cur = _session.value
        val updated = cur.copy(
            lastDecayCheckEpochMs = nowEpochMs,
            lastPostEpochMs = if (cur.lastPostEpochMs <= 0L) nowEpochMs else cur.lastPostEpochMs
        )
        saveToPrefs(updated)
        _session.value = updated
    }

    fun recordMetricEvent(
        connectionsDelta: Long = 0L,
        sparksDelta: Long = 0L,
        echoesDelta: Long = 0L,
        amplifyDelta: Long = 0L,
        reachDelta: Long = 0L,
        isNegative: Boolean = false,
        timestampEpochMs: Long = System.currentTimeMillis()
    ) {
        if (connectionsDelta == 0L && sparksDelta == 0L && echoesDelta == 0L &&
            amplifyDelta == 0L && reachDelta == 0L && !isNegative
        ) return
        val cur = _session.value
        val existing = com.example.engine.MetricSnapshot.decodeList(cur.metricsHistoryJson)
        val snap = com.example.engine.MetricSnapshot(
            timestampEpochMs = timestampEpochMs,
            connectionsDelta = connectionsDelta,
            sparksDelta = sparksDelta,
            echoesDelta = echoesDelta,
            amplifyDelta = amplifyDelta,
            reachDelta = reachDelta,
            isNegative = isNegative
        )
        val encoded = com.example.engine.MetricSnapshot.encodeList(existing + snap)
        val updated = cur.copy(metricsHistoryJson = encoded)
        saveToPrefs(updated)
        _session.value = updated
    }

    fun recordPostPublished(timestampEpochMs: Long = System.currentTimeMillis()) {
        val cur = _session.value
        val nextCsv = com.example.engine.PerformanceAnalyticsEngine.appendPostTimestamp(
            existingCsv = cur.recentPostTimestampsCsv,
            timestampEpochMs = timestampEpochMs
        )
        val updated = cur.copy(recentPostTimestampsCsv = nextCsv)
        saveToPrefs(updated)
        _session.value = updated
    }

    fun deactivateKeepingData() {
        val updated = _session.value.copy(active = false)
        saveToPrefs(updated)
        _session.value = updated
    }

    fun clearGuestSession() {
        prefs.edit().clear().apply()
        _session.value = GuestSessionData(active = false)
    }

    private fun loadFromPrefs(): GuestSessionData {
        val active = prefs.getBoolean(KEY_ACTIVE, false)
        val guestId = prefs.getString(KEY_GUEST_ID, "").orEmpty()
        return GuestSessionData(
            active = active && guestId.isNotBlank(),
            guestId = guestId,
            displayName = prefs.getString(KEY_DISPLAY_NAME, "Creator").orEmpty().ifBlank { "Creator" },
            username = prefs.getString(KEY_USERNAME, "new_creator").orEmpty().ifBlank { "new_creator" },
            bio = prefs.getString(KEY_BIO, "Creating on FameGram.").orEmpty(),
            avatarPreset = prefs.getString(KEY_AVATAR, "preset_studio").orEmpty().ifBlank { "preset_studio" },
            coverBannerPreset = prefs.getString(KEY_COVER, "preset_travel").orEmpty().ifBlank { "preset_travel" },
            countryRegion = prefs.getString(KEY_COUNTRY, "India").orEmpty().ifBlank { "India" },
            interests = prefs.getString(KEY_INTERESTS, "").orEmpty().split("|").filter { it.isNotBlank() },
            contentPreferences = prefs.getString(KEY_PREFS, "").orEmpty().split("|").filter { it.isNotBlank() },
            onboardingCompleted = prefs.getBoolean(KEY_ONBOARDING_DONE, false),
            onboardingStep = prefs.getLong(KEY_ONBOARDING_STEP, 0L),
            darkMode = prefs.getBoolean(KEY_DARK_MODE, true),
            privateAccount = prefs.getBoolean(KEY_PRIVATE, false),
            followerCount = prefs.getLong(KEY_FOLLOWERS, 0L),
            followingIds = prefs.getString(KEY_FOLLOWING, "").orEmpty().split("|").filter { it.isNotBlank() },
            coins = prefs.getLong(KEY_COINS, 50L),
            reputation = prefs.getLong(KEY_REP, 10L),
            isPremium = prefs.getBoolean(KEY_IS_PREMIUM, false),
            subscriptionTier = prefs.getString(KEY_SUB_TIER, "FREE").orEmpty().ifBlank { "FREE" },
            premiumSource = prefs.getString(KEY_PREMIUM_SOURCE, "NONE").orEmpty().ifBlank { "NONE" },
            premiumExpiresAtEpochMs = prefs.getLong(KEY_PREMIUM_EXPIRY, 0L),
            difficultyMode = prefs.getString(KEY_DIFFICULTY_MODE, "NORMAL").orEmpty().ifBlank { "NORMAL" },
            momentumScore = prefs.getInt(KEY_MOMENTUM, 65).coerceIn(0, 100),
            streakDays = prefs.getInt(KEY_STREAK_DAYS, 1).coerceIn(0, 365),
            lastPostEpochMs = prefs.getLong(KEY_LAST_POST_MS, 0L),
            lastDecayCheckEpochMs = prefs.getLong(KEY_LAST_DECAY_MS, 0L),
            recentEventsJson = prefs.getString(KEY_EVENTS_JSON, "").orEmpty(),
            equippedProfileFrameId = prefs.getString(KEY_FRAME_ID, "").orEmpty(),
            profileFrameColor = prefs.getString(KEY_FRAME_COLOR, "").orEmpty(),
            profileFrameAnimationSpeed = prefs.getFloat(KEY_FRAME_SPEED, 1.0f).coerceIn(0.6f, 1.6f),
            profileFrameAnimationIntensity = prefs.getFloat(KEY_FRAME_INTENSITY, 1.0f).coerceIn(0.5f, 1.4f),
            metricsHistoryJson = prefs.getString(KEY_METRICS_JSON, "").orEmpty(),
            recentPostTimestampsCsv = prefs.getString(KEY_POST_TIMESTAMPS_CSV, "").orEmpty(),
            numberDisplayMode = prefs.getString(KEY_NUMBER_DISPLAY_MODE, "ANALOG").orEmpty().ifBlank { "ANALOG" }
        )
    }

    private fun saveToPrefs(data: GuestSessionData) {
        prefs.edit()
            .putBoolean(KEY_ACTIVE, data.active)
            .putString(KEY_GUEST_ID, data.guestId)
            .putString(KEY_DISPLAY_NAME, data.displayName)
            .putString(KEY_USERNAME, data.username)
            .putString(KEY_BIO, data.bio)
            .putString(KEY_AVATAR, data.avatarPreset)
            .putString(KEY_COVER, data.coverBannerPreset)
            .putString(KEY_COUNTRY, data.countryRegion)
            .putString(KEY_INTERESTS, data.interests.joinToString("|"))
            .putString(KEY_PREFS, data.contentPreferences.joinToString("|"))
            .putBoolean(KEY_ONBOARDING_DONE, data.onboardingCompleted)
            .putLong(KEY_ONBOARDING_STEP, data.onboardingStep)
            .putBoolean(KEY_DARK_MODE, data.darkMode)
            .putBoolean(KEY_PRIVATE, data.privateAccount)
            .putLong(KEY_FOLLOWERS, data.followerCount)
            .putString(KEY_FOLLOWING, data.followingIds.joinToString("|"))
            .putLong(KEY_COINS, data.coins)
            .putLong(KEY_REP, data.reputation)
            .putBoolean(KEY_IS_PREMIUM, data.isPremium)
            .putString(KEY_SUB_TIER, data.subscriptionTier)
            .putString(KEY_PREMIUM_SOURCE, data.premiumSource)
            .putLong(KEY_PREMIUM_EXPIRY, data.premiumExpiresAtEpochMs)
            .putString(KEY_DIFFICULTY_MODE, data.difficultyMode)
            .putInt(KEY_MOMENTUM, data.momentumScore)
            .putInt(KEY_STREAK_DAYS, data.streakDays)
            .putLong(KEY_LAST_POST_MS, data.lastPostEpochMs)
            .putLong(KEY_LAST_DECAY_MS, data.lastDecayCheckEpochMs)
            .putString(KEY_EVENTS_JSON, data.recentEventsJson)
            .putString(KEY_FRAME_ID, data.equippedProfileFrameId)
            .putString(KEY_FRAME_COLOR, data.profileFrameColor)
            .putFloat(KEY_FRAME_SPEED, data.profileFrameAnimationSpeed)
            .putFloat(KEY_FRAME_INTENSITY, data.profileFrameAnimationIntensity)
            .putString(KEY_METRICS_JSON, data.metricsHistoryJson)
            .putString(KEY_POST_TIMESTAMPS_CSV, data.recentPostTimestampsCsv)
            .putString(KEY_NUMBER_DISPLAY_MODE, data.numberDisplayMode)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "famegram_guest_session_v1"
        private const val KEY_ACTIVE = "active"
        private const val KEY_GUEST_ID = "guest_id"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_USERNAME = "username"
        private const val KEY_BIO = "bio"
        private const val KEY_AVATAR = "avatar"
        private const val KEY_COVER = "cover"
        private const val KEY_COUNTRY = "country"
        private const val KEY_INTERESTS = "interests"
        private const val KEY_PREFS = "content_prefs"
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_ONBOARDING_STEP = "onboarding_step"
        private const val KEY_DARK_MODE = "dark_mode"
        private const val KEY_PRIVATE = "private_account"
        private const val KEY_FOLLOWERS = "followers"
        private const val KEY_FOLLOWING = "following"
        private const val KEY_COINS = "coins"
        private const val KEY_REP = "reputation"
        private const val KEY_IS_PREMIUM = "is_premium"
        private const val KEY_SUB_TIER = "subscription_tier"
        private const val KEY_PREMIUM_SOURCE = "premium_source"
        private const val KEY_PREMIUM_EXPIRY = "premium_expiry"
        private const val KEY_DIFFICULTY_MODE = "difficulty_mode"
        private const val KEY_MOMENTUM = "momentum_score"
        private const val KEY_STREAK_DAYS = "streak_days"
        private const val KEY_LAST_POST_MS = "last_post_ms"
        private const val KEY_LAST_DECAY_MS = "last_decay_ms"
        private const val KEY_EVENTS_JSON = "recent_events_json"
        private const val KEY_FRAME_ID = "equipped_frame_id"
        private const val KEY_FRAME_COLOR = "frame_color"
        private const val KEY_FRAME_SPEED = "frame_speed"
        private const val KEY_FRAME_INTENSITY = "frame_intensity"
        private const val KEY_METRICS_JSON = "metrics_history_json"
        private const val KEY_POST_TIMESTAMPS_CSV = "recent_post_timestamps_csv"
        private const val KEY_NUMBER_DISPLAY_MODE = "number_display_mode"
    }
}
