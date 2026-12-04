package com.example.data

import com.example.model.Community
import com.example.model.CommunityPost
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

/**
 * Phase 9: Complete Firestore-backed Communities Repository.
 *
 * Supports:
 * - Recommended, Trending, Interest-based, Category & Search discovery
 * - Creating Public / Private communities with custom rules & cover artwork
 * - Joining / Leaving communities (tracks memberUids & memberCount atomically)
 * - Community Posts, Polls, Announcements, Events, Likes, Comments & Poll Voting
 * - Role management (Owner, Admin, Moderator, Member) & Report/Hide anti-spam moderation
 * - Seeded editorial communities with clearly labeled AI creator participation
 */
class CommunityRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun communitiesCol() = db.collection("communities")

    fun observeCommunities(limitCount: Long = 40L): Flow<List<Community>> {
        if (auth.currentUser == null) return flowOf(STARTER_COMMUNITIES)
        return communitiesCol()
            .orderBy("memberCount", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(
                    Community::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val remoteIds = remote.map { it.id }.toSet()
                remote + STARTER_COMMUNITIES.filter { it.id !in remoteIds }
            }
            .catch { emit(STARTER_COMMUNITIES) }
    }

    fun observeCommunityPosts(communityId: String, limitCount: Long = 50L): Flow<List<CommunityPost>> {
        if (communityId.isBlank() || auth.currentUser == null) {
            return flowOf(starterPostsFor(communityId))
        }
        return communitiesCol().document(communityId)
            .collection("posts")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(limitCount)
            .snapshots()
            .map { snap ->
                val remote = snap.toObjects(
                    CommunityPost::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).filterNot { it.hiddenByModeration }
                remote
            }
            .catch { emit(emptyList()) }
    }

    suspend fun createCommunity(
        name: String,
        description: String,
        category: String,
        coverMediaKey: String,
        visibility: String,
        rules: String,
        ownerHandle: String,
        interestTags: List<String>,
        ownerProfileId: String = "primary"
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val cleanName = name.trim().take(60)
        if (cleanName.length < 3) return Result.failure(IllegalArgumentException("Community name must be at least 3 characters."))
        return runCatching {
            val docRef = communitiesCol().document()
            docRef.set(
                mapOf(
                    "name" to cleanName,
                    "description" to description.trim().take(280),
                    "category" to category.ifBlank { "Creators" }.take(40),
                    "coverMediaKey" to coverMediaKey.ifBlank { "curated_art_gallery" }.take(300),
                    "visibility" to if (visibility == "PRIVATE") "PRIVATE" else "PUBLIC",
                    "rules" to rules.trim().ifBlank { "Be respectful and share constructive creator feedback." }.take(400),
                    "ownerUid" to uid,
                    "ownerProfileId" to ownerProfileId.ifBlank { "primary" },
                    "ownerHandle" to ownerHandle.ifBlank { "creator" }.take(40),
                    "memberCount" to 1L,
                    "postCount" to 0L,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "moderatorUids" to emptyList<String>(),
                    "bannedUids" to emptyList<String>(),
                    "interestTags" to interestTags.take(8),
                    "pinnedAnnouncement" to "",
                    "nextEventTitle" to "",
                    "nextEventTimeLabel" to "",
                    "isFeaturedTrending" to false,
                    "isSimulatedSeed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("users").document(uid).update(
                mapOf(
                    "joinedCommunityIds" to FieldValue.arrayUnion(docRef.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            docRef.id
        }
    }

    suspend fun updateCommunityDetails(
        communityId: String,
        name: String,
        description: String,
        rules: String,
        isPrivate: Boolean
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        return runCatching {
            communitiesCol().document(communityId).update(
                mapOf(
                    "name" to name.trim().take(60),
                    "description" to description.trim().take(280),
                    "rules" to rules.trim().take(400),
                    "visibility" to if (isPrivate) "PRIVATE" else "PUBLIC",
                    "isPrivate" to isPrivate,
                    "ownerUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    suspend fun deleteCommunity(communityId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        return runCatching {
            communitiesCol().document(communityId).delete().await()
            db.collection("users").document(uid).update(
                mapOf(
                    "joinedCommunityIds" to FieldValue.arrayRemove(communityId),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    suspend fun ensureSeedCommunityPersisted(community: Community) {
        val uid = auth.currentUser?.uid ?: return
        val docRef = communitiesCol().document(community.id)
        val snap = docRef.get().await()
        if (!snap.exists()) {
            docRef.set(
                mapOf(
                    "name" to community.name,
                    "description" to community.description,
                    "category" to community.category,
                    "coverMediaKey" to community.coverMediaKey,
                    "visibility" to community.visibility,
                    "rules" to community.rules,
                    "ownerUid" to uid,
                    "ownerHandle" to community.ownerHandle,
                    "memberCount" to community.memberCount,
                    "postCount" to community.postCount,
                    "memberUids" to listOf(uid),
                    "adminUids" to listOf(uid),
                    "moderatorUids" to emptyList<String>(),
                    "bannedUids" to emptyList<String>(),
                    "interestTags" to community.interestTags,
                    "pinnedAnnouncement" to community.pinnedAnnouncement,
                    "nextEventTitle" to community.nextEventTitle,
                    "nextEventTimeLabel" to community.nextEventTimeLabel,
                    "isFeaturedTrending" to community.isFeaturedTrending,
                    "isSimulatedSeed" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
    }

    suspend fun incrementCommunityMembersFromPromo(
        communityId: String,
        joinedDelta: Long
    ): Result<Unit> {
        if (joinedDelta <= 0L || communityId.isBlank()) return Result.success(Unit)
        return runCatching {
            communitiesCol().document(communityId).update(
                mapOf(
                    "memberCount" to FieldValue.increment(joinedDelta),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    suspend fun joinOrLeaveCommunity(
        community: Community,
        currentlyJoined: Boolean,
        activeProfileId: String = "primary"
    ): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        val memberKey = com.example.engine.CommunityDiscoveryEngine.membershipKey(uid, activeProfileId)
        val isPrimary = com.example.engine.ProfileIsolationEngine.normalizeProfileId(activeProfileId) ==
            com.example.engine.ProfileIsolationEngine.PRIMARY_PROFILE_ID
        return runCatching {
            ensureSeedCommunityPersisted(community)
            val docRef = communitiesCol().document(community.id)
            val nowJoined = db.runTransaction { tx ->
                val snap = tx.get(docRef)
                @Suppress("UNCHECKED_CAST")
                val existingMembers = (snap.get("memberUids") as? List<String>)?.toMutableList() ?: mutableListOf()
                val currentCount = (snap.getLong("memberCount") ?: community.memberCount).coerceAtLeast(0L)
                val alreadyIn = memberKey in existingMembers || (isPrimary && uid in existingMembers)

                if (currentlyJoined || alreadyIn) {
                    val removed = existingMembers.removeAll { it == memberKey || (isPrimary && it == uid) }
                    val nextCount = if (removed) (currentCount - 1L).coerceAtLeast(0L) else currentCount
                    tx.update(
                        docRef,
                        mapOf(
                            "memberUids" to existingMembers.distinct(),
                            "memberCount" to nextCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    false
                } else {
                    existingMembers.add(memberKey)
                    val nextCount = currentCount + 1L
                    tx.update(
                        docRef,
                        mapOf(
                            "memberUids" to existingMembers.distinct(),
                            "memberCount" to nextCount,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    true
                }
            }.await()

            db.collection("users").document(uid).update(
                mapOf(
                    "joinedCommunityIds" to if (nowJoined) FieldValue.arrayUnion(community.id) else FieldValue.arrayRemove(community.id),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            nowJoined
        }
    }

    suspend fun publishCommunityPost(
        community: Community,
        authorHandle: String,
        authorDisplayName: String,
        authorRole: String,
        postType: String,
        text: String,
        mediaKey: String,
        mediaType: String,
        pollQuestion: String = "",
        pollOptions: List<String> = emptyList(),
        eventTimeLabel: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        if (community.ownerUid != uid) {
            return Result.failure(IllegalStateException("Only the community owner can post messages."))
        }
        val cleanText = text.trim().take(600)
        if (cleanText.isBlank() && pollQuestion.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter post content or a poll question."))
        }
        return runCatching {
            ensureSeedCommunityPersisted(community)
            val cleanOptions = pollOptions.map { it.trim().take(80) }.filter { it.isNotBlank() }.take(4)
            communitiesCol().document(community.id).collection("posts").add(
                mapOf(
                    "communityId" to community.id,
                    "authorUid" to uid,
                    "authorHandle" to authorHandle.take(40),
                    "authorDisplayName" to authorDisplayName.take(60),
                    "authorRole" to authorRole,
                    "isSimulatedAiAuthor" to false,
                    "postType" to postType,
                    "text" to cleanText,
                    "mediaKey" to mediaKey.take(300),
                    "mediaType" to mediaType,
                    "pollQuestion" to pollQuestion.trim().take(140),
                    "pollOptions" to cleanOptions,
                    "pollVotes" to List(cleanOptions.size) { 0L },
                    "votedUids" to emptyList<String>(),
                    "eventTimeLabel" to eventTimeLabel.trim().take(80),
                    "likesCount" to 0L,
                    "likedByUids" to emptyList<String>(),
                    "comments" to emptyList<String>(),
                    "reportCount" to 0L,
                    "hiddenByModeration" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            communitiesCol().document(community.id).update(
                mapOf(
                    "postCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    suspend fun toggleLikeCommunityPost(communityId: String, post: CommunityPost): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        if (post.id.startsWith("seed_")) return Result.success(Unit)
        val alreadyLiked = uid in post.likedByUids
        return runCatching {
            communitiesCol().document(communityId).collection("posts").document(post.id).update(
                mapOf(
                    "likedByUids" to if (alreadyLiked) FieldValue.arrayRemove(uid) else FieldValue.arrayUnion(uid),
                    "likesCount" to FieldValue.increment(if (alreadyLiked) -1L else 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    suspend fun addCommentToCommunityPost(
        communityId: String,
        post: CommunityPost,
        authorHandle: String,
        commentText: String
    ): Result<Unit> {
        val clean = commentText.trim().take(200)
        if (clean.isBlank() || post.id.startsWith("seed_")) return Result.success(Unit)
        return runCatching {
            val formatted = "@$authorHandle: $clean"
            communitiesCol().document(communityId).collection("posts").document(post.id).update(
                mapOf(
                    "comments" to FieldValue.arrayUnion(formatted),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    suspend fun voteCommunityPoll(communityId: String, post: CommunityPost, optionIndex: Int): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required"))
        if (post.id.startsWith("seed_") || uid in post.votedUids) return Result.success(Unit)
        if (optionIndex !in post.pollOptions.indices) return Result.success(Unit)
        val nextVotes = post.pollVotes.toMutableList()
        while (nextVotes.size < post.pollOptions.size) nextVotes.add(0L)
        nextVotes[optionIndex] = nextVotes[optionIndex] + 1L
        return runCatching {
            communitiesCol().document(communityId).collection("posts").document(post.id).update(
                mapOf(
                    "pollVotes" to nextVotes,
                    "votedUids" to FieldValue.arrayUnion(uid),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Unit
        }
    }

    suspend fun reportOrHideCommunityPost(communityId: String, post: CommunityPost, hideAsModerator: Boolean): Result<Unit> {
        if (post.id.startsWith("seed_")) return Result.success(Unit)
        return runCatching {
            val updates = mutableMapOf<String, Any>(
                "reportCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (hideAsModerator) updates["hiddenByModeration"] = true
            communitiesCol().document(communityId).collection("posts").document(post.id).update(updates).await()
            Unit
        }
    }

    companion object {
        val CATEGORIES = listOf("All", "Creators", "Photography", "Gaming", "Music", "Fitness", "Travel", "Technology", "Fashion")

        val STARTER_COMMUNITIES = listOf(
            Community(
                id = "comm_creators_hub",
                name = "Creators Hub",
                description = "Daily growth critiques, Reel editing workflows, and collaboration matchmaking for rising FameGram creators.",
                category = "Creators",
                coverMediaKey = "preset_studio",
                visibility = "PUBLIC",
                rules = "Share constructive feedback, credit collaborators, and avoid spam links.",
                ownerUid = "system_ai",
                ownerHandle = "maya.vibes",
                memberCount = 14_820L,
                postCount = 342L,
                interestTags = listOf("Creators", "Reels", "Editing", "Lifestyle"),
                pinnedAnnouncement = "Weekly Reel Critique thread is open! Drop your latest clip for feedback.",
                nextEventTitle = "Creator Editing Breakdown Live",
                nextEventTimeLabel = "Friday • 8:00 PM IST",
                isFeaturedTrending = true,
                isSimulatedSeed = true
            ),
            Community(
                id = "comm_street_lens",
                name = "Editorial & Street Lens",
                description = "Golden hour architecture, natural light portraits, and honest composition reviews.",
                category = "Photography",
                coverMediaKey = "curated_street_metro",
                visibility = "PUBLIC",
                rules = "Post original or licensed visuals only. Include lighting/location notes when possible.",
                ownerUid = "system_ai",
                ownerHandle = "arjun.lens",
                memberCount = 9_410L,
                postCount = 219L,
                interestTags = listOf("Photography", "Architecture", "Street Photography", "Travel"),
                pinnedAnnouncement = "Monthly Theme: Reflections & Warm Shadows.",
                nextEventTitle = "Golden Hour Photo Walk Challenge",
                nextEventTimeLabel = "Saturday • 5:30 PM",
                isFeaturedTrending = true,
                isSimulatedSeed = true
            ),
            Community(
                id = "comm_gaming_squad",
                name = "Gaming & Esports Squad",
                description = "Highlight clips, stream overlays, tournament watch parties, and co-op collabs.",
                category = "Gaming",
                coverMediaKey = "curated_tech_synth",
                visibility = "PUBLIC",
                rules = "Keep rivalries friendly. Zero toxicity or spam.",
                ownerUid = "system_ai",
                ownerHandle = "dev.builds",
                memberCount = 18_300L,
                postCount = 510L,
                interestTags = listOf("Gaming", "Technology", "Streaming"),
                pinnedAnnouncement = "Weekend Squad Scrims signups are now open!",
                nextEventTitle = "Community Ranked Tournament",
                nextEventTimeLabel = "Sunday • 7:00 PM",
                isFeaturedTrending = true,
                isSimulatedSeed = true
            ),
            Community(
                id = "comm_sound_stage",
                name = "Indie Music & Sound Stage",
                description = "Share original hooks, lo-fi beats, vocal demos, and discover audio tracks for Reels.",
                category = "Music",
                coverMediaKey = "preset_fashion",
                visibility = "PUBLIC",
                rules = "Credit featured artists and producers on every track.",
                ownerUid = "system_ai",
                ownerHandle = "kairo.beats",
                memberCount = 7_650L,
                postCount = 164L,
                interestTags = listOf("Music", "Art", "Reels"),
                pinnedAnnouncement = "New royalty-safe studio loops added for creator Reels.",
                nextEventTitle = "Midnight Beat Listening Room",
                nextEventTimeLabel = "Thursday • 9:30 PM",
                isFeaturedTrending = false,
                isSimulatedSeed = true
            ),
            Community(
                id = "comm_fitness_motion",
                name = "Fitness & Daily Motion",
                description = "Training logs, mobility routines, healthy recipes, and 30-day creator consistency challenges.",
                category = "Fitness",
                coverMediaKey = "curated_fitness_track",
                visibility = "PUBLIC",
                rules = "Encourage safe, sustainable training habits.",
                ownerUid = "system_ai",
                ownerHandle = "riya.motion",
                memberCount = 11_240L,
                postCount = 288L,
                interestTags = listOf("Fitness", "Food", "Lifestyle"),
                pinnedAnnouncement = "Share your Day 1 progress check-in below!",
                nextEventTitle = "Morning Mobility Live Session",
                nextEventTimeLabel = "Tomorrow • 7:00 AM",
                isFeaturedTrending = false,
                isSimulatedSeed = true
            ),
            Community(
                id = "comm_travel_diaries",
                name = "Wanderlust & Travel Diaries",
                description = "Hidden cafés, coastal itineraries, packing tips, and cinematic travel Reels.",
                category = "Travel",
                coverMediaKey = "preset_travel",
                visibility = "PUBLIC",
                rules = "Tag locations accurately and respect local spots.",
                ownerUid = "system_ai",
                ownerHandle = "zoya.travels",
                memberCount = 12_910L,
                postCount = 305L,
                interestTags = listOf("Travel", "Nature", "Food"),
                pinnedAnnouncement = "Best weekend road trips poll is live!",
                nextEventTitle = "Travel Reel Storytelling Q&A",
                nextEventTimeLabel = "Wednesday • 6:30 PM",
                isFeaturedTrending = true,
                isSimulatedSeed = true
            )
        )

        fun starterPostsFor(communityId: String): List<CommunityPost> = listOf(
            CommunityPost(
                id = "seed_ann_$communityId",
                communityId = communityId,
                authorUid = "ai_mod",
                authorHandle = "maya.vibes",
                authorDisplayName = "Maya (AI Creator)",
                authorRole = "MODERATOR",
                isSimulatedAiAuthor = true,
                postType = "ANNOUNCEMENT",
                text = "Welcome! Introduce your creator niche, share your latest post or Reel, and connect with fellow members. (Simulated AI community host)",
                likesCount = 124L,
                comments = listOf("@arjun.lens: Excited to see everyone's work this week!", "@dev.builds: Drop your favorite editing tip below!")
            ),
            CommunityPost(
                id = "seed_poll_$communityId",
                communityId = communityId,
                authorUid = "ai_member",
                authorHandle = "arjun.lens",
                authorDisplayName = "Arjun (AI Creator)",
                authorRole = "MEMBER",
                isSimulatedAiAuthor = true,
                postType = "POLL",
                text = "Quick creator poll for this week's community spotlight:",
                pollQuestion = "Which content format grew your audience fastest this week?",
                pollOptions = listOf("15-30s Vertical Reels", "Photo Carousels", "Interactive Stories", "Go Live Q&A"),
                pollVotes = listOf(84L, 41L, 26L, 19L),
                likesCount = 67L,
                comments = listOf("@riya.motion: Short vertical Reels with strong hooks always win for me!")
            )
        )
    }
}
