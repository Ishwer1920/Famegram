package com.example.notifications

import android.util.Log
import com.example.R
import com.example.model.NotificationPreferences
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

private const val FCM_TAG = "FameGramFCM"

/**
 * Firebase Cloud Messaging service handling:
 * 1. Device FCM token registration & refresh (`users/{uid}/fcmTokens/{tokenId}`)
 * 2. Foreground -> Animated in-app notification banner via [InAppNotificationBus]
 * 3. Background -> Categorized Android Notification Channels with deep-link PendingIntents
 */
class FameGramMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(FCM_TAG, "FCM token refreshed")
        val uid = Firebase.auth.currentUser?.uid ?: return
        serviceScope.launch {
            persistTokenForUser(uid, token)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val data = message.data
        val title = data["title"]
            ?: message.notification?.title
            ?: "FameGram"
        val body = data["body"]
            ?: message.notification?.body
            ?: "New creator activity waiting for you."
        val type = data["type"]?.uppercase() ?: "SYSTEM"
        val actorHandle = data["actorHandle"] ?: "famegram"
        val destination = data["deepLinkDestination"] ?: defaultDestinationForType(type, data)
        val eventId = data["eventId"] ?: message.messageId ?: ""

        val payload = DeepLinkPayload(
            destination = destination,
            title = title,
            body = body,
            type = type,
            actorHandle = actorHandle,
            eventId = eventId
        )

        serviceScope.launch {
            val prefs = loadCurrentUserNotificationPreferences()
            NotificationChannels.dispatchNotification(
                context = applicationContext,
                payload = payload,
                preferences = prefs
            )
        }
    }

    private fun defaultDestinationForType(type: String, data: Map<String, String>): String {
        val conversationId = data["relatedConversationId"].orEmpty()
        val profileId = data["relatedProfileId"].orEmpty()
        return when (type) {
            "DM", "CELEB", "AI_DM" -> if (conversationId.isNotBlank()) "chat:$conversationId" else "dm_inbox"
            "COLLAB" -> "collaborations"
            "BRAND", "MILESTONE" -> "dashboard"
            "REEL", "VIRAL" -> "reels"
            "FOLLOW" -> if (profileId.isNotBlank()) "profile:$profileId" else "followers"
            "DAILY" -> "tasks"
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

    private suspend fun persistTokenForUser(uid: String, token: String) {
        try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val tokenDocId = "tok_${kotlin.math.abs(token.hashCode())}"
            db.collection("users").document(uid)
                .collection("fcmTokens").document(tokenDocId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "token" to token.take(400),
                        "platform" to "ANDROID",
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        } catch (e: Exception) {
            Log.w(FCM_TAG, "Failed to persist refreshed FCM token", e)
        }
    }
}
