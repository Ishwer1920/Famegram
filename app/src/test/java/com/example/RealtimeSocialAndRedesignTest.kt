package com.example

import com.example.engine.WorldClockEngine
import com.example.model.CallSession
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import com.example.model.GroupChatThread
import com.example.model.LiveStreamSession
import com.example.model.NotificationPreferences
import com.example.notifications.NotificationChannels
import com.example.webrtc.LiveStreamQuality
import com.example.webrtc.RealtimeMediaConfig
import com.example.webrtc.RealtimeSessionEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RealtimeSocialAndRedesignTest {

    @Test
    fun `formatCallDuration renders mm ss and hh mm ss accurately`() {
        assertEquals("00:00", RealtimeSessionEngine.formatCallDuration(0L))
        assertEquals("00:45", RealtimeSessionEngine.formatCallDuration(45L))
        assertEquals("02:15", RealtimeSessionEngine.formatCallDuration(135L))
        assertEquals("01:05:09", RealtimeSessionEngine.formatCallDuration(3909L))
        assertEquals("00:00", RealtimeSessionEngine.formatCallDuration(-10L))
    }

    @Test
    fun `createLocalSignalingOfferPayload includes session media flags and ice url`() {
        val offer = RealtimeSessionEngine.createLocalSignalingOfferPayload(
            sessionId = "live_test_1",
            mediaType = "LIVE_BROADCAST",
            cameraEnabled = true,
            micEnabled = false
        )
        assertTrue(offer.contains("v=0|session=live_test_1"))
        assertTrue(offer.contains("type=LIVE_BROADCAST"))
        assertTrue(offer.contains("video=true"))
        assertTrue(offer.contains("audio=false"))
        assertTrue(offer.contains("ice="))
    }

    @Test
    fun `selectAdaptiveQuality scales cleanly with network score and reconnecting state`() {
        assertEquals(LiveStreamQuality.AUTO_HD, RealtimeSessionEngine.selectAdaptiveQuality(90, false))
        assertEquals(LiveStreamQuality.BALANCED, RealtimeSessionEngine.selectAdaptiveQuality(55, false))
        assertEquals(LiveStreamQuality.LOW_BANDWIDTH, RealtimeSessionEngine.selectAdaptiveQuality(20, false))
        assertEquals(LiveStreamQuality.RECONNECTING, RealtimeSessionEngine.selectAdaptiveQuality(95, true))
    }

    @Test
    fun `worldClockEngine routes CALL and LIVE notification preferences`() {
        val enabled = NotificationPreferences(callsEnabled = true, liveStreamsEnabled = true)
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(enabled, "CALL"))
        assertTrue(WorldClockEngine.isNotificationTypeEnabled(enabled, "LIVE"))

        val disabled = NotificationPreferences(callsEnabled = false, liveStreamsEnabled = false)
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(disabled, "CALL"))
        assertFalse(WorldClockEngine.isNotificationTypeEnabled(disabled, "LIVE"))
    }

    @Test
    fun `notificationChannels maps CALL and LIVE to dedicated channel IDs`() {
        assertEquals(NotificationChannels.CHANNEL_CALLS, NotificationChannels.channelForType("CALL"))
        assertEquals(NotificationChannels.CHANNEL_LIVE_ACTIVITY, NotificationChannels.channelForType("LIVE"))
    }

    @Test
    fun `v4 models hold expected defaults for carousel, live, calls, and group chats`() {
        val post = CreatorPost(
            mediaType = "PHOTO",
            mediaKey = "preset_fashion",
            mediaKeys = listOf("preset_fashion", "preset_studio"),
            filterPreset = "NOIR",
            audience = "FOLLOWERS",
            status = "SCHEDULED",
            scheduledForEpochMs = 1_900_000_000_000L
        )
        assertEquals(2, post.mediaKeys.size)
        assertEquals("NOIR", post.filterPreset)
        assertEquals("SCHEDULED", post.status)

        val story = CreatorStory(
            pollQuestion = "Drop new vlog tonight?",
            pollOptions = listOf("Yes!", "Tomorrow"),
            audience = "CLOSE_FRIENDS"
        )
        assertEquals(2, story.pollOptions.size)
        assertEquals("CLOSE_FRIENDS", story.audience)

        val live = LiveStreamSession(title = "Studio Q&A", status = "LIVE", viewerCount = 0L)
        assertEquals(0L, live.viewerCount)
        assertTrue(RealtimeMediaConfig.humanReadableTransportNotice().isNotBlank())

        val call = CallSession(peerName = "Aria", callType = "VIDEO", direction = "OUTGOING", status = "RINGING")
        assertEquals("VIDEO", call.callType)

        val group = GroupChatThread(name = "Creator Squad", memberIds = listOf("c1", "c2"))
        assertEquals(2, group.memberIds.size)
    }
}
