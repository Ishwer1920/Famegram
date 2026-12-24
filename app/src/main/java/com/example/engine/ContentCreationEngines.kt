package com.example.engine

import com.example.model.CreatorPost
import com.example.model.PlayerProfile
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

/**
 * Fictional demonstration community identities (Phase 2).
 * Believable names, realistic usernames, zero real-world celebrities, and explicitly flagged
 * as demo accounts so they are never confused with genuine production users.
 */
data class DemoCommunityAccount(
    val id: String,
    val displayName: String,
    val handle: String,
    val bio: String,
    val avatarColorHex: String,
    val initials: String,
    val isDemoAccount: Boolean = true
)

object DemoCommunityAccounts {
    val ACCOUNTS: List<DemoCommunityAccount> = listOf(
        DemoCommunityAccount("demo_aarav", "Aarav Mehta", "aarav.mehta", "Urban frames & minimalist cafes", "#DF2C83", "AM"),
        DemoCommunityAccount("demo_riya", "Riya Sharma", "riya.creates", "Visual stories & sunlit spaces", "#F25C43", "RS"),
        DemoCommunityAccount("demo_kabir", "Kabir Malhotra", "kabir.visuals", "Architecture, concrete & glass", "#8B5CF6", "KM"),
        DemoCommunityAccount("demo_ananya", "Ananya Kapoor", "ananya.diaries", "Travel journals & monsoon trails", "#0D9488", "AK"),
        DemoCommunityAccount("demo_dev", "Dev Arora", "devframes", "35mm street photography & edits", "#E87A3E", "DA"),
        DemoCommunityAccount("demo_meera", "Meera Nair", "meera.lens", "Editorial portraits & natural light", "#2563EB", "MN"),
        DemoCommunityAccount("demo_rohan", "Rohan Desai", "rohan.frames", "Weekend hiker & visual creator", "#059669", "RD"),
        DemoCommunityAccount("demo_nisha", "Nisha Patel", "nisha.journal", "Modern interiors & calm living", "#D97706", "NP"),
        DemoCommunityAccount("demo_vikram", "Vikram Joshi", "vikram.clicks", "Cinema color grading & reels", "#7C3AED", "VJ"),
        DemoCommunityAccount("demo_tara", "Tara Kulkarni", "tara.visuals", "Design notes & creative studio", "#DB2777", "TK"),
        DemoCommunityAccount("demo_siddharth", "Siddharth Rao", "siddharth.studio", "Sound design & creative tech", "#0284C7", "SR"),
        DemoCommunityAccount("demo_kavya", "Kavya Menon", "kavya.edits", "Coastal sunsets & slow travel", "#EA580C", "KMe")
    )

    private val BLOCKED_REAL_CELEBRITY_KEYWORDS = setOf(
        "alia", "bhatt", "badshah", "cristiano", "ronaldo", "lionel", "messi", "virat", "kohli",
        "leomessi", "virat.kohli", "aliabhatt", "badboyshah", "srk", "iamsrk", "taylor", "swift",
        "mrbeast", "kylie", "jenner", "selena", "gomez"
    )

    fun isBlockedCelebrityIdentity(handleOrName: String): Boolean {
        val lower = handleOrName.trim().lowercase().removePrefix("@")
        return BLOCKED_REAL_CELEBRITY_KEYWORDS.any { lower.contains(it) }
    }

    fun isBlockedCelebrityIdentity(handle: String, displayName: String): Boolean {
        return isBlockedCelebrityIdentity(handle) || isBlockedCelebrityIdentity(displayName)
    }

    fun search(query: String): List<DemoCommunityAccount> {
        val q = query.trim().lowercase().removePrefix("@")
        if (q.isEmpty()) return ACCOUNTS
        return ACCOUNTS.filter {
            it.handle.lowercase().contains(q) || it.displayName.lowercase().contains(q) || it.bio.lowercase().contains(q)
        }
    }
}

/**
 * Paid Collaborator Access & Display Rules (Phase 8).
 * - FREE & BASIC: standard tagging only; collaborator invitations locked behind Pro/Max upgrade prompt.
 * - PRO & MAX: can invite collaborators.
 * - Post displays as collaborative (`@owner × @collaborator`) ONLY after status == "ACCEPTED".
 */
