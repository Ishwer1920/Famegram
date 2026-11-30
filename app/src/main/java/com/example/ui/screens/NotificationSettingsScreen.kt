package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.NotificationPreferences
import com.example.notifications.NotificationChannels
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCoral
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandMagenta
import com.example.ui.theme.BrandViolet

/**
 * Full Android Push Notification & Preference Control Center (Phase 12).
 *
 * - Syncs real Android OS notification permission & all 8 channel statuses on ON_RESUME
 * - Android 13+ (`POST_NOTIFICATIONS`) clear Allow / Not Now rationale
 * - Direct shortcut to Android System Notification Settings
 * - All 18 granular category toggles persisted in Firestore (`users/{uid}/preferences/notifications`)
 * - Honest delivery disclosure explaining Android DND, channels & Doze behavior
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationSettingsScreen(
    preferences: NotificationPreferences,
    onBack: () -> Unit,
    onUpdatePreferences: (NotificationPreferences) -> Unit,
    onSendTestNotification: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var diagnostics by remember {
        mutableStateOf(NotificationChannels.inspectDeviceDiagnostics(context))
    }
    val permissionGranted = diagnostics.postNotificationsGranted && diagnostics.areNotificationsEnabled
    var permissionDismissedThisSession by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                NotificationChannels.ensureChannelsCreated(context)
                diagnostics = NotificationChannels.inspectDeviceDiagnostics(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            NotificationChannels.ensureChannelsCreated(context)
        }
        diagnostics = NotificationChannels.inspectDeviceDiagnostics(context)
    }

    fun openSystemNotificationSettings() {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
        }
        context.startActivity(intent)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text("Notification Settings", fontWeight = FontWeight.Bold) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("notif_settings_back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Android System Permission & Real Channel Health Card
            item(key = "permission_status") {
                val enabledChannelCount = diagnostics.channels.count { it.enabled }
                val totalChannels = diagnostics.channels.size
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(
                        1.2.dp,
                        if (permissionGranted) BrandEmerald.copy(alpha = 0.6f) else BrandAmber.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = if (permissionGranted) Icons.Default.NotificationsActive else Icons.Default.NotificationsOff,
                                contentDescription = null,
                                tint = if (permissionGranted) BrandEmerald else BrandAmber,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (permissionGranted) "Android Push Alerts Active" else "Enable Push Notifications",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (permissionGranted) {
                                        "OS Permission: Granted • $enabledChannelCount/$totalChannels Android channels active (Messages, Calls, Social, Reels & Stories, Creator Deals, Live, Announcements, Important Updates)."
                                    } else {
                                        "Allow notifications to receive real-time messages, calls, follower waves, live streams, and important FameGram updates."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissionDismissedThisSession) {
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandMagenta),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("notif_request_permission_btn")
                                ) {
                                    Text("Allow", color = Color.White, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { permissionDismissedThisSession = true },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("notif_not_now_btn")
                                ) {
                                    Text("Not Now")
                                }
                            }
                            OutlinedButton(
                                onClick = { openSystemNotificationSettings() },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("notif_system_settings_btn")
                            ) {
                                Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("System Channels")
                            }
                        }

                        if (permissionGranted) {
                            OutlinedButton(
                                onClick = onSendTestNotification,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("notif_send_test_btn")
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Verify Local Device Notification")
                            }
                        }
                    }
                }
            }

            // Master & Delivery Controls
            item(key = "delivery_controls") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Delivery & Privacy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        PrefToggleRow(
                            title = "Master Push Notifications",
                            subtitle = "Deliver notifications to the Android tray while FameGram is in the background",
                            checked = preferences.pushMasterEnabled,
                            tag = "pref_master_push"
                        ) { onUpdatePreferences(preferences.copy(pushMasterEnabled = it)) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow(
                            title = "In-App Animated Banners",
                            subtitle = "Show sleek top slide-down banners while you are using FameGram",
                            checked = preferences.inAppBannersEnabled,
                            tag = "pref_inapp_banners"
                        ) { onUpdatePreferences(preferences.copy(inAppBannersEnabled = it)) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow(
                            title = "Sound",
                            subtitle = "Play notification chime on incoming alerts",
                            checked = preferences.soundEnabled,
                            tag = "pref_sound"
                        ) { onUpdatePreferences(preferences.copy(soundEnabled = it)) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow(
                            title = "Vibration",
                            subtitle = "Gentle haptic buzz for priority messages and invites",
                            checked = preferences.vibrationEnabled,
                            tag = "pref_vibration"
                        ) { onUpdatePreferences(preferences.copy(vibrationEnabled = it)) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow(
                            title = "Hide Preview on Lock Screen",
                            subtitle = "Mask sender names & message previews on the lock screen",
                            checked = preferences.hideLockScreenPreview,
                            tag = "pref_lock_privacy"
                        ) { onUpdatePreferences(preferences.copy(hideLockScreenPreview = it)) }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow(
                            title = "Group Similar Notifications",
                            subtitle = "Bundle likes, comments, and followers cleanly so your tray stays tidy",
                            checked = preferences.groupNotifications,
                            tag = "pref_grouping"
                        ) { onUpdatePreferences(preferences.copy(groupNotifications = it)) }
                    }
                }
            }

            // Quiet Hours
            item(key = "quiet_hours") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.Bedtime, contentDescription = null, tint = BrandViolet)
                                Column {
                                    Text("Quiet Hours", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    val activeTz = preferences.timezoneId.ifBlank { java.util.TimeZone.getDefault().id }
                                    Text(
                                        text = if (preferences.quietHoursEnabled) {
                                            "Muted ${formatHourLabel(preferences.quietHoursStartHour)} – ${formatHourLabel(preferences.quietHoursEndHour)} ($activeTz)"
                                        } else {
                                            "Pause non-urgent alerts overnight while you sleep ($activeTz)"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Switch(
                                checked = preferences.quietHoursEnabled,
                                onCheckedChange = { onUpdatePreferences(preferences.copy(quietHoursEnabled = it)) },
                                modifier = Modifier.testTag("pref_quiet_hours_switch")
                            )
                        }

                        if (preferences.quietHoursEnabled) {
                            Text("Quiet Window Presets", style = MaterialTheme.typography.labelMedium, color = BrandAmber, fontWeight = FontWeight.Bold)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Triple("10 PM–7 AM", 22, 7),
                                    Triple("11 PM–7 AM", 23, 7),
                                    Triple("12 AM–8 AM", 0, 8)
                                ).forEach { (label, start, end) ->
                                    val selected = preferences.quietHoursStartHour == start && preferences.quietHoursEndHour == end
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            onUpdatePreferences(
                                                preferences.copy(
                                                    quietHoursStartHour = start,
                                                    quietHoursEndHour = end
                                                )
                                            )
                                        },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // All 18 Granular Category Toggles
            item(key = "category_toggles") {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Notification Categories (18)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        PrefToggleRow("Voice & Video Calls", "Incoming call rings & missed call alerts", preferences.callsEnabled, "cat_calls") {
                            onUpdatePreferences(preferences.copy(callsEnabled = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Live Streams & Go Live", "When creators go live or guests request your stage", preferences.liveStreamsEnabled, "cat_live") {
                            onUpdatePreferences(preferences.copy(liveStreamsEnabled = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("New Followers", "Follower gains & returning audience waves", preferences.newFollowers, "cat_followers") {
                            onUpdatePreferences(preferences.copy(newFollowers = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Post Likes", "Gradual like milestones on your posts", preferences.postLikes, "cat_likes") {
                            onUpdatePreferences(preferences.copy(postLikes = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Comments & Replies", "New fan and creator comments", preferences.comments, "cat_comments") {
                            onUpdatePreferences(preferences.copy(comments = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Post Shares", "When fans share your posts & reels", preferences.postShares, "cat_shares") {
                            onUpdatePreferences(preferences.copy(postShares = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Post Saves & Bookmarks", "When creators bookmark your content", preferences.postSaves, "cat_saves") {
                            onUpdatePreferences(preferences.copy(postSaves = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Reel Engagement & Viral Boosts", "Trending Reels discovery & viral surges", preferences.reelEngagement, "cat_reels") {
                            onUpdatePreferences(preferences.copy(reelEngagement = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Story Activity", "Story views, emoji reactions & replies", preferences.storyActivity, "cat_stories") {
                            onUpdatePreferences(preferences.copy(storyActivity = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Direct Messages", "Incoming DMs and message requests", preferences.directMessages, "cat_dms") {
                            onUpdatePreferences(preferences.copy(directMessages = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("AI Celebrity & Friend Messages", "Proactive check-ins & AI DM replies", preferences.aiMessages, "cat_ai_dms") {
                            onUpdatePreferences(preferences.copy(aiMessages = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Collaboration Invites", "Joint posts, reels & creator collabs", preferences.collaborations, "cat_collabs") {
                            onUpdatePreferences(preferences.copy(collaborations = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Brand Sponsorships & Promotions", "New brand offers, payouts & promotion updates", preferences.brandOpportunities, "cat_brands") {
                            onUpdatePreferences(preferences.copy(brandOpportunities = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Creator Milestones", "10 -> 100M follower milestones & badges", preferences.creatorMilestones, "cat_milestones") {
                            onUpdatePreferences(preferences.copy(creatorMilestones = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Daily Rewards & Streaks", "Daily login check-in reminders", preferences.dailyRewards, "cat_daily") {
                            onUpdatePreferences(preferences.copy(dailyRewards = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Communities & Events", "Community discussions, polls & live events", preferences.events, "cat_events") {
                            onUpdatePreferences(preferences.copy(events = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Admin Announcements & Releases", "Official FameGram feature drops & news", preferences.adminAnnouncements, "cat_admin_announcements") {
                            onUpdatePreferences(preferences.copy(adminAnnouncements = it))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        PrefToggleRow("Important Account & Billing Updates", "Security alerts, account status & subscription notices", preferences.importantAccountUpdates, "cat_important_updates") {
                            onUpdatePreferences(preferences.copy(importantAccountUpdates = it))
                        }
                    }
                }
            }

            // Honest Android Delivery & DND Disclosure
            item(key = "delivery_note") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = BrandCoral, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Honest Android Platform Notice: FameGram strictly respects Android OS notification permissions, per-channel settings, Do Not Disturb (DND), and battery optimization/Doze mode. No app can override system-disabled notifications or DND unless you manually grant an override for the \"Important Updates\" channel in Android System Settings.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(tag)
        )
    }
}

private fun formatHourLabel(hour: Int): String {
    val h = hour.coerceIn(0, 23)
    return when {
        h == 0 -> "12:00 AM"
        h < 12 -> "$h:00 AM"
        h == 12 -> "12:00 PM"
        else -> "${h - 12}:00 PM"
    }
}
