package com.example.engine

import com.example.model.AiCharacter
import com.example.model.CollaborationInvite
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.DirectoryPersona
import com.example.model.LiveStreamSession
import com.example.model.PlayerProfile
import com.example.model.PublicProfileRecord

/**
 * Global Search Engine powering debounced search across creators, usernames, communities,
 * posts, reels, hashtags, trending topics, live streams, collaborators, and AI characters.
 * Respects private profiles, blocked accounts, and community privacy visibility.
 */
object GlobalSearchEngine {

    const val DEBOUNCE_MILLIS: Long = 300L

    val CURATED_HASHTAGS: List<String> = listOf(
        "#FameGram", "#CreatorLife", "#ViralReels", "#BehindTheScenes",
        "#GamingSetup", "#MusicDrop", "#StreetStyle", "#TechReview",
        "#FitnessJourney", "#TravelDiary", "#CollabOpen", "#LiveStudio"
    )

    data class TrendingTopicResult(
        val id: String,
        val topic: String,
        val hashtag: String,
        val category: String,
        val heatScore: Int,
        val subtitle: String
    )

    data class CollaboratorSearchResult(
        val id: String,
        val name: String,
        val handle: String,
        val role: String,
        val category: String,
        val statusLabel: String,
        val persona: DirectoryPersona? = null
    )

    data class GlobalSearchBundle(
        val realCreators: List<PublicProfileRecord> = emptyList(),
        val communities: List<Community> = emptyList(),
        val hashtags: List<String> = emptyList(),
        val liveStreams: List<LiveStreamSession> = emptyList(),
        val aiCharacters: List<AiCharacter> = emptyList(),
        val trendingTopics: List<TrendingTopicResult> = emptyList(),
        val collaborators: List<CollaboratorSearchResult> = emptyList()
    )

    private val CURATED_TRENDING_TOPICS = listOf(
        TrendingTopicResult("tt_1", "Creator Empire 7.1 Wave", "#CreatorLife", "Creator", 97, "Emerging creators breaking through"),
        TrendingTopicResult("tt_2", "Super Community Wars", "#CommunityLeague", "Communities", 94, "Top clubs battling for Global Champion"),
        TrendingTopicResult("tt_3", "Midnight Gaming Finals", "#GamingSetup", "Gaming", 91, "Live stream arenas peaking worldwide"),
        TrendingTopicResult("tt_4", "Indie Synth & Studio Drops", "#MusicDrop", "Music", 88, "New audio tracks trending on Reels"),
        TrendingTopicResult("tt_5", "Minimalist Streetwear Edit", "#StreetStyle", "Fashion", 85, "Editorial looks gaining saves"),
        TrendingTopicResult("tt_6", "Open Collab & Duet Week", "#CollabOpen", "Collabs", 83, "Creators looking for live co-hosts")
    )

    fun normalizeQuery(raw: String): String =
        raw.trim().removePrefix("@").removePrefix("#").lowercase()

