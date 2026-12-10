package com.example.engine

import com.example.model.CreatorProfileSlot

/**
 * Coordinates single creator identity deletion, explicit username confirmation,
 * and local switcher visibility filtering without affecting the parent account or subscriptions.
 */
object IdentityDeletionCoordinator {

    enum class IdentityActionStatus {
        IDLE,
        SWITCHING_BEFORE_DELETE,
        DELETING_CLOUD_DATA,
        COMPLETED,
        ERROR
    }

    data class IdentityDeletionUiState(
        val status: IdentityActionStatus = IdentityActionStatus.IDLE,
        val message: String = "",
        val errorMessage: String? = null
    )

    /**
     * Requires the user to explicitly type the identity's username (with or without leading '@')
     * before permanent identity deletion is enabled.
     */
    fun isExplicitConfirmationValid(typedInput: String, targetUsername: String): Boolean {
        val cleanTarget = targetUsername.trim().removePrefix("@").lowercase()
        val cleanTyped = typedInput.trim().removePrefix("@").lowercase()
        return cleanTarget.isNotBlank() && cleanTyped == cleanTarget
    }

    /**
     * Filters creator identities for the quick switcher while always keeping the currently
     * active identity visible.
     */
    fun filterVisibleIdentities(
        allProfiles: List<CreatorProfileSlot>,
        locallyHiddenIds: Set<String>,
        activeProfileId: String
    ): List<CreatorProfileSlot> {
        val normalizedActive = activeProfileId.ifBlank { "primary" }
        return allProfiles.filter { slot ->
            slot.id == normalizedActive || slot.id !in locallyHiddenIds
        }
    }
}
