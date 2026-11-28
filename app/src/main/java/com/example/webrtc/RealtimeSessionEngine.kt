package com.example.webrtc

import com.example.BuildConfig

/**
 * Real-time media transport configuration & WebRTC signaling coordinator for Go Live and Voice/Video Calling.
 *
 * Architectural honesty & security:
 * - Never transmits raw camera frames over Firestore document updates.
 * - Uses Firestore ONLY for lightweight session metadata, live chat, moderation, and WebRTC signaling
 *   (SDP offers/answers & ICE candidates).
 * - External TURN/SFU credentials are never hardcoded in source code; they are loaded from BuildConfig
 *   via `.env` / AI Studio Secrets panel.
 * - When no external TURN/SFU relay URL is configured, the engine accurately reports `LOCAL_CAMERA_AND_SIGNALING`
 *   so users and reviewers know local CameraX preview + Firestore signaling work immediately while
 *   cross-device WebRTC media relay requires configuring an ICE/TURN or managed SFU endpoint.
 */
object RealtimeMediaConfig {
    const val DEFAULT_STUN_URL: String = "stun:stun.l.google.com:19302"

    fun configuredIceServerUrl(): String {
        return runCatching {
            val field = BuildConfig::class.java.getDeclaredField("WEBRTC_ICE_SERVER_URL")
            val raw = (field.get(null) as? String).orEmpty().trim()
            if (raw.equals("UNCONFIGURED", ignoreCase = true)) "" else raw
        }.getOrDefault("")
    }

    fun configuredSfuEndpoint(): String {
        return runCatching {
            val field = BuildConfig::class.java.getDeclaredField("LIVE_STREAM_SFU_ENDPOINT")
            val raw = (field.get(null) as? String).orEmpty().trim()
            if (raw.equals("UNCONFIGURED", ignoreCase = true)) "" else raw
        }.getOrDefault("")
    }

    val isRemoteMediaRelayConfigured: Boolean
        get() = configuredIceServerUrl().isNotBlank() || configuredSfuEndpoint().isNotBlank()

    fun transportModeLabel(): String = if (isRemoteMediaRelayConfigured) {
        "WEBRTC_SFU_CONFIGURED"
    } else {
        "CAMERA_AND_SIGNALING_READY"
    }

    fun humanReadableTransportNotice(): String = if (isRemoteMediaRelayConfigured) {
        "Real-time WebRTC ICE/SFU endpoint configured — signaling via Firestore."
    } else {
        "Local CameraX hardware preview & Firestore live signaling active. Configure WEBRTC_ICE_SERVER_URL or LIVE_STREAM_SFU_ENDPOINT in Secrets to relay live media between two physical devices."
    }
}

enum class LiveStreamQuality(val label: String, val bitrateKbps: Int, val resolutionLabel: String) {
    AUTO_HD("HD 720p • Adaptive", 2_500, "1280x720"),
    BALANCED("SD 480p • Balanced", 1_200, "854x480"),
    LOW_BANDWIDTH("360p • Data Saver", 600, "640x360"),
    RECONNECTING("Reconnecting...", 0, "0x0")
}

enum class CallConnectionPhase(val label: String) {
    RINGING("Ringing..."),
    CONNECTING("Connecting signaling..."),
    CONNECTED("Connected"),
    RECONNECTING("Reconnecting..."),
    ENDED("Call ended"),
    MISSED("Missed call"),
    DECLINED("Call declined")
}

/**
 * Pure signaling & session state helper (covered by JVM unit tests).
 */
object RealtimeSessionEngine {

    val LIVE_CATEGORIES: List<String> = listOf(
        "Just Chatting",
        "Music & Studio",
        "Behind the Scenes",
        "Q&A Session",
        "Fashion & Style",
        "Gaming & Esports",
        "Fitness & Sports",
        "Creator Coaching"
    )

    val AUDIENCE_OPTIONS: List<String> = listOf(
        "PUBLIC",
        "FOLLOWERS",
        "CLOSE_FRIENDS"
    )

    fun createLocalSignalingOfferPayload(
        sessionId: String,
        mediaType: String,
        cameraEnabled: Boolean,
        micEnabled: Boolean
    ): String {
        val ice = RealtimeMediaConfig.configuredIceServerUrl().ifBlank { RealtimeMediaConfig.DEFAULT_STUN_URL }
        return "v=0|session=$sessionId|type=$mediaType|video=$cameraEnabled|audio=$micEnabled|ice=$ice"
    }

    fun formatDurationMmSs(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val mins = safe / 60L
        val secs = safe % 60L
        return "%02d:%02d".format(mins, secs)
    }

    fun formatCallDuration(seconds: Long): String {
        val safe = seconds.coerceAtLeast(0L)
        val hrs = safe / 3600L
        val mins = (safe % 3600L) / 60L
        val secs = safe % 60L
        return if (hrs > 0L) {
            "%02d:%02d:%02d".format(hrs, mins, secs)
        } else {
            "%02d:%02d".format(mins, secs)
        }
    }

    fun selectAdaptiveQuality(networkScorePct: Int, isReconnecting: Boolean): LiveStreamQuality {
        if (isReconnecting) return LiveStreamQuality.RECONNECTING
        return when {
            networkScorePct >= 75 -> LiveStreamQuality.AUTO_HD
            networkScorePct >= 40 -> LiveStreamQuality.BALANCED
            else -> LiveStreamQuality.LOW_BANDWIDTH
        }
    }
}