    fun search(
        rawQuery: String,
        selectedCategory: String,
        viewerProfile: PlayerProfile,
        publicProfiles: List<PublicProfileRecord>,
        remoteProfileResults: List<PublicProfileRecord>,
        communities: List<Community>,
        posts: List<CreatorPost>,
        liveSessions: List<LiveStreamSession>,
        aiCharacters: List<AiCharacter>,
        collaborations: List<CollaborationInvite>
    ): GlobalSearchBundle {
        val q = normalizeQuery(rawQuery)
        val blocked = viewerProfile.blockedAccountIds.toSet()
        val notInterested = viewerProfile.notInterestedIds.toSet()
        val joinedCommunities = viewerProfile.joinedCommunityIds.toSet()

        // Merge local + remote public profiles while respecting privacy & block lists
        val mergedPublic = LinkedHashMap<String, PublicProfileRecord>()
        (remoteProfileResults + publicProfiles).forEach { rec ->
            val key = "${rec.ownerUserId}_${rec.profileId}"
            if (rec.profileId !in blocked && key !in blocked && rec.ownerUserId !in blocked) {
                val isSelf = rec.ownerUserId == viewerProfile.userId && rec.profileId == viewerProfile.activeProfileId
                if (!rec.privateAccount || isSelf) {
                    mergedPublic.putIfAbsent(key, rec)
                }
            }
        }
        val realCreators = mergedPublic.values.filter { rec ->
            val catMatch = selectedCategory == "All" ||
                rec.category.contains(selectedCategory, ignoreCase = true)
            val queryMatch = q.isEmpty() ||
                rec.username.lowercase().contains(q) ||
                rec.displayName.lowercase().contains(q) ||
                rec.category.lowercase().contains(q) ||
                rec.bio.lowercase().contains(q)
            catMatch && queryMatch
        }.sortedByDescending { it.followerCount }

        // Communities respecting private visibility unless joined/owned
        val filteredCommunities = communities.filter { comm ->
            val canSee = !comm.isPrivate ||
                comm.ownerUserId == viewerProfile.userId ||
                comm.id in joinedCommunities
            if (!canSee) return@filter false
            val catMatch = selectedCategory == "All" ||
                comm.category.equals(selectedCategory, ignoreCase = true) ||
                comm.category.contains(selectedCategory, ignoreCase = true)
            val queryMatch = q.isEmpty() ||
                comm.name.lowercase().contains(q) ||
                comm.category.lowercase().contains(q) ||
                comm.description.lowercase().contains(q)
            catMatch && queryMatch
        }.sortedByDescending { it.reconciledMemberCount }

        // Hashtags from curated list + active posts
        val postTags = posts.flatMap { it.hashtags }.map { tag ->
            val clean = tag.trim()
            if (clean.startsWith("#")) clean else "#$clean"
        }
        val hashtags = (CURATED_HASHTAGS + postTags)
            .distinctBy { it.lowercase() }
            .filter { q.isEmpty() || it.lowercase().contains(q) }
            .take(18)

        // Active live streams
        val activeLive = liveSessions.filter { session ->
            session.status.equals("LIVE", ignoreCase = true) &&
                session.userId !in blocked &&
                (q.isEmpty() ||
                    session.title.lowercase().contains(q) ||
                    session.hostUsername.lowercase().contains(q) ||
                    session.category.lowercase().contains(q))
        }

        // AI characters
        val filteredAi = aiCharacters.filter { ch ->
            ch.characterId !in blocked &&
                ch.characterId !in notInterested &&
                (q.isEmpty() ||
                    ch.displayName.lowercase().contains(q) ||
                    ch.username.lowercase().contains(q) ||
                    ch.contentCategories.any { it.lowercase().contains(q) } ||
                    ch.bio.lowercase().contains(q))
        }

        // Trending topics
        val trendingTopics = CURATED_TRENDING_TOPICS.filter { topic ->
            q.isEmpty() ||
                topic.topic.lowercase().contains(q) ||
                topic.hashtag.lowercase().contains(q) ||
                topic.category.lowercase().contains(q) ||
                topic.subtitle.lowercase().contains(q)
        }

        // Collaborators: open directory personas + active collab invites
        val collabIds = collaborations.map { it.partnerId }.toSet()
        val collaborators = CelebrityCatalog.DIRECTORY
            .asSequence()
            .filter { p -> p.id !in blocked && p.id !in notInterested }
            .filter { p ->
                val catMatch = selectedCategory == "All" || CelebrityCatalog.matchesCategory(p, selectedCategory)
                val queryMatch = q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    p.handle.lowercase().contains(q) ||
                    p.category.lowercase().contains(q) ||
                    p.niche.lowercase().contains(q) ||
                    p.role.label.lowercase().contains(q)
                catMatch && queryMatch
            }
            .map { p ->
                CollaboratorSearchResult(
                    id = "collab_${p.id}",
                    name = p.name,
                    handle = p.handle,
                    role = p.role.label,
                    category = p.category,
                    statusLabel = if (p.id in collabIds) "Invited" else "Open for Collab",
                    persona = p
                )
            }
            .take(20)
            .toList()

        return GlobalSearchBundle(
            realCreators = realCreators,
            communities = filteredCommunities,
            hashtags = hashtags,
            liveStreams = activeLive,
            aiCharacters = filteredAi,
            trendingTopics = trendingTopics,
            collaborators = collaborators
        )
    }
}
