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
    val destination: String = "notifications",
    val title: String = "FameGram",
    val body: String = "",
    val type: String = "SYSTEM",
    val actorHandle: String = "famegram",
    val eventId: String = "",
    val priority: String = "NORMAL", // NORMAL, IMPORTANT, URGENT
    val notificationId: String = ""
)

data class ChannelHealthStatus(
    val channelId: String,
    val channelName: String,
    val importance: Int,
    val isEnabledInSystem: Boolean
) {
    val enabled: Boolean get() = isEnabledInSystem
}

data class DeviceNotificationDiagnostics(
    val permissionGranted: Boolean,
    val notificationsEnabledAtAppLevel: Boolean,
    val channels: List<ChannelHealthStatus>
) {
    val postNotificationsGranted: Boolean get() = permissionGranted
    val areNotificationsEnabled: Boolean get() = notificationsEnabledAtAppLevel
}

/**
 * Process-wide bus for foreground push banners delivered by FCM or local world ticks.
 */
object InAppNotificationBus {
    private val _events = MutableSharedFlow<DeepLinkPayload>(extraBufferCapacity = 16)
    val events: SharedFlow<DeepLinkPayload> = _events.asSharedFlow()

    fun emit(payload: DeepLinkPayload) {
        _events.tryEmit(payload)
    }
}

/**
 * Central Android Notification Channel registry and system-tray dispatcher for FameGram (Phase 12).
 *
 * Implements all 8 dedicated channels without duplicates:
 * 1. `famegram_messages`             — Direct Messages (HIGH)
 * 2. `famegram_calls`                — Calls (HIGH)
 * 3. `famegram_social_activity`      — Social Activity (DEFAULT)
 * 4. `famegram_reels_stories`        — Reels and Stories (DEFAULT)
 * 5. `famegram_creator_opportunities`— Creator Opportunities (HIGH)
 * 6. `famegram_live_activity`        — Live Events (HIGH)
 * 7. `famegram_admin_announcements`  — Admin Announcements (DEFAULT)
 * 8. `famegram_important_updates`    — Important Account Updates (HIGH)
 *
 * Strictly respects Android POST_NOTIFICATIONS permission, system channel blocks, and user DND.
 */
object NotificationChannels {
    const val CHANNEL_MESSAGES = "famegram_messages"
    const val CHANNEL_CALLS = "famegram_calls"
    const val CHANNEL_SOCIAL_ACTIVITY = "famegram_social_activity"
    const val CHANNEL_REELS_STORIES = "famegram_reels_stories"
    const val CHANNEL_CREATOR_OPPORTUNITIES = "famegram_creator_opportunities"
    const val CHANNEL_LIVE_ACTIVITY = "famegram_live_activity"
    const val CHANNEL_ADMIN_ANNOUNCEMENTS = "famegram_admin_announcements"
    const val CHANNEL_IMPORTANT_UPDATES = "famegram_important_updates"

    // Legacy alias kept for compatibility with earlier code references
    const val CHANNEL_GAME_EVENTS = CHANNEL_CREATOR_OPPORTUNITIES
    const val CHANNEL_SYSTEM_UPDATES = CHANNEL_ADMIN_ANNOUNCEMENTS

    const val EXTRA_DEEP_LINK_DESTINATION = "famegram_deep_link_destination"
    const val EXTRA_NOTIFICATION_TYPE = "famegram_notification_type"
    const val EXTRA_EVENT_ID = "famegram_event_id"
    const val EXTRA_NOTIFICATION_DOC_ID = "famegram_notification_doc_id"

    private const val GROUP_SOCIAL = "com.aistudio.famegram.GROUP_SOCIAL"
    private const val GROUP_MESSAGES = "com.aistudio.famegram.GROUP_MESSAGES"
    private const val SUMMARY_SOCIAL_ID = 9001
    private const val SUMMARY_MESSAGES_ID = 9002
    private const val DEDUP_TTL_MS = 5L * 60_000L
    private const val DEDUP_MAX_ENTRIES = 120

    private val recentDispatchedEvents = object : LinkedHashMap<String, Long>(DEDUP_MAX_ENTRIES + 1, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean {
            return size > DEDUP_MAX_ENTRIES
        }
    }

    /**
     * Returns `true` if [eventKey] was already dispatched within the last 5 minutes,
     * otherwise records it and returns `false`. Prevents duplicate notifications when
     * both WorkManager and FCM deliver the same event.
     */
    @Synchronized
    fun checkAndRecordDuplicate(eventKey: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val clean = eventKey.trim()
        if (clean.isEmpty()) return false
        val previous = recentDispatchedEvents[clean]
        if (previous != null && (nowMs - previous) < DEDUP_TTL_MS) {
            return true
        }
        recentDispatchedEvents[clean] = nowMs
        return false
    }

    @Synchronized
    fun clearDeduplicationCacheForTest() {
        recentDispatchedEvents.clear()
    }

