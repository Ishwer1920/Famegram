package com.example.engine

data class DiscoveryReelVideo(
    val id: String,
    val personaId: String,
    val title: String,
    val caption: String,
    val hashtags: List<String>,
    val videoUrl: String,
    val thumbnailMediaKey: String,
    val audioTrack: String,
    val durationSec: Long,
    val baseViews: Long,
    val baseLikes: Long,
    val baseComments: Long,
    val baseShares: Long,
    val completionRatePct: Long,
    val trendingTag: String
) {
    val thumbnailKey: String get() = thumbnailMediaKey
    val audioTitle: String get() = audioTrack
    val durationSeconds: Long get() = durationSec
    val creatorHandle: String get() = CelebrityCatalog.findById(personaId)?.handle ?: "famegram"
    val creatorName: String get() = CelebrityCatalog.findById(personaId)?.name ?: title
    val verified: Boolean get() = CelebrityCatalog.findById(personaId)?.verifiedSimulated ?: true
}

typealias CuratedVideoReel = DiscoveryReelVideo

/**
 * Curated real MP4 demonstration video streams (Google Sample Video Bucket) paired with
 * FameGram simulated creators so the Reels feed plays authentic full-screen video via Media3 ExoPlayer.
 */
object ReelsCatalog {

    val DISCOVERY_REELS: List<DiscoveryReelVideo> = listOf(
        DiscoveryReelVideo(
            id = "reel_disc_1",
            personaId = "celeb_mrbeast",
            title = "Ultimate Studio Set Challenge",
            caption = "We built a wild studio challenge in 24 hours—wait until the final reveal!",
            hashtags = listOf("#challenge", "#creatorlife", "#viralreels", "#famegram"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerBlazes.mp4",
            thumbnailMediaKey = "preset_studio",
            audioTrack = "Midnight Neon Pulse • Original Mix",
            durationSec = 15L,
            baseViews = 18_400_000L,
            baseLikes = 2_310_000L,
            baseComments = 84_200L,
            baseShares = 192_000L,
            completionRatePct = 89L,
            trendingTag = "Trending #1"
        ),
        DiscoveryReelVideo(
            id = "reel_disc_2",
            personaId = "inf_arjun",
            title = "Golden Hour Cinematic Escape",
            caption = "Testing handheld framing and color grading on the road. Which shot hits hardest?",
            hashtags = listOf("#cinematography", "#travelreels", "#goldenhour", "#filmmaker"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerEscapes.mp4",
            thumbnailMediaKey = "preset_travel",
            audioTrack = "Golden Hour Lo-Fi • Arjun Creates",
            durationSec = 15L,
            baseViews = 1_920_000L,
            baseLikes = 248_000L,
            baseComments = 6_410L,
            baseShares = 21_500L,
            completionRatePct = 84L,
            trendingTag = "Creator Pick"
        ),
        DiscoveryReelVideo(
            id = "reel_disc_3",
            personaId = "celeb_ranveer",
            title = "High-Energy Street Vibe Drop",
            caption = "Zero chill, maximum energy! Bringing pure cinema straight to your feed.",
            hashtags = listOf("#style", "#energy", "#bts", "#trendingaudio"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerFun.mp4",
            thumbnailMediaKey = "preset_fashion",
            audioTrack = "Mumbai Bass Drop • Club Edit",
            durationSec = 60L,
            baseViews = 9_650_000L,
            baseLikes = 1_140_000L,
            baseComments = 39_800L,
            baseShares = 77_300L,
            completionRatePct = 78L,
            trendingTag = "Viral Audio"
        ),
        DiscoveryReelVideo(
            id = "reel_disc_4",
            personaId = "celeb_cristiano",
            title = "Road Trip & Recovery Mindset",
            caption = "Discipline off the pitch, speed on the highway. Stay hungry every single morning.",
            hashtags = listOf("#mindset", "#motivation", "#lifestyle", "#drive"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerJoyrides.mp4",
            thumbnailMediaKey = "preset_lifestyle",
            audioTrack = "Champion Focus Beat • Trending",
            durationSec = 15L,
            baseViews = 24_800_000L,
            baseLikes = 3_950_000L,
            baseComments = 112_000L,
            baseShares = 264_000L,
            completionRatePct = 92L,
            trendingTag = "Global Hit"
        ),
        DiscoveryReelVideo(
            id = "reel_disc_5",
            personaId = "celeb_khaby",
            title = "When People Overcomplicate Everything",
            caption = "Why do it the hard way when simple works in two seconds?",
            hashtags = listOf("#comedy", "#relatable", "#shortfilm", "#famegram"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/ForBiggerMeltdowns.mp4",
            thumbnailMediaKey = "preset_fashion",
            audioTrack = "Silent Shrug Groove • Remix",
            durationSec = 15L,
            baseViews = 15_200_000L,
            baseLikes = 2_080_000L,
            baseComments = 62_500L,
            baseShares = 185_000L,
            completionRatePct = 91L,
            trendingTag = "Top Comedy"
        ),
        DiscoveryReelVideo(
            id = "reel_disc_6",
            personaId = "celeb_carryminati",
            title = "Off-Road Vlog Behind The Scenes",
            caption = "Took the crew off the map for this weekend shoot. Full breakdown coming soon!",
            hashtags = listOf("#vlog", "#adventure", "#roadtrip", "#indiacreators"),
            videoUrl = "https://commondatastorage.googleapis.com/gtv-videos-bucket/sample/SubaruOutbackOnStreetAndDirt.mp4",
            thumbnailMediaKey = "preset_travel",
            audioTrack = "Dust & Synths • Creator Audio",
            durationSec = 35L,
            baseViews = 7_430_000L,
            baseLikes = 890_000L,
            baseComments = 41_200L,
            baseShares = 53_400L,
            completionRatePct = 81L,
            trendingTag = "Rising Fast"
        )
    )

    fun defaultVideoForPreset(mediaKey: String): String = when (mediaKey) {
        "preset_travel" -> DISCOVERY_REELS[1].videoUrl
        "preset_fashion" -> DISCOVERY_REELS[2].videoUrl
        "preset_lifestyle" -> DISCOVERY_REELS[3].videoUrl
        else -> DISCOVERY_REELS[0].videoUrl
    }
}
