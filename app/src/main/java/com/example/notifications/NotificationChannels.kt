package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.engine.WorldClockEngine
import com.example.model.NotificationPreferences
import java.util.Calendar
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Tracks whether FameGram is currently visible in the foreground so incoming FCM pushes
 * can display an animated in-app notification banner instead of duplicating a system tray alert.
 */
object AppVisibilityTracker {
    private val foregroundFlag = AtomicBoolean(false)

    val isInForeground: Boolean
        get() = foregroundFlag.get()

    fun onForeground() {
        foregroundFlag.set(true)
    }

    fun onBackground() {
        foregroundFlag.set(false)
    }
}

/**
 * Structured deep-link payload passed via notification intents or foreground banners.
 */
data class DeepLinkPayload(
    val destination: String = "notifications", // notifications, home, reels, chat:<id>, profile:<id>, story:<id>, collaborations, dashboard, premium
    val title: String = "FameGram",
    val body: String = "",
    val type: String = "SYSTEM",
    val actorHandle: String = "famegram",
    val eventId: String = ""
)

/**
 * Process-wide bus for foreground push banners delivered by FCM or local world ticks.
 */
object InAppNotificationBus {
    private val _events = MutableSharedFlow<DeepLinkPayload>(extraBufferCapacity = 12)
    val events: SharedFlow<DeepLinkPayload> = _events.asSharedFlow()

    fun emit(payload: DeepLinkPayload) {
        _events.tryEmit(payload)
    }
}

/**
 * Central Android Notification Channel registry and system-tray dispatcher for FameGram.
 *
 * Implements all 5 required channels:
 * - `famegram_messages`: Direct & AI Messages (HIGH)
 * - `famegram_social_activity`: Followers, Likes, Comments, Reels, Stories (DEFAULT)
 * - `famegram_creator_opportunities`: Collaborations & Brand Deals (HIGH)
 * - `famegram_game_events`: Milestones, Daily Rewards & VIP Events (DEFAULT)
 * - `famegram_system_updates`: System & Billing Notices (LOW)
 */
object NotificationChannels {
    const val CHANNEL_MESSAGES = "famegram_messages"
    const val CHANNEL_SOCIAL_ACTIVITY = "famegram_social_activity"
    const val CHANNEL_CALLS = "famegram_calls"
    const val CHANNEL_LIVE_ACTIVITY = "famegram_live_activity"
    const val CHANNEL_CREATOR_OPPORTUNITIES = "famegram_creator_opportunities"
    const val CHANNEL_GAME_EVENTS = "famegram_game_events"
    const val CHANNEL_SYSTEM_UPDATES = "famegram_system_updates"

    const val EXTRA_DEEP_LINK_DESTINATION = "famegram_deep_link_destination"
    const val EXTRA_NOTIFICATION_TYPE = "famegram_notification_type"
    const val EXTRA_EVENT_ID = "famegram_event_id"

    private const val GROUP_SOCIAL = "com.aistudio.famegram.GROUP_SOCIAL"
    private const val GROUP_MESSAGES = "com.aistudio.famegram.GROUP_MESSAGES"
    private const val SUMMARY_SOCIAL_ID = 9001
    private const val SUMMARY_MESSAGES_ID = 9002

