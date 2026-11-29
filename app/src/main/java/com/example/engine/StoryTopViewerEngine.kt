package com.example.engine

import com.example.model.ChatThread
import com.example.model.CreatorStory
import com.example.model.DirectoryPersona
import com.example.model.PlayerProfile

data class RankedStoryViewer(
    val handle: String,
    val displayName: String,
    val personaId: String?,
    val avatarColorHex: String,
    val initials: String,
    val reactionEmoji: String,
    val replyPreview: String,
    val repeatViewsEstimate: Int,
    val relationshipLevel: Long,
    val engagementScore: Long,
    val scoreBreakdown: String,
    val isSimulated: Boolean = true
)

data class StoryViewerPresentation(
    val isTopViewersMode: Boolean,
    val totalStoryViews: Long,
    val displayedViewers: List<RankedStoryViewer>,
    val configuredTopLimit: Int,
    val explanationBanner: String
)

/**
 * Transparent Story Viewers & Top Viewers ranking engine (Phase 16).
 *
 * - Accounts with < 1,000,000 followers: displays the complete available viewer list
 *   sorted by transparent engagement signals.
 * - Accounts with >= 1,000,000 followers: displays a dedicated "Top Viewers" section
 *   (default 35, configurable between 30 and 100) ranked by measurable interaction
 *   signals (story reactions, replies, repeated views, relationship level), while
 *   keeping total Story view counts strictly separate.
 */
object StoryTopViewerEngine {

    const val TOP_VIEWERS_FOLLOWER_THRESHOLD = 1_000_000L
    const val DEFAULT_TOP_VIEWERS_LIMIT = 35
    const val MIN_TOP_VIEWERS_LIMIT = 30
    const val MAX_TOP_VIEWERS_LIMIT = 100

    fun buildPresentation(
        story: CreatorStory,
        profile: PlayerProfile,
        chatThreads: List<ChatThread>,
        configuredTopLimit: Int = profile.storyTopViewersCount
    ): StoryViewerPresentation {
        val isTopMode = profile.followerCount >= TOP_VIEWERS_FOLLOWER_THRESHOLD
        val effectiveLimit = configuredTopLimit.coerceIn(MIN_TOP_VIEWERS_LIMIT, MAX_TOP_VIEWERS_LIMIT)

        val threadByHandle = chatThreads.associateBy { it.contactHandle.lowercase().removePrefix("@") }
        val directoryByHandle = CelebrityCatalog.DIRECTORY.associateBy { it.handle.lowercase().removePrefix("@") }

        // Parse replies keyed by handle where present ("@handle: message")
        val replyByHandle = mutableMapOf<String, String>()
        story.replies.forEach { raw ->
            val clean = raw.trim()
            if (clean.startsWith("@") && clean.contains(":")) {
                val h = clean.substringBefore(":").removePrefix("@").trim().lowercase()
                val body = clean.substringAfter(":").trim()
                if (h.isNotBlank() && body.isNotBlank()) {
                    replyByHandle[h] = body
                }
            }
        }

        // Gather all known viewer handles; for high-follower accounts with >= 1M followers,
        // supplement the ranked candidate pool with engaged directory/chat contacts if raw list is short
        val rawHandles = LinkedHashSet<String>()
        story.viewers.forEach { entry ->
            val clean = entry.trim().removePrefix("@").substringBefore(" ")
            if (clean.isNotBlank()) rawHandles.add(clean)
        }
        replyByHandle.keys.forEach { rawHandles.add(it) }
        if (isTopMode && rawHandles.size < effectiveLimit) {
            chatThreads.sortedByDescending { it.relationshipLevel }.forEach {
                if (rawHandles.size < effectiveLimit) rawHandles.add(it.contactHandle.removePrefix("@"))
            }
            CelebrityCatalog.DIRECTORY.forEach {
                if (rawHandles.size < effectiveLimit) rawHandles.add(it.handle.removePrefix("@"))
            }
        }

        val reactionsCycle = listOf("❤️", "🔥", "😍", "👏", "😮")
        val rankedAll = rawHandles.mapIndexed { idx, handle ->
            val lower = handle.lowercase()
            val persona: DirectoryPersona? = directoryByHandle[lower]
            val thread: ChatThread? = threadByHandle[lower]
            val reply = replyByHandle[lower].orEmpty()

            val relationship = thread?.relationshipLevel ?: if (persona != null && persona.id in profile.followingIds) 28L else 8L
            val hasReaction = story.reactionsCount > 0L && (reply.isNotBlank() || relationship >= 20L || idx < story.reactionsCount.coerceAtMost(18L))
            val reactionEmoji = if (hasReaction) reactionsCycle[idx % reactionsCycle.size] else ""
            val repeatViews = (1 + (relationship / 25L).toInt() + if (reply.isNotBlank()) 1 else 0).coerceIn(1, 6)

            // Transparent deterministic engagement score
            val score = (repeatViews * 12L) +
                (if (hasReaction) 25L else 0L) +
                (if (reply.isNotBlank()) 40L else 0L) +
                (relationship * 2L)

            val parts = buildList {
                if (reply.isNotBlank()) add("Replied")
                if (hasReaction) add("Reacted $reactionEmoji")
                if (repeatViews > 1) add("${repeatViews}x views")
                if (relationship >= 25L) add("Loyalty Lv.$relationship")
            }

            RankedStoryViewer(
                handle = handle,
                displayName = persona?.name ?: thread?.contactName ?: handle.replace('_', ' ').replaceFirstChar { it.uppercase() },
                personaId = persona?.id ?: thread?.contactId,
                avatarColorHex = persona?.avatarColorHex ?: "#D9733F",
                initials = persona?.initials ?: handle.take(2).uppercase(),
                reactionEmoji = reactionEmoji,
                replyPreview = reply,
                repeatViewsEstimate = repeatViews,
                relationshipLevel = relationship,
                engagementScore = score,
                scoreBreakdown = parts.ifEmpty { listOf("Viewed story") }.joinToString(" • "),
                isSimulated = true
            )
        }.sortedWith(
            compareByDescending<RankedStoryViewer> { it.engagementScore }
                .thenByDescending { it.relationshipLevel }
                .thenBy { it.handle }
        )

        val displayed = if (isTopMode) rankedAll.take(effectiveLimit) else rankedAll
        val banner = if (isTopMode) {
            "Showing Top ${displayed.size} viewers (limit $effectiveLimit, max $MAX_TOP_VIEWERS_LIMIT) ranked by replies, reactions, repeat views & relationship score. Total Story views: ${story.viewsCount}."
        } else {
            "Showing complete available viewer list (${displayed.size} tracked viewers) sorted by interaction score."
        }

        return StoryViewerPresentation(
            isTopViewersMode = isTopMode,
            totalStoryViews = story.viewsCount,
            displayedViewers = displayed,
            configuredTopLimit = effectiveLimit,
            explanationBanner = banner
        )
    }
}