object CollaboratorAccessEngine {
    fun collabIdFor(profileId: String): String {
        val norm = ProfileIsolationEngine.normalizeProfileId(profileId)
        val suffix = if (norm == ProfileIsolationEngine.PRIMARY_PROFILE_ID) {
            "PRIMARY"
        } else {
            norm.removePrefix("prof_").takeLast(6).uppercase()
        }
        return "FG-$suffix"
    }

    fun resolveSiblingTarget(
        queryOrCollabId: String,
        activeProfileId: String,
        ownedSlots: List<com.example.model.CreatorProfileSlot>
    ): com.example.model.CreatorProfileSlot? {
        val clean = queryOrCollabId.trim().removePrefix("@")
        if (clean.isBlank()) return null
        val normActive = ProfileIsolationEngine.normalizeProfileId(activeProfileId)
        return ownedSlots.firstOrNull { slot ->
            val slotId = ProfileIsolationEngine.normalizeProfileId(slot.id)
            slotId != normActive && (
                slotId.equals(clean, ignoreCase = true) ||
                    collabIdFor(slotId).equals(clean, ignoreCase = true) ||
                    slot.username.equals(clean, ignoreCase = true)
                )
        }
    }

    fun canInviteCollaborators(profile: PlayerProfile): Boolean {
        val tier = QuotaAndLoyaltyEngine.resolveActiveTier(profile)
        return tier == SubscriptionTier.PRO || tier == SubscriptionTier.MAX
    }

    fun canInviteCollabTarget(
        inviterProfile: PlayerProfile,
        targetHandleOrId: String,
        targetDisplayName: String,
        ownedSlots: List<com.example.model.CreatorProfileSlot>
    ): Boolean {
        val clean = targetHandleOrId.trim().removePrefix("@")
        if (clean.isBlank()) return false
        val sibling = resolveSiblingTarget(clean, inviterProfile.activeProfileId, ownedSlots)
        if (sibling != null) return true
        if (DemoCommunityAccounts.isBlockedCelebrityIdentity(clean, targetDisplayName)) return false
        // Allow Collab ID / @handle invites to non-celebrity creators across plans; block unowned celebrities
        return true
    }

    fun shouldDisplayAsCollaborativePost(post: CreatorPost): Boolean {
        return post.collaboratorHandle.isNotBlank() &&
            post.collaboratorStatus.equals("ACCEPTED", ignoreCase = true) &&
            !DemoCommunityAccounts.isBlockedCelebrityIdentity(post.collaboratorHandle)
    }

    fun formatCollaborativeHandles(ownerHandle: String, collaboratorHandle: String): String {
        val cleanOwner = ownerHandle.trim().removePrefix("@")
        val cleanCollab = collaboratorHandle.trim().removePrefix("@")
        return "@$cleanOwner × @$cleanCollab"
    }
}

/**
 * Functional Interactive Story Poll Engine (Phase 9).
 * Prevents duplicate votes by the same account handle and calculates live vote totals & percentages.
 */
data class StoryPollVoteOutcome(
    val accepted: Boolean,
    val alreadyVoted: Boolean,
    val updatedVotes: List<Long>,
    val updatedVoterHandles: List<String>,
    val totalVotes: Long,
    val percentages: List<Int>
)

object StoryPollEngine {
    fun castVote(
        options: List<String>,
        currentVotes: List<Long>,
        existingVoterHandles: List<String>,
        voterHandle: String,
        selectedOptionIndex: Int
    ): StoryPollVoteOutcome {
        val count = options.size.coerceAtLeast(0)
        val normalizedVotes = MutableList(count) { idx ->
            currentVotes.getOrElse(idx) { 0L }.coerceAtLeast(0L)
        }
        val cleanVoter = voterHandle.trim().removePrefix("@").lowercase()
        val normalizedVoters = existingVoterHandles.map { it.trim().removePrefix("@").lowercase() }.filter { it.isNotBlank() }

        if (count == 0 || selectedOptionIndex !in 0 until count || cleanVoter.isBlank()) {
            return buildOutcome(accepted = false, alreadyVoted = false, votes = normalizedVotes, voters = normalizedVoters)
        }
        if (cleanVoter in normalizedVoters) {
            return buildOutcome(accepted = false, alreadyVoted = true, votes = normalizedVotes, voters = normalizedVoters)
        }

        normalizedVotes[selectedOptionIndex] = normalizedVotes[selectedOptionIndex] + 1L
        val nextVoters = (normalizedVoters + cleanVoter).takeLast(500)
        return buildOutcome(accepted = true, alreadyVoted = false, votes = normalizedVotes, voters = nextVoters)
    }

