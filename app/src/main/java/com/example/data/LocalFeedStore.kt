package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.CreatorPost
import com.example.model.CreatorStory
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class LocalNotificationItem(
    val id: String,
    val category: String, // "Growth", "Backlash", "Business", "Live", "Social"
    val title: String,
    val body: String,
    val timestampEpochMs: Long,
    val read: Boolean = false
)

data class LocalChatMessage(
    val id: String,
    val senderHandle: String,
    val isFromPlayer: Boolean,
    val text: String,
    val timestampEpochMs: Long
)

data class LocalInboxThread(
    val id: String,
    val handle: String,
    val displayName: String,
    val isVerified: Boolean, // true = Celebrity / Blue-tick, false = Fan
    val isRequest: Boolean,  // true = in Requests tab until accepted
    val avatarColorHex: String,
    val messages: List<LocalChatMessage>
)

data class ScheduledLiveItem(
    val id: String,
    val title: String,
    val scheduledEpochMs: Long,
    val dateLabel: String,
    val promotedOnFeed: Boolean,
    val hypeMultiplier: Float = 1.0f,
    val completed: Boolean = false
)

data class FlashHighlightItem(
    val id: String,
    val title: String,
    val coverType: String = "MONOGRAM", // "IMAGE" | "MONOGRAM"
    val mediaKey: String = "",
    val monogramText: String = "",
    val gradientIndex: Int = 0,
    val linkedStoryId: String = "",
    val createdEpochMs: Long = System.currentTimeMillis()
)

fun deriveUsernameShortForm(username: String, displayName: String = ""): String {
    val cleanUser = username.trim().removePrefix("@")
    val parts = cleanUser.split(Regex("[._\\-\\s]+")).filter { it.isNotBlank() }
    if (parts.size >= 2) {
        return (parts[0].take(1) + parts[1].take(1)).uppercase()
    }
    if (cleanUser.length >= 2) {
        return cleanUser.take(3).uppercase()
    }
    val nameParts = displayName.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (nameParts.size >= 2) {
        return (nameParts[0].take(1) + nameParts[1].take(1)).uppercase()
    }
    return displayName.trim().take(3).uppercase().ifBlank { "FG" }
}

/**
 * Full on-device persistence for Moments (posts), Flashes (stories), promoted IDs,
 * notifications, Inbox/Requests threads, and scheduled Live sessions so closing
 * and reopening FameGram preserves EVERYTHING reliably.
 */
class LocalFeedStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadPosts(): List<CreatorPost> = runCatching {
        val raw = prefs.getString(KEY_POSTS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    CreatorPost(
                        id = o.optString("id"),
                        userId = o.optString("userId"),
                        mediaType = o.optString("mediaType", "PHOTO"),
                        mediaKey = o.optString("mediaKey", "preset_lifestyle"),
                        mediaKeys = jsonToStringList(o.optJSONArray("mediaKeys")),
                        videoUrl = o.optString("videoUrl"),
                        caption = o.optString("caption"),
                        location = o.optString("location"),
                        audioTrack = o.optString("audioTrack"),
                        taggedUsers = jsonToStringList(o.optJSONArray("taggedUsers")),
                        sponsoredBrand = o.optString("sponsoredBrand"),
                        viralBoost = o.optBoolean("viralBoost", false),
                        likesCount = o.optLong("likesCount", 0L),
                        commentsCount = o.optLong("commentsCount", 0L),
                        sharesCount = o.optLong("sharesCount", 0L),
                        viewsCount = o.optLong("viewsCount", 0L),
                        likedByPlayer = o.optBoolean("likedByPlayer", false),
                        savedByPlayer = o.optBoolean("savedByPlayer", false),
                        sampleComments = jsonToStringList(o.optJSONArray("sampleComments")),
                        targetLikes = o.optLong("targetLikes", 0L),
                        targetComments = o.optLong("targetComments", 0L),
                        targetShares = o.optLong("targetShares", 0L),
                        targetViews = o.optLong("targetViews", 0L),
                        targetFollowers = o.optLong("targetFollowers", 0L),
                        publishedEpochMs = o.optLong("publishedEpochMs", 0L),
                        lastSimulatedEpochMs = o.optLong("lastSimulatedEpochMs", 0L),
                        authorHandle = o.optString("authorHandle"),
                        authorDisplayName = o.optString("authorDisplayName")
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun savePosts(posts: List<CreatorPost>) {
        val arr = JSONArray()
        posts.take(120).forEach { p ->
            arr.put(
                JSONObject().apply {
                    put("id", p.id)
                    put("userId", p.userId)
                    put("mediaType", p.mediaType)
                    put("mediaKey", p.mediaKey)
                    put("mediaKeys", stringListToJson(p.mediaKeys))
                    put("videoUrl", p.videoUrl)
                    put("caption", p.caption)
                    put("location", p.location)
                    put("audioTrack", p.audioTrack)
                    put("taggedUsers", stringListToJson(p.taggedUsers))
                    put("sponsoredBrand", p.sponsoredBrand)
                    put("viralBoost", p.viralBoost)
                    put("likesCount", p.likesCount)
                    put("commentsCount", p.commentsCount)
                    put("sharesCount", p.sharesCount)
                    put("viewsCount", p.viewsCount)
                    put("likedByPlayer", p.likedByPlayer)
                    put("savedByPlayer", p.savedByPlayer)
                    put("sampleComments", stringListToJson(p.sampleComments))
                    put("targetLikes", p.targetLikes)
                    put("targetComments", p.targetComments)
                    put("targetShares", p.targetShares)
                    put("targetViews", p.targetViews)
                    put("targetFollowers", p.targetFollowers)
                    put("publishedEpochMs", p.publishedEpochMs)
                    put("lastSimulatedEpochMs", p.lastSimulatedEpochMs)
                    put("authorHandle", p.authorHandle)
                    put("authorDisplayName", p.authorDisplayName)
                }
            )
        }
        prefs.edit().putString(KEY_POSTS, arr.toString()).apply()
    }

    fun loadStories(): List<CreatorStory> = runCatching {
        val raw = prefs.getString(KEY_STORIES, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        val now = System.currentTimeMillis()
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val expires = o.optLong("expiresAtEpochMs", now + 86_400_000L)
                val highlight = o.optString("highlightTitle")
                // Keep active stories (not expired) and pinned highlights
                if (expires > now || highlight.isNotBlank()) {
                    add(
                        CreatorStory(
                            id = o.optString("id"),
                            userId = o.optString("userId"),
                            mediaType = o.optString("mediaType", "PHOTO"),
                            mediaKey = o.optString("mediaKey", "preset_lifestyle"),
                            videoUrl = o.optString("videoUrl"),
                            overlayText = o.optString("overlayText"),
                            musicTrack = o.optString("musicTrack"),
                            highlightTitle = highlight,
                            viewsCount = o.optLong("viewsCount", 0L),
                            reactionsCount = o.optLong("reactionsCount", 0L),
                            viewers = jsonToStringList(o.optJSONArray("viewers")),
                            replies = jsonToStringList(o.optJSONArray("replies")),
                            publishedEpochMs = o.optLong("publishedEpochMs", 0L),
                            expiresAtEpochMs = expires
                        )
                    )
                }
            }
        }
    }.getOrDefault(emptyList())

    fun saveStories(stories: List<CreatorStory>) {
        val arr = JSONArray()
        stories.take(60).forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("userId", s.userId)
                    put("mediaType", s.mediaType)
                    put("mediaKey", s.mediaKey)
                    put("videoUrl", s.videoUrl)
                    put("overlayText", s.overlayText)
                    put("musicTrack", s.musicTrack)
                    put("highlightTitle", s.highlightTitle)
                    put("viewsCount", s.viewsCount)
                    put("reactionsCount", s.reactionsCount)
                    put("viewers", stringListToJson(s.viewers))
                    put("replies", stringListToJson(s.replies))
                    put("publishedEpochMs", s.publishedEpochMs)
                    put("expiresAtEpochMs", s.expiresAtEpochMs)
                }
            )
        }
        prefs.edit().putString(KEY_STORIES, arr.toString()).apply()
    }

    fun loadPromotedIds(): Set<String> =
        prefs.getStringSet(KEY_PROMOTED_IDS, emptySet())?.toSet().orEmpty()

    fun savePromotedIds(ids: Set<String>) {
        prefs.edit().putStringSet(KEY_PROMOTED_IDS, ids).apply()
    }

    fun loadNotifications(): List<LocalNotificationItem> = runCatching {
        val raw = prefs.getString(KEY_NOTIFICATIONS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    LocalNotificationItem(
                        id = o.optString("id"),
                        category = o.optString("category", "Growth"),
                        title = o.optString("title"),
                        body = o.optString("body"),
                        timestampEpochMs = o.optLong("timestampEpochMs", 0L),
                        read = o.optBoolean("read", false)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveNotifications(items: List<LocalNotificationItem>) {
        val arr = JSONArray()
        items.take(80).forEach { n ->
            arr.put(
                JSONObject().apply {
                    put("id", n.id)
                    put("category", n.category)
                    put("title", n.title)
                    put("body", n.body)
                    put("timestampEpochMs", n.timestampEpochMs)
                    put("read", n.read)
                }
            )
        }
        prefs.edit().putString(KEY_NOTIFICATIONS, arr.toString()).apply()
    }

    fun loadThreads(): List<LocalInboxThread> = runCatching {
        val raw = prefs.getString(KEY_THREADS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val msgArr = o.optJSONArray("messages") ?: JSONArray()
                val msgs = buildList {
                    for (j in 0 until msgArr.length()) {
                        val m = msgArr.getJSONObject(j)
                        add(
                            LocalChatMessage(
                                id = m.optString("id"),
                                senderHandle = m.optString("senderHandle"),
                                isFromPlayer = m.optBoolean("isFromPlayer", false),
                                text = m.optString("text"),
                                timestampEpochMs = m.optLong("timestampEpochMs", 0L)
                            )
                        )
                    }
                }
                add(
                    LocalInboxThread(
                        id = o.optString("id"),
                        handle = o.optString("handle"),
                        displayName = o.optString("displayName"),
                        isVerified = o.optBoolean("isVerified", false),
                        isRequest = o.optBoolean("isRequest", true),
                        avatarColorHex = o.optString("avatarColorHex", "#38BDF8"),
                        messages = msgs
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveThreads(threads: List<LocalInboxThread>) {
        val arr = JSONArray()
        threads.take(60).forEach { t ->
            val msgArr = JSONArray()
            t.messages.takeLast(40).forEach { m ->
                msgArr.put(
                    JSONObject().apply {
                        put("id", m.id)
                        put("senderHandle", m.senderHandle)
                        put("isFromPlayer", m.isFromPlayer)
                        put("text", m.text)
                        put("timestampEpochMs", m.timestampEpochMs)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("handle", t.handle)
                    put("displayName", t.displayName)
                    put("isVerified", t.isVerified)
                    put("isRequest", t.isRequest)
                    put("avatarColorHex", t.avatarColorHex)
                    put("messages", msgArr)
                }
            )
        }
        prefs.edit().putString(KEY_THREADS, arr.toString()).apply()
    }

    fun loadScheduledLives(): List<ScheduledLiveItem> = runCatching {
        val raw = prefs.getString(KEY_LIVES, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    ScheduledLiveItem(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        scheduledEpochMs = o.optLong("scheduledEpochMs", 0L),
                        dateLabel = o.optString("dateLabel"),
                        promotedOnFeed = o.optBoolean("promotedOnFeed", false),
                        hypeMultiplier = o.optDouble("hypeMultiplier", 1.0).toFloat(),
                        completed = o.optBoolean("completed", false)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveScheduledLives(items: List<ScheduledLiveItem>) {
        val arr = JSONArray()
        items.take(20).forEach { l ->
            arr.put(
                JSONObject().apply {
                    put("id", l.id)
                    put("title", l.title)
                    put("scheduledEpochMs", l.scheduledEpochMs)
                    put("dateLabel", l.dateLabel)
                    put("promotedOnFeed", l.promotedOnFeed)
                    put("hypeMultiplier", l.hypeMultiplier.toDouble())
                    put("completed", l.completed)
                }
            )
        }
        prefs.edit().putString(KEY_LIVES, arr.toString()).apply()
    }

    fun loadHighlights(): List<FlashHighlightItem> = runCatching {
        val raw = prefs.getString(KEY_HIGHLIGHTS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(
                    FlashHighlightItem(
                        id = o.optString("id"),
                        title = o.optString("title", "Flash"),
                        coverType = o.optString("coverType", "MONOGRAM"),
                        mediaKey = o.optString("mediaKey"),
                        monogramText = o.optString("monogramText"),
                        gradientIndex = o.optInt("gradientIndex", 0),
                        linkedStoryId = o.optString("linkedStoryId"),
                        createdEpochMs = o.optLong("createdEpochMs", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())

    fun saveHighlights(items: List<FlashHighlightItem>) {
        val arr = JSONArray()
        items.take(40).forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("coverType", h.coverType)
                    put("mediaKey", h.mediaKey)
                    put("monogramText", h.monogramText)
                    put("gradientIndex", h.gradientIndex)
                    put("linkedStoryId", h.linkedStoryId)
                    put("createdEpochMs", h.createdEpochMs)
                }
            )
        }
        prefs.edit().putString(KEY_HIGHLIGHTS, arr.toString()).apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    fun makeNotification(category: String, title: String, body: String): LocalNotificationItem =
        LocalNotificationItem(
            id = "ntf_${UUID.randomUUID().toString().take(8)}",
            category = category,
            title = title,
            body = body,
            timestampEpochMs = System.currentTimeMillis(),
            read = false
        )

    private fun stringListToJson(list: List<String>): JSONArray = JSONArray().apply {
        list.forEach { put(it) }
    }

    private fun jsonToStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val s = arr.optString(i)
                if (s.isNotBlank()) add(s)
            }
        }
    }

    companion object {
        private const val PREFS_NAME = "famegram_local_feed_v1"
        private const val KEY_POSTS = "posts_json"
        private const val KEY_STORIES = "stories_json"
        private const val KEY_PROMOTED_IDS = "promoted_ids"
        private const val KEY_NOTIFICATIONS = "notifications_json"
        private const val KEY_THREADS = "threads_json"
        private const val KEY_LIVES = "scheduled_lives_json"
        private const val KEY_HIGHLIGHTS = "flash_highlights_json"
    }
}