    fun ensureChannelsCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val channels = listOf(
            NotificationChannel(
                CHANNEL_MESSAGES,
                "Direct & AI Messages",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Direct messages, group messages, celebrity AI replies, and story replies."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_SOCIAL_ACTIVITY,
                "Social Activity",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "New followers, post likes, comments, reel boosts, and story views."
            },
            NotificationChannel(
                CHANNEL_CALLS,
                "Voice & Video Calls",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Incoming voice/video call alerts and missed call notifications."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_LIVE_ACTIVITY,
                "Live Streams",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Live stream starts, guest invitations, and live updates."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_CREATOR_OPPORTUNITIES,
                "Creator Opportunities",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Collaboration invites, brand sponsorships, and VIP event invites."
                enableVibration(true)
            },
            NotificationChannel(
                CHANNEL_GAME_EVENTS,
                "Milestones & Rewards",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Follower milestones, daily login rewards, and creator awards."
            },
            NotificationChannel(
                CHANNEL_SYSTEM_UPDATES,
                "System & Account Updates",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Subscription sync, cloud save, and simulation updates."
            }
        )
        manager.createNotificationChannels(channels)
    }

    fun channelForType(type: String): String = when (type.uppercase()) {
        "DM", "CELEB", "AI_DM" -> CHANNEL_MESSAGES
        "CALL" -> CHANNEL_CALLS
        "LIVE" -> CHANNEL_LIVE_ACTIVITY
        "FOLLOW", "LIKE", "COMMENT", "REEL", "STORY", "VIRAL" -> CHANNEL_SOCIAL_ACTIVITY
        "COLLAB", "BRAND" -> CHANNEL_CREATOR_OPPORTUNITIES
        "MILESTONE", "DAILY", "EVENT" -> CHANNEL_GAME_EVENTS
        else -> CHANNEL_SYSTEM_UPDATES
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun extractDeepLinkFromIntent(intent: Intent?): String? {
        if (intent == null) return null
        return intent.getStringExtra(EXTRA_DEEP_LINK_DESTINATION)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: intent.getStringExtra("deepLinkDestination")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
    }

    /**
     * Dispatches either a foreground in-app banner or an Android system notification
     * while honoring master push switch, category toggles, quiet hours, lock-screen preview privacy,
     * sound/vibration toggles, and notification grouping.
     */
    fun dispatchNotification(
        context: Context,
        payload: DeepLinkPayload,
        preferences: NotificationPreferences = NotificationPreferences(),
        forceSystemTray: Boolean = false
    ) {
        if (!WorldClockEngine.isNotificationTypeEnabled(preferences, payload.type)) {
            return
        }

        val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val inQuietHours = WorldClockEngine.isInQuietHours(preferences, currentHour)

        // Foreground routing -> Animated in-app banner
        if (AppVisibilityTracker.isInForeground && !forceSystemTray) {
            if (preferences.inAppBannersEnabled && !inQuietHours) {
                InAppNotificationBus.emit(payload)
            }
            return
        }

        // Background routing -> Android Notification Tray
        if (!preferences.pushMasterEnabled) return
        if (inQuietHours) return
        if (!hasNotificationPermission(context)) return

        ensureChannelsCreated(context)

        val channelId = channelForType(payload.type)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DEEP_LINK_DESTINATION, payload.destination)
            putExtra(EXTRA_NOTIFICATION_TYPE, payload.type)
            putExtra(EXTRA_EVENT_ID, payload.eventId)
        }

        val requestCode = (payload.eventId.ifBlank { "${payload.type}_${payload.destination}_${System.currentTimeMillis()}" }).hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            requestCode,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val isMessageChannel = channelId == CHANNEL_MESSAGES
        val groupKey = if (isMessageChannel) GROUP_MESSAGES else GROUP_SOCIAL

        val publicVersion = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("FameGram")
            .setContentText("You have new creator activity")
            .build()

        val displayTitle = payload.title.ifBlank { "FameGram" }
        val displayBody = if (preferences.hideLockScreenPreview) {
            "Tap to open FameGram activity"
        } else {
            payload.body.ifBlank { "New activity on your creator profile" }
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
            .setStyle(NotificationCompat.BigTextStyle().bigText(displayBody))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setVisibility(
                if (preferences.hideLockScreenPreview) {
                    NotificationCompat.VISIBILITY_PRIVATE
                } else {
                    NotificationCompat.VISIBILITY_PUBLIC
                }
            )
            .setPublicVersion(publicVersion)
            .setPriority(
                if (channelId == CHANNEL_MESSAGES || channelId == CHANNEL_CREATOR_OPPORTUNITIES) {
                    NotificationCompat.PRIORITY_HIGH
                } else {
                    NotificationCompat.PRIORITY_DEFAULT
                }
            )

        if (!preferences.soundEnabled) {
            builder.setSilent(true)
        }
        if (!preferences.vibrationEnabled) {
            builder.setVibrate(longArrayOf(0L))
        }
        if (preferences.groupNotifications) {
            builder.setGroup(groupKey)
        }

        val notificationId = kotlin.math.abs(requestCode).coerceAtLeast(100)
        try {
            val nm = NotificationManagerCompat.from(context)
            nm.notify(notificationId, builder.build())

            if (preferences.groupNotifications) {
                val summary = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle(if (isMessageChannel) "FameGram Messages" else "FameGram Activity")
                    .setContentText("New notifications waiting")
                    .setGroup(groupKey)
                    .setGroupSummary(true)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()
                nm.notify(if (isMessageChannel) SUMMARY_MESSAGES_ID else SUMMARY_SOCIAL_ID, summary)
            }
        } catch (_: SecurityException) {
            // Gracefully ignore if permission was revoked concurrently by the user
        }
    }
}