    fun computePercentages(votes: List<Long>): List<Int> {
        val sanitized = votes.map { it.coerceAtLeast(0L) }
        val total = sanitized.sum()
        if (total <= 0L) return sanitized.map { 0 }
        return sanitized.map { ((it.toDouble() / total.toDouble()) * 100.0).roundToInt().coerceIn(0, 100) }
    }

    private fun buildOutcome(
        accepted: Boolean,
        alreadyVoted: Boolean,
        votes: List<Long>,
        voters: List<String>
    ): StoryPollVoteOutcome {
        return StoryPollVoteOutcome(
            accepted = accepted,
            alreadyVoted = alreadyVoted,
            updatedVotes = votes,
            updatedVoterHandles = voters,
            totalVotes = votes.sum(),
            percentages = computePercentages(votes)
        )
    }
}

/**
 * Functional Story Countdown Engine with Timezone Awareness & Non-Negative Completion State (Phase 9).
 */
data class StoryCountdownState(
    val isExpired: Boolean,
    val days: Long,
    val hours: Long,
    val minutes: Long,
    val seconds: Long,
    val formattedRemaining: String,
    val targetDateLabel: String,
    val timezoneId: String
)

object StoryCountdownEngine {
    val COMMON_TIMEZONES: List<String> = listOf(
        TimeZone.getDefault().id,
        "Asia/Kolkata",
        "UTC",
        "America/New_York",
        "America/Los_Angeles",
        "Europe/London",
        "Asia/Tokyo"
    ).distinct()

