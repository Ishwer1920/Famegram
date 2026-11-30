package com.example.notifications

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.R
import com.example.core.formatCompactCount
import com.example.engine.CelebrityCatalog
import com.example.engine.MilestoneAndTaskCatalog
import com.example.engine.QuotaAndLoyaltyEngine
import com.example.engine.WorldClockEngine
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.NotificationPreferences
import com.example.model.PlayerProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.tasks.await

private const val WORKER_TAG = "WorldSyncWorker"

/**
 * Battery-aware Jetpack WorkManager worker that periodically syncs the persistent
 * real-world FameGram simulation timeline while the app is in the background.
 *
 * Updates post/story gradual engagement deltas in Cloud Firestore, appends deduplicated
 * activity records, and dispatches local grouped notifications respecting user preferences
 * and Android system constraints (never spams or claims delivery if force-stopped).
 */
class WorldSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val uid = Firebase.auth.currentUser?.uid ?: return Result.success()
        // If user is actively in foreground, GameViewModel handles live ticks directly
        if (AppVisibilityTracker.isInForeground) return Result.success()

        return try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val userDoc = db.collection("users").document(uid)

            val profileSnap = userDoc.get().await()
            val profile = profileSnap.toObject(PlayerProfile::class.java) ?: return Result.success()

            val prefsSnap = userDoc.collection("preferences").document("notifications").get().await()
            val prefs = prefsSnap.toObject(NotificationPreferences::class.java) ?: NotificationPreferences(userId = uid)

            val postsSnap = userDoc.collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(12)
                .get()
                .await()
            val posts = postsSnap.toObjects(CreatorPost::class.java)

            val storiesSnap = userDoc.collection("stories")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(8)
                .get()
                .await()
            val stories = storiesSnap.toObjects(CreatorStory::class.java)

            val nowMs = System.currentTimeMillis()
            val lastSync = if (profile.lastWorldSyncEpochMs > 0L) profile.lastWorldSyncEpochMs else nowMs - 15 * 60_000L
            // Require at least 5 minutes between background sync runs to avoid noise
            if ((nowMs - lastSync) < 5L * WorldClockEngine.ONE_MINUTE_MS) {
                return Result.success()
            }

            val summary = WorldClockEngine.computeOfflineCatchUp(
                lastSyncEpochMs = lastSync,
                realNowMs = nowMs,
                speedMultiplier = 1L, // Background world always advances in real 1:1 time
                posts = posts,
                stories = stories,
                currentFollowers = profile.followerCount,
                knownFollowerHandles = emptyList()
            )

            // Persist post deltas
            summary.postDeltas.forEach { d ->
                val updates = mutableMapOf<String, Any>(
                    "lastSimulatedEpochMs" to d.newLastSimulatedEpochMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (d.viewsDelta > 0L) updates["viewsCount"] = FieldValue.increment(d.viewsDelta)
                if (d.likesDelta > 0L) updates["likesCount"] = FieldValue.increment(d.likesDelta)
                if (d.commentsDelta > 0L) updates["commentsCount"] = FieldValue.increment(d.commentsDelta)
                if (d.sharesDelta > 0L) updates["sharesCount"] = FieldValue.increment(d.sharesDelta)
                if (d.savesDelta > 0L) updates["savesCount"] = FieldValue.increment(d.savesDelta)
                if (d.viralJustTriggered) updates["viralBoost"] = true
                if (d.newComments.isNotEmpty()) {
                    val existing = posts.firstOrNull { it.id == d.postId }?.sampleComments ?: emptyList()
                    updates["sampleComments"] = (d.newComments + existing).distinct().take(20)
                }
                userDoc.collection("posts").document(d.postId).update(updates).await()
            }

            // Persist story deltas
            summary.storyDeltas.forEach { d ->
                val updates = mutableMapOf<String, Any>(
                    "lastSimulatedEpochMs" to d.newLastSimulatedEpochMs,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (d.viewsDelta > 0L) updates["viewsCount"] = FieldValue.increment(d.viewsDelta)
                if (d.reactionsDelta > 0L) updates["reactionsCount"] = FieldValue.increment(d.reactionsDelta)
                if (d.newViewers.isNotEmpty()) {
                    val existing = stories.firstOrNull { it.id == d.storyId }?.viewers ?: emptyList()
                    val encoded = d.newViewers.map { QuotaAndLoyaltyEngine.encodeStoryViewer(it) }
                    updates["viewers"] = (encoded + existing).distinct().take(50)
                }
                if (d.newReplies.isNotEmpty()) {
                    val existing = stories.firstOrNull { it.id == d.storyId }?.replies ?: emptyList()
                    updates["replies"] = (d.newReplies + existing).distinct().take(20)
                }
                userDoc.collection("stories").document(d.storyId).update(updates).await()
            }

            // Update player stats and lastWorldSyncEpochMs
            val netFollowerDelta = summary.totalNewFollowers - summary.totalLostFollowers
            val nextFollowers = (profile.followerCount + netFollowerDelta).coerceIn(0L, 2_000_000_000L)
            val profileUpdates = mutableMapOf<String, Any>(
                "lastWorldSyncEpochMs" to nowMs,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (netFollowerDelta != 0L) {
                profileUpdates["followerCount"] = nextFollowers
                profileUpdates["verifiedBadge"] = profile.verifiedBadge || nextFollowers >= 10_000L
                profileUpdates["creatorBadgeTier"] = MilestoneAndTaskCatalog.badgeTierFor(nextFollowers)
            }
            if (summary.totalNewLikes > 0L) profileUpdates["totalLikes"] = FieldValue.increment(summary.totalNewLikes)
            if (summary.totalNewComments > 0L) profileUpdates["totalComments"] = FieldValue.increment(summary.totalNewComments)
            if (summary.totalNewShares > 0L) profileUpdates["totalShares"] = FieldValue.increment(summary.totalNewShares)
            if (summary.totalNewViews > 0L) profileUpdates["totalReach"] = FieldValue.increment(summary.totalNewViews)
            if (summary.totalNewReelViews > 0L) profileUpdates["totalReelViews"] = FieldValue.increment(summary.totalNewReelViews)
            if (summary.totalNewStoryViews > 0L) profileUpdates["totalStoryViews"] = FieldValue.increment(summary.totalNewStoryViews)

            userDoc.update(profileUpdates).await()

            // Dispatch a clean, deduplicated grouped notification if meaningful social events occurred
            val eventBucket = "bg_${nowMs / (15L * WorldClockEngine.ONE_MINUTE_MS)}"
            if (summary.hasMeaningfulEvents) {
                val (type, title, body, dest) = when {
                    summary.triggerOfflineAiPersonaId != null -> {
                        val p = CelebrityCatalog.findById(summary.triggerOfflineAiPersonaId)
                        val handle = p?.handle ?: "maya.vibes"
                        val name = p?.name ?: "Maya"
                        Quad(
                            "CELEB",
                            "$name sent a message",
                            "@$handle checked in on your latest FameGram growth! Tap to reply.",
                            "chat:${p?.id ?: "bestfriend_maya"}"
                        )
                    }
                    summary.totalNewFollowers > 0L -> {
                        Quad(
                            "FOLLOW",
                            "+${formatCompactCount(summary.totalNewFollowers)} New Followers",
                            "Your profile gained ${formatCompactCount(summary.totalNewFollowers)} followers & ${formatCompactCount(summary.totalNewLikes)} likes while you were away.",
                            "notifications"
                        )
                    }
                    else -> {
                        Quad(
                            "LIKE",
                            "New Post & Story Activity",
                            "+${formatCompactCount(summary.totalNewLikes)} likes, +${formatCompactCount(summary.totalNewComments)} comments, +${formatCompactCount(summary.totalNewStoryViews)} story views.",
                            "notifications"
                        )
                    }
                }

                userDoc.collection("notifications").document(eventBucket).set(
                    mapOf(
                        "userId" to uid,
                        "eventId" to eventBucket,
                        "type" to type,
                        "title" to title.take(100),
                        "actorHandle" to "famegram",
                        "senderId" to (summary.triggerOfflineAiPersonaId ?: ""),
                        "message" to body.take(240),
                        "relatedPostId" to (summary.postDeltas.firstOrNull()?.postId ?: ""),
                        "relatedConversationId" to (summary.triggerOfflineAiPersonaId ?: ""),
                        "relatedProfileId" to "",
                        "deepLinkDestination" to dest,
                        "deliveryStatus" to "LOCAL_DISPLAYED",
                        "groupedCount" to (summary.totalNewLikes + summary.totalNewFollowers).coerceAtLeast(1L),
                        "readFlag" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()

                NotificationChannels.dispatchNotification(
                    context = applicationContext,
                    payload = DeepLinkPayload(
                        destination = dest,
                        title = title,
                        body = body,
                        type = type,
                        actorHandle = "famegram",
                        eventId = eventBucket,
                        notificationId = eventBucket
                    ),
                    preferences = prefs,
                    forceSystemTray = true
                )
            }

            Result.success()
        } catch (e: Exception) {
            Log.w(WORKER_TAG, "Background world sync deferred", e)
            Result.retry()
        }
    }

    private data class Quad(val a: String, val b: String, val c: String, val d: String)

    companion object {
        private const val UNIQUE_WORK_NAME = "famegram_world_sync_periodic"

        fun schedulePeriodic(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

            val request = PeriodicWorkRequestBuilder<WorldSyncWorker>(15, TimeUnit.MINUTES)
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