    private val CHANNEL_DEFINITIONS = listOf(
        Triple(CHANNEL_MESSAGES, "Direct Messages", NotificationManager.IMPORTANCE_HIGH),
        Triple(CHANNEL_CALLS, "Calls", NotificationManager.IMPORTANCE_HIGH),
        Triple(CHANNEL_SOCIAL_ACTIVITY, "Social Activity", NotificationManager.IMPORTANCE_DEFAULT),
        Triple(CHANNEL_REELS_STORIES, "Reels and Stories", NotificationManager.IMPORTANCE_DEFAULT),
        Triple(CHANNEL_CREATOR_OPPORTUNITIES, "Creator Opportunities", NotificationManager.IMPORTANCE_HIGH),
        Triple(CHANNEL_LIVE_ACTIVITY, "Live Events", NotificationManager.IMPORTANCE_HIGH),
        Triple(CHANNEL_ADMIN_ANNOUNCEMENTS, "Admin Announcements", NotificationManager.IMPORTANCE_DEFAULT),
        Triple(CHANNEL_IMPORTANT_UPDATES, "Important Account Updates", NotificationManager.IMPORTANCE_HIGH)
    )

    fun ensureChannelsCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val descriptions = mapOf(
            CHANNEL_MESSAGES to "Direct messages, AI creator replies, fictional celebrity messages, and group chats.",
            CHANNEL_CALLS to "Incoming voice/video calls and missed call alerts.",
            CHANNEL_SOCIAL_ACTIVITY to "New followers, likes, comments, replies, shares, saves, and mentions.",
            CHANNEL_REELS_STORIES to "Reel milestones, viral surges, story reactions, replies, and story mentions.",
            CHANNEL_CREATOR_OPPORTUNITIES to "Brand deals, sponsorship offers, collaborations, milestones, and promotions.",
            CHANNEL_LIVE_ACTIVITY to "Followed creators going live, live invites, and community live events.",
            CHANNEL_ADMIN_ANNOUNCEMENTS to "Platform announcements, new features, maintenance notices, and community guidelines.",
            CHANNEL_IMPORTANT_UPDATES to "Important account updates, billing updates, and time-sensitive security notices."
        )

