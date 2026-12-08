package com.example.engine

/**
 * FameGram 7.0 — Smart Activity Center & Messages 4.0 Engine (Phase 7):
 *
 * - Aggregates high-volume likes/comments/follows/mentions into clean readable digest items
 *   instead of flooding the user with thousands of individual rows.
 * - Supports category filtering, notification preference toggles, and deterministic deep links.
 * - Provides Messages 4.0 inbox filtering (All / Unread / Pinned / Requests / Archived),
 *   emoji reaction toggling, and strict Simulated vs Real conversation labeling.
 */
object SmartActivityEngine {

    enum class ActivityCategory(val id: String, val label: String) {
        ALL("ALL", "All"),
        ENGAGEMENT("ENGAGEMENT", "Likes & Comments"),
        FOLLOWS("FOLLOWS", "Followers"),
        COMMUNITIES("COMMUNITIES", "Communities"),
        LIVE("LIVE", "Live"),
        COLLABS_AND_BRANDS("COLLABS_BRANDS", "Collabs & Brands"),
        AWARDS_AND_MILESTONES("AWARDS", "Awards")
    }

    data class RawActivityEvent(
        val id: String,
        val category: ActivityCategory,
        val actionType: String, // LIKE, COMMENT, FOLLOW, MENTION, COMMUNITY, LIVE, COLLAB, AWARD
        val targetEntityId: String,
        val targetLabel: String,
        val actorHandle: String,
        val count: Long = 1L,
        val timestampMs: Long = System.currentTimeMillis(),
        val deepLinkRoute: String = "",
        val isSimulated: Boolean = true
    )

    data class AggregatedActivityItem(
        val groupKey: String,
        val category: ActivityCategory,
        val headline: String,
        val subtitle: String,
        val totalCount: Long,
        val latestTimestampMs: Long,
        val deepLinkRoute: String,
        val containsSimulatedActors: Boolean
    )

    data class ActivityPreferences(
        val engagementEnabled: Boolean = true,
        val followsEnabled: Boolean = true,
        val communitiesEnabled: Boolean = true,
        val liveEnabled: Boolean = true,
        val collabsAndBrandsEnabled: Boolean = true,
        val awardsEnabled: Boolean = true
    ) {
        fun allows(category: ActivityCategory): Boolean = when (category) {
            ActivityCategory.ALL -> true
            ActivityCategory.ENGAGEMENT -> engagementEnabled
            ActivityCategory.FOLLOWS -> followsEnabled
            ActivityCategory.COMMUNITIES -> communitiesEnabled
            ActivityCategory.LIVE -> liveEnabled
            ActivityCategory.COLLABS_AND_BRANDS -> collabsAndBrandsEnabled
            ActivityCategory.AWARDS_AND_MILESTONES -> awardsEnabled
        }
    }

    /**
     * Aggregates bursty notifications sharing `(actionType, targetEntityId)` into single high-signal
     * activity summaries, ordered newest first.
     */
    fun aggregateActivityFeed(
        events: List<RawActivityEvent>,
        filterCategory: ActivityCategory = ActivityCategory.ALL,
        preferences: ActivityPreferences = ActivityPreferences()
    ): List<AggregatedActivityItem> {
        val allowed = events.filter { ev ->
            preferences.allows(ev.category) &&
                (filterCategory == ActivityCategory.ALL || ev.category == filterCategory)
        }
        if (allowed.isEmpty()) return emptyList()

        return allowed
            .groupBy { "${it.actionType}_${it.targetEntityId.ifBlank { it.id }}" }
            .map { (groupKey, groupEvents) ->
                val sorted = groupEvents.sortedByDescending { it.timestampMs }
                val latest = sorted.first()
                val total = sorted.sumOf { it.count.coerceAtLeast(1L) }
                val others = (total - 1L).coerceAtLeast(0L)
                val verb = when (latest.actionType.uppercase()) {
                    "LIKE" -> "liked ${latest.targetLabel}"
                    "COMMENT" -> "commented on ${latest.targetLabel}"
                    "FOLLOW" -> "started following you"
                    "MENTION" -> "mentioned you in ${latest.targetLabel}"
                    "LIVE" -> "joined or reacted to ${latest.targetLabel}"
                    "COMMUNITY" -> "engaged in ${latest.targetLabel}"
                    "COLLAB" -> "sent a collaboration update for ${latest.targetLabel}"
                    "AWARD" -> "unlocked ${latest.targetLabel}"
                    else -> "interacted with ${latest.targetLabel}"
                }
                val leadActor = latest.actorHandle.ifBlank { "creator" }
                val headline = if (others > 0L) {
                    "@$leadActor and $others others $verb"
                } else {
                    "@$leadActor $verb"
                }
                val hasSim = sorted.any { it.isSimulated }
                AggregatedActivityItem(
                    groupKey = groupKey,
                    category = latest.category,
                    headline = headline,
                    subtitle = if (hasSim) "Includes simulated creator activity" else "Direct account activity",
                    totalCount = total,
                    latestTimestampMs = latest.timestampMs,
                    deepLinkRoute = latest.deepLinkRoute,
                    containsSimulatedActors = hasSim
                )
            }
            .sortedByDescending { it.latestTimestampMs }
    }

    // --- MESSAGES 4.0 INBOX FILTERS & REACTIONS ---

    enum class InboxFilter(val id: String, val label: String) {
        ALL("ALL", "All"),
        UNREAD("UNREAD", "Unread"),
        PINNED("PINNED", "Pinned"),
        REQUESTS("REQUESTS", "Requests"),
        ARCHIVED("ARCHIVED", "Archived")
    }

    data class MessageThreadSummary(
        val threadId: String,
        val partnerHandle: String,
        val lastMessagePreview: String,
        val unreadCount: Int,
        val isPinned: Boolean = false,
        val isArchived: Boolean = false,
        val isRequest: Boolean = false,
        val isSimulatedPartner: Boolean = true,
        val updatedAtMs: Long = 0L
    )

    fun filterInboxThreads(
        threads: List<MessageThreadSummary>,
        filter: InboxFilter,
        searchQuery: String = ""
    ): List<MessageThreadSummary> {
        val q = searchQuery.trim().lowercase()
        val matchingFilter = threads.filter { t ->
            val filterOk = when (filter) {
                InboxFilter.ALL -> !t.isArchived && !t.isRequest
                InboxFilter.UNREAD -> !t.isArchived && t.unreadCount > 0
                InboxFilter.PINNED -> !t.isArchived && t.isPinned
                InboxFilter.REQUESTS -> t.isRequest && !t.isArchived
                InboxFilter.ARCHIVED -> t.isArchived
            }
            val queryOk = q.isEmpty() ||
                t.partnerHandle.lowercase().contains(q) ||
                t.lastMessagePreview.lowercase().contains(q)
            filterOk && queryOk
        }
        return matchingFilter.sortedWith(
            compareByDescending<MessageThreadSummary> { it.isPinned }
                .thenByDescending { it.updatedAtMs }
        )
    }

    fun toggleMessageReaction(
        existingReactions: Map<String, Int>,
        emoji: String,
        currentlyReactedByUser: Boolean
    ): Map<String, Int> {
        val clean = emoji.trim()
        if (clean.isEmpty()) return existingReactions
        val mutable = existingReactions.toMutableMap()
        val current = (mutable[clean] ?: 0).coerceAtLeast(0)
        if (currentlyReactedByUser) {
            if (current <= 1) mutable.remove(clean) else mutable[clean] = current - 1
        } else {
            mutable[clean] = current + 1
        }
        return mutable
    }
}
