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
    val reputation: Long = 10L
) {
    fun toPlayerProfile(): PlayerProfile = PlayerProfile(
        id = guestId,
        userId = guestId,
        username = username,
        displayName = displayName,
        bio = bio,
        category = "Guest Creator",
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
        growthHistory = listOf(0L, followerCount).distinct()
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
            displayName = prefs.getString(KEY_DISPLAY_NAME, "Guest Creator").orEmpty().ifBlank { "Guest Creator" },
            username = prefs.getString(KEY_USERNAME, "guest_creator").orEmpty().ifBlank { "guest_creator" },
            bio = prefs.getString(KEY_BIO, "Exploring FameGram in Guest Mode.").orEmpty(),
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
            reputation = prefs.getLong(KEY_REP, 10L)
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
    }
}
