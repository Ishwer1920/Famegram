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

        // Gather all genuine tracked viewer handles (deduplicated case-insensitively, never fabricating celebrity views)
        val seenLower = LinkedHashSet<String>()
        val rawViewerEntries = mutableListOf<StoryViewerEntry>()
        story.viewers.forEach { raw ->
            val parsed = QuotaAndLoyaltyEngine.parseStoryViewer(raw)
            val cleanHandle = parsed.handle.trim().removePrefix("@").substringBefore(" ")
            val lower = cleanHandle.lowercase()
            if (cleanHandle.isNotBlank() &&
                !DemoCommunityAccounts.isBlockedCelebrityIdentity(cleanHandle) &&
                !DemoCommunityAccounts.isBlockedCelebrityIdentity(parsed.displayName) &&
                seenLower.add(lower)
            ) {
                rawViewerEntries.add(parsed.copy(handle = cleanHandle))
            }
        }
        replyByHandle.keys.forEach { replyHandle ->
            if (!DemoCommunityAccounts.isBlockedCelebrityIdentity(replyHandle) && seenLower.add(replyHandle)) {
                rawViewerEntries.add(
                    StoryViewerEntry(
                        handle = replyHandle,
                        displayName = replyHandle.replace('.', ' ').replace('_', ' ')
                            .split(" ")
                            .filter { it.isNotBlank() }
                            .joinToString(" ") { w -> w.replaceFirstChar { it.uppercase() } }
                            .ifBlank { replyHandle }
                    )
                )
            }
        }

        val demoByHandle = DemoCommunityAccounts.ACCOUNTS.associateBy { it.handle.lowercase() }
        val rankedAll = rawViewerEntries.mapIndexed { idx, viewer ->
            val handle = viewer.handle
            val lower = handle.lowercase()
            val demoAcct = demoByHandle[lower]
            val persona: DirectoryPersona? = directoryByHandle[lower]?.takeUnless {
                DemoCommunityAccounts.isBlockedCelebrityIdentity(it.handle) || DemoCommunityAccounts.isBlockedCelebrityIdentity(it.name)
            }
            val thread: ChatThread? = threadByHandle[lower]
            val reply = replyByHandle[lower].orEmpty()

            val relationship = thread?.relationshipLevel ?: if (persona != null && persona.id in profile.followingIds) 28L else 8L
            val reactionEmoji = viewer.reactionEmoji
            val hasReaction = reactionEmoji.isNotBlank() || viewer.liked
            val repeatViews = (1 + (relationship / 30L).toInt() + if (reply.isNotBlank()) 1 else 0).coerceIn(1, 5)

            // Transparent deterministic engagement score
            val score = (repeatViews * 12L) +
                (if (hasReaction) 25L else 0L) +
                (if (reply.isNotBlank()) 40L else 0L) +
                (relationship * 2L)

            val parts = buildList {
                if (reply.isNotBlank()) add("Replied")
                if (reactionEmoji.isNotBlank()) add("Reacted $reactionEmoji")
                else if (viewer.liked) add("Liked ❤️")
                if (repeatViews > 1) add("${repeatViews}x views")
                if (demoAcct != null) add("Demo Account")
            }

            RankedStoryViewer(
                handle = handle,
                displayName = demoAcct?.displayName ?: viewer.displayName.ifBlank {
                    persona?.name ?: thread?.contactName ?: handle.replace('_', ' ').replaceFirstChar { it.uppercase() }
                },
                personaId = persona?.id ?: thread?.contactId,
                avatarColorHex = demoAcct?.avatarColorHex ?: viewer.avatarColorHex.ifBlank { "#DF2C83" },
                initials = demoAcct?.initials ?: viewer.displayName.take(2).uppercase().ifBlank { handle.take(2).uppercase() },
                reactionEmoji = reactionEmoji,
                replyPreview = reply,
                repeatViewsEstimate = repeatViews,
                relationshipLevel = relationship,
                engagementScore = score,
                scoreBreakdown = parts.ifEmpty { listOf("Viewed story") }.joinToString(" • "),
                isSimulated = demoAcct != null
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
