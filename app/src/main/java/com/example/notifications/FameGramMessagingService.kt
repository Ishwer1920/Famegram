package com.example.notifications

import android.content.Context
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.model.NotificationPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val FCM_TAG = "FameGramFCM"

/**
 * Helper for registering, refreshing, and deactivating Android FCM tokens in Cloud Firestore
 * (`users/{uid}/fcmTokens/{tokenId}`) with device/profile telemetry so multi-device push delivery
 * and logout cleanup work reliably.
 */
object FcmTokenManager {
    /**
     * Deterministic, collision-resistant Firestore document ID for an FCM token.
     * Uses unsigned 32-bit hex so `Int.MIN_VALUE` can never produce a negative sign
     * that violates Firestore `isValidId` regex (`^[a-zA-Z0-9_\-]+$`).
     */
    fun tokenDocIdFor(token: String): String {
        val unsignedHash = token.trim().hashCode().toLong() and 0xffffffffL
        return "tok_${unsignedHash.toString(16)}"
    }

    suspend fun persistDeviceToken(
        context: Context,
        db: FirebaseFirestore,
        uid: String,
        token: String,
        activeProfileId: String = "primary"
    ) {
        if (uid.isBlank() || token.isBlank()) return
        val docId = tokenDocIdFor(token)
        val deviceModel = "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(80)
        val osVersion = "Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})"
        val timezoneId = java.util.TimeZone.getDefault().id.take(64)
        db.collection("users").document(uid)
            .collection("fcmTokens").document(docId)
            .set(
                mapOf(
                    "userId" to uid,
                    "profileId" to activeProfileId.ifBlank { "primary" },
                    "token" to token.take(400),
                    "platform" to "ANDROID",
                    "deviceModel" to deviceModel,
                    "appVersion" to BuildConfig.VERSION_NAME,
                    "osVersion" to osVersion,
                    "timezoneId" to timezoneId,
                    "active" to true,
                    "lastRefreshedEpochMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Log.d(FCM_TAG, "Persisted FCM token doc=$docId tz=$timezoneId profile=$activeProfileId")
    }

    suspend fun deactivateCurrentDeviceToken(
        db: FirebaseFirestore,
        uid: String
    ) {
        if (uid.isBlank()) return
        try {
            val token = FirebaseMessaging.getInstance().token.await()
            if (!token.isNullOrBlank()) {
                val docId = tokenDocIdFor(token)
                db.collection("users").document(uid)
                    .collection("fcmTokens").document(docId)
                    .update(
                        mapOf(
                            "active" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
        } catch (e: Exception) {
            Log.w(FCM_TAG, "Skipped FCM token deactivation on logout: ${e.message}")
        }
    }
}

/**
 * Firebase Cloud Messaging service handling:
 * 1. Device FCM token registration & refresh (`users/{uid}/fcmTokens/{tokenId}`)
 * 2. Foreground -> Animated in-app notification banner via [InAppNotificationBus]
 * 3. Background / Closed App -> 8 Categorized Android Notification Channels with deep-link PendingIntents
 * 4. Honest delivery tracking: marks Firestore notification `DISPLAYED` only after actual display.
 */
class FameGramMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(FCM_TAG, "FCM token refreshed")
        val uid = Firebase.auth.currentUser?.uid ?: return
        serviceScope.launch {
            try {
                val dbId = applicationContext.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                FcmTokenManager.persistDeviceToken(
                    context = applicationContext,
                    db = db,
                    uid = uid,
                    token = token
                )
            } catch (e: Exception) {
                Log.w(FCM_TAG, "Failed to persist refreshed FCM token", e)
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val expiresAt = data["expiresAtEpochMs"]?.toLongOrNull() ?: 0L
        if (expiresAt > 0L && System.currentTimeMillis() > expiresAt) {
            Log.d(FCM_TAG, "Ignoring expired FCM payload")
            return
        }

        val title = data["title"]
            ?: message.notification?.title
            ?: "FameGram"
        val body = data["body"]
            ?: message.notification?.body
            ?: "New creator activity waiting for you."
        val type = data["type"]?.uppercase() ?: "SYSTEM"
        val priority = data["priority"]?.uppercase() ?: "NORMAL"
        val actorHandle = data["actorHandle"] ?: "famegram"
        val destination = data["deepLinkDestination"] ?: defaultDestinationForType(type, data)
        val eventId = data["eventId"] ?: message.messageId ?: ""
        val notificationDocId = data["notificationDocId"] ?: eventId

        val payload = DeepLinkPayload(
            destination = destination,
            title = title,
            body = body,
            type = type,
            actorHandle = actorHandle,
            eventId = eventId,
            priority = priority,
            notificationId = notificationDocId
        )

        serviceScope.launch {
            val prefs = loadCurrentUserNotificationPreferences()
            val displayed = NotificationChannels.dispatchNotification(
                context = applicationContext,
                payload = payload,
                preferences = prefs
            )
            val channelId = NotificationChannels.channelForType(type, priority)
            Log.d(
                FCM_TAG,
                "Processed FCM eventId=$eventId type=$type channel=$channelId displayed=$displayed foreground=${AppVisibilityTracker.isInForeground}"
            )
            if (displayed && notificationDocId.isNotBlank()) {
                markNotificationDisplayed(notificationDocId)
            }
        }
    }

    private fun defaultDestinationForType(type: String, data: Map<String, String>): String {
        val conversationId = data["relatedConversationId"].orEmpty()
        val profileId = data["relatedProfileId"].orEmpty()
        val postId = data["relatedPostId"].orEmpty()
        return when (type) {
            "DM", "CELEB", "AI_DM", "GROUP_DM" -> if (conversationId.isNotBlank()) "chat:$conversationId" else "dm_inbox"
            "CALL", "MISSED_CALL" -> "call_history"
            "LIVE", "LIVE_INVITE" -> "live"
            "COLLAB" -> "collaborations"
            "BRAND", "MILESTONE" -> "dashboard"
            "PROMOTION" -> "wallet"
            "REEL", "VIRAL" -> "reels"
            "STORY" -> if (profileId.isNotBlank()) "profile:$profileId" else "home"
            "LIKE", "COMMENT", "SHARE", "SAVE", "MENTION" -> if (postId.isNotBlank()) "post:$postId" else "notifications"
            "FOLLOW" -> if (profileId.isNotBlank()) "profile:$profileId" else "followers"
            "COMMUNITY" -> "communities"
            "DAILY" -> "tasks"
            "ANNOUNCEMENT", "ADMIN_ANNOUNCEMENT", "ADMIN", "SECURITY", "ACCOUNT_UPDATE", "ACCOUNT_STATUS", "BILLING", "SUBSCRIPTION", "IMPORTANT_UPDATE" -> "notifications"
            else -> "notifications"
        }
    }

    private suspend fun loadCurrentUserNotificationPreferences(): NotificationPreferences {
        val uid = Firebase.auth.currentUser?.uid ?: return NotificationPreferences()
        return try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val snap = db.collection("users").document(uid)
                .collection("preferences").document("notifications")
                .get()
                .await()
            snap.toObject(NotificationPreferences::class.java) ?: NotificationPreferences(userId = uid)
        } catch (e: Exception) {
            Log.w(FCM_TAG, "Falling back to default notification prefs", e)
            NotificationPreferences(userId = uid)
        }
    }

    private suspend fun markNotificationDisplayed(notificationDocId: String) {
        val uid = Firebase.auth.currentUser?.uid ?: return
        try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            db.collection("users").document(uid)
                .collection("notifications").document(notificationDocId)
                .update("deliveryStatus", "DISPLAYED")
                .await()
        } catch (_: Exception) {
            // Non-fatal telemetry update
        }
    }
}