    fun evaluate(
        targetEpochMs: Long,
        nowEpochMs: Long = System.currentTimeMillis(),
        timezoneId: String = TimeZone.getDefault().id
    ): StoryCountdownState {
        val safeTz = timezoneId.ifBlank { TimeZone.getDefault().id }
        val tz = TimeZone.getTimeZone(safeTz)
        val sdf = SimpleDateFormat("MMM d, yyyy • h:mm a z", Locale.US).apply { timeZone = tz }
        val targetLabel = if (targetEpochMs > 0L) sdf.format(Date(targetEpochMs)) else ""

        if (targetEpochMs <= 0L || nowEpochMs >= targetEpochMs) {
            return StoryCountdownState(
                isExpired = true,
                days = 0L,
                hours = 0L,
                minutes = 0L,
                seconds = 0L,
                formattedRemaining = "Completed",
                targetDateLabel = targetLabel,
                timezoneId = tz.id
            )
        }

        val diffSec = ((targetEpochMs - nowEpochMs) / 1000L).coerceAtLeast(0L)
        val days = diffSec / 86_400L
        val hours = (diffSec % 86_400L) / 3_600L
        val minutes = (diffSec % 3_600L) / 60L
        val seconds = diffSec % 60L

        val formatted = if (days > 0L) {
            String.format(Locale.US, "%dd %02dh %02dm %02ds", days, hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02dh %02dm %02ds", hours, minutes, seconds)
        }

        return StoryCountdownState(
            isExpired = false,
            days = days,
            hours = hours,
            minutes = minutes,
            seconds = seconds,
            formattedRemaining = formatted,
            targetDateLabel = targetLabel,
            timezoneId = tz.id
        )
    }
}

/**
 * Draggable, Resizable, Rotatable Story Canvas Layout Serialization (Phase 9).
 */
data class StoryTextOverlayItem(
    val id: String,
    val text: String,
    val xFrac: Float = 0.5f,
    val yFrac: Float = 0.42f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val fontStyle: String = "SANS", // SANS, SERIF, BOLD, MONO
    val fontSizeSp: Float = 22f,
    val colorHex: String = "#FFFFFF",
    val bgStyle: String = "FROSTED" // NONE, FROSTED, SOLID, ACCENT
)

data class StoryStickerTransform(
    val xFrac: Float = 0.5f,
    val yFrac: Float = 0.65f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f
)

data class StoryCanvasLayout(
    val textItems: List<StoryTextOverlayItem> = emptyList(),
    val stickerTransform: StoryStickerTransform = StoryStickerTransform(0.5f, 0.28f),
    val locationTransform: StoryStickerTransform = StoryStickerTransform(0.5f, 0.22f),
    val pollTransform: StoryStickerTransform = StoryStickerTransform(0.5f, 0.66f),
    val countdownTransform: StoryStickerTransform = StoryStickerTransform(0.5f, 0.54f)
)

object StoryCanvasCodec {
    fun encode(layout: StoryCanvasLayout): String {
        return try {
            val root = JSONObject()
            val arr = JSONArray()
            layout.textItems.forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("id", item.id)
                        put("text", item.text)
                        put("x", item.xFrac.toDouble())
                        put("y", item.yFrac.toDouble())
                        put("s", item.scale.toDouble())
                        put("r", item.rotationDeg.toDouble())
                        put("f", item.fontStyle)
                        put("sz", item.fontSizeSp.toDouble())
                        put("c", item.colorHex)
                        put("bg", item.bgStyle)
                    }
                )
            }
            root.put("texts", arr)
            root.put("sticker", encodeTransform(layout.stickerTransform))
            root.put("location", encodeTransform(layout.locationTransform))
            root.put("poll", encodeTransform(layout.pollTransform))
            root.put("countdown", encodeTransform(layout.countdownTransform))
            root.toString()
        } catch (_: Exception) {
            ""
        }
    }

    fun decode(rawJson: String): StoryCanvasLayout {
        if (rawJson.isBlank()) return StoryCanvasLayout()
        return try {
            val root = JSONObject(rawJson)
            val texts = mutableListOf<StoryTextOverlayItem>()
            val arr = root.optJSONArray("texts")
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val txt = obj.optString("text", "")
                    if (txt.isNotBlank()) {
                        texts.add(
                            StoryTextOverlayItem(
                                id = obj.optString("id", "txt_$i"),
                                text = txt,
                                xFrac = obj.optDouble("x", 0.5).toFloat().coerceIn(0.08f, 0.92f),
                                yFrac = obj.optDouble("y", 0.42).toFloat().coerceIn(0.10f, 0.88f),
                                scale = obj.optDouble("s", 1.0).toFloat().coerceIn(0.55f, 2.2f),
                                rotationDeg = obj.optDouble("r", 0.0).toFloat().coerceIn(-180f, 180f),
                                fontStyle = obj.optString("f", "SANS"),
                                fontSizeSp = obj.optDouble("sz", 22.0).toFloat().coerceIn(14f, 44f),
                                colorHex = obj.optString("c", "#FFFFFF"),
                                bgStyle = obj.optString("bg", "FROSTED")
                            )
                        )
                    }
                }
            }
            StoryCanvasLayout(
                textItems = texts,
                stickerTransform = decodeTransform(root.optJSONObject("sticker"), StoryStickerTransform(0.5f, 0.28f)),
                locationTransform = decodeTransform(root.optJSONObject("location"), StoryStickerTransform(0.5f, 0.22f)),
                pollTransform = decodeTransform(root.optJSONObject("poll"), StoryStickerTransform(0.5f, 0.66f)),
                countdownTransform = decodeTransform(root.optJSONObject("countdown"), StoryStickerTransform(0.5f, 0.54f))
            )
        } catch (_: Exception) {
            StoryCanvasLayout()
        }
    }

    private fun encodeTransform(t: StoryStickerTransform): JSONObject = JSONObject().apply {
        put("x", t.xFrac.toDouble())
        put("y", t.yFrac.toDouble())
        put("s", t.scale.toDouble())
        put("r", t.rotationDeg.toDouble())
    }

    private fun decodeTransform(obj: JSONObject?, fallback: StoryStickerTransform): StoryStickerTransform {
        if (obj == null) return fallback
        return StoryStickerTransform(
            xFrac = obj.optDouble("x", fallback.xFrac.toDouble()).toFloat().coerceIn(0.08f, 0.92f),
            yFrac = obj.optDouble("y", fallback.yFrac.toDouble()).toFloat().coerceIn(0.10f, 0.88f),
            scale = obj.optDouble("s", fallback.scale.toDouble()).toFloat().coerceIn(0.6f, 1.9f),
            rotationDeg = obj.optDouble("r", fallback.rotationDeg.toDouble()).toFloat().coerceIn(-180f, 180f)
        )
    }
}