        val channels = CHANNEL_DEFINITIONS.map { (id, name, importance) ->
            NotificationChannel(id, name, importance).apply {
                description = descriptions[id].orEmpty()
                enableVibration(importance >= NotificationManager.IMPORTANCE_HIGH)
                setShowBadge(true)
            }
        }
        manager.createNotificationChannels(channels)
    }

    fun channelForType(type: String, priority: String = "NORMAL"): String {
        val upperPriority = priority.uppercase()
        val upperType = type.uppercase()
        if (upperPriority == "IMPORTANT" || upperPriority == "URGENT" || upperPriority == "CRITICAL" ||
            upperType in setOf("SECURITY", "ACCOUNT_UPDATE", "ACCOUNT_STATUS", "BILLING", "SUBSCRIPTION", "UPDATE", "IMPORTANT_UPDATE")
        ) {
            return CHANNEL_IMPORTANT_UPDATES
        }
        return when (upperType) {
            "DM", "CELEB", "AI_DM", "GROUP_DM" -> CHANNEL_MESSAGES
            "CALL", "MISSED_CALL" -> CHANNEL_CALLS
            "LIVE", "LIVE_INVITE" -> CHANNEL_LIVE_ACTIVITY
            "REEL", "STORY", "VIRAL" -> CHANNEL_REELS_STORIES
            "FOLLOW", "LIKE", "COMMENT", "SHARE", "SAVE", "MENTION", "COMMUNITY" -> CHANNEL_SOCIAL_ACTIVITY
            "COLLAB", "BRAND", "MILESTONE", "DAILY", "EVENT", "PROMOTION" -> CHANNEL_CREATOR_OPPORTUNITIES
            "ANNOUNCEMENT", "ADMIN_ANNOUNCEMENT", "ADMIN", "NEW_FEATURE", "MAINTENANCE", "COMMUNITY_GUIDELINE", "SYSTEM" -> CHANNEL_ADMIN_ANNOUNCEMENTS
            else -> CHANNEL_ADMIN_ANNOUNCEMENTS
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        val appEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            appEnabled && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            appEnabled
        }
    }

    fun inspectDeviceDiagnostics(context: Context): DeviceNotificationDiagnostics {
        ensureChannelsCreated(context)
        val permissionOk = hasNotificationPermission(context)
        val appEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        val channelStatuses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            CHANNEL_DEFINITIONS.map { (id, name, defaultImportance) ->
                val ch = nm?.getNotificationChannel(id)
                val imp = ch?.importance ?: defaultImportance
                ChannelHealthStatus(
                    channelId = id,
                    channelName = name,
                    importance = imp,
                    isEnabledInSystem = appEnabled && imp != NotificationManager.IMPORTANCE_NONE
                )
            }
        } else {
            CHANNEL_DEFINITIONS.map { (id, name, defaultImportance) ->
                ChannelHealthStatus(
                    channelId = id,
                    channelName = name,
                    importance = defaultImportance,
                    isEnabledInSystem = appEnabled
                )
            }
        }
        return DeviceNotificationDiagnostics(
            permissionGranted = permissionOk,
            notificationsEnabledAtAppLevel = appEnabled,
            channels = channelStatuses
        )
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

    fun extractNotificationDocId(intent: Intent?): String? {
        if (intent == null) return null
        return intent.getStringExtra(EXTRA_NOTIFICATION_DOC_ID)
            ?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: intent.getStringExtra("notificationDocId")
                ?.trim()
                ?.takeIf { it.isNotEmpty() }
    }

    /**
     * Dispatches either a foreground in-app banner or an Android system notification
     * while honoring master push switch, category toggles, quiet hours, lock-screen preview privacy,
     * sound/vibration toggles, Android permission & channel blocks, and notification grouping.
     *
     * Returns `true` ONLY when a banner or system tray notification was actually displayed.
     */
    fun dispatchNotification(
        context: Context,
        payload: DeepLinkPayload,
        preferences: NotificationPreferences = NotificationPreferences(),
        forceSystemTray: Boolean = false
    ): Boolean {
        val dedupKey = payload.eventId.ifBlank { payload.notificationId }
        if (!forceSystemTray && dedupKey.isNotBlank() && checkAndRecordDuplicate(dedupKey)) {
            return false
        }

        val isUrgentSecurity = payload.priority.equals("URGENT", ignoreCase = true) ||
            payload.priority.equals("CRITICAL", ignoreCase = true) ||
            payload.type.equals("SECURITY", ignoreCase = true)

        if (!isUrgentSecurity && !WorldClockEngine.isNotificationTypeEnabled(preferences, payload.type)) {
            return false
        }

        val inQuietHours = !isUrgentSecurity && WorldClockEngine.isInQuietHoursForTimezone(preferences)

        // Foreground routing -> Animated in-app banner (never duplicates a system tray notification)
        if (AppVisibilityTracker.isInForeground && !forceSystemTray) {
            if (preferences.inAppBannersEnabled && !inQuietHours) {
                InAppNotificationBus.emit(payload)
                return true
            }
            return false
        }

        // Background routing -> Android Notification Tray (strictly respects system permission & channels)
        if (!isUrgentSecurity && !preferences.pushMasterEnabled) return false
        if (inQuietHours) return false
        if (!hasNotificationPermission(context)) return false
        if (forceSystemTray && dedupKey.isNotBlank() && checkAndRecordDuplicate(dedupKey)) {
            return false
        }

        ensureChannelsCreated(context)

        val channelId = channelForType(payload.type, payload.priority)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            val ch = nm?.getNotificationChannel(channelId)
            if (ch != null && ch.importance == NotificationManager.IMPORTANCE_NONE) {
                return false
            }
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_DEEP_LINK_DESTINATION, payload.destination)
            putExtra(EXTRA_NOTIFICATION_TYPE, payload.type)
            putExtra(EXTRA_EVENT_ID, payload.eventId)
            if (payload.notificationId.isNotBlank()) {
                putExtra(EXTRA_NOTIFICATION_DOC_ID, payload.notificationId)
            }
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
            .setSmallIcon(R.drawable.ic_stat_famegram)
            .setContentTitle("FameGram")
            .setContentText("You have new creator activity")
            .build()

        val displayTitle = payload.title.ifBlank { "FameGram" }
        val displayBody = if (preferences.hideLockScreenPreview) {
            "Tap to open FameGram activity"
        } else {
            payload.body.ifBlank { "New activity on your creator profile" }
        }

        val highPriorityChannel = channelId in setOf(
            CHANNEL_MESSAGES,
            CHANNEL_CALLS,
            CHANNEL_LIVE_ACTIVITY,
            CHANNEL_CREATOR_OPPORTUNITIES,
            CHANNEL_IMPORTANT_UPDATES
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_stat_famegram)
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
                if (highPriorityChannel) {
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
        if (preferences.groupNotifications && channelId != CHANNEL_IMPORTANT_UPDATES) {
            builder.setGroup(groupKey)
        }

        val safeId = ((requestCode.toLong() and 0x7fffffffL) % 900_000_000L).toInt().coerceAtLeast(100)
        return try {
            val nm = NotificationManagerCompat.from(context)
            nm.notify(safeId, builder.build())

            if (preferences.groupNotifications && channelId != CHANNEL_IMPORTANT_UPDATES) {
                val summary = NotificationCompat.Builder(context, channelId)
                    .setSmallIcon(R.drawable.ic_stat_famegram)
                    .setContentTitle(if (isMessageChannel) "FameGram Messages" else "FameGram Activity")
                    .setContentText("New notifications waiting")
                    .setGroup(groupKey)
                    .setGroupSummary(true)
                    .setAutoCancel(true)
                    .setContentIntent(pendingIntent)
                    .build()
                nm.notify(if (isMessageChannel) SUMMARY_MESSAGES_ID else SUMMARY_SOCIAL_ID, summary)
            }
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
