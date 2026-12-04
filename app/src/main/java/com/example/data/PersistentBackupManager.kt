package com.example.data

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.example.model.AppNotification
import com.example.model.ChatThread
import com.example.model.Community
import com.example.model.CreatorPost
import com.example.model.CreatorProfileSlot
import com.example.model.CreatorStory
import com.example.model.PlayerProfile
import com.example.model.PromotionCampaign
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * Phase 4: Uninstall-Surviving Local Phone Backup (Documents/FameGram/famegram_save.fgbackup)
 * with SHA-256 integrity verification and Android Scoped Storage (MediaStore + SAF) support.
 */
object PersistentBackupManager {

    const val SCHEMA_VERSION = 1
    const val BACKUP_SUBDIR = "FameGram"
    private const val PREFS_NAME = "famegram_backup_prefs"
    private const val KEY_LAST_BACKUP_MS = "last_backup_ms"
    private const val KEY_SAF_TREE_URI = "saf_tree_uri"
    private const val KEY_RESTORE_PROMPT_DISMISSED_HASH = "restore_dismissed_hash"

    data class PhoneBackupSummary(
        val fileName: String,
        val uriString: String,
        val linkedEmail: String,
        val emailHash: String,
        val firebaseUid: String,
        val activeProfileId: String,
        val savedAtEpochMs: Long,
        val profileSummaries: List<ProfileBackupPreview>,
        val rawJson: String
    )

    data class ProfileBackupPreview(
        val profileId: String,
        val username: String,
        val displayName: String,
        val followerCount: Long
    )

    data class FameGramBackupSnapshot(
        val schemaVersion: Int = SCHEMA_VERSION,
        val savedAtEpochMs: Long,
        val emailHash: String,
        val linkedEmail: String,
        val firebaseUid: String,
        val activeProfileId: String,
        val primaryProfile: PlayerProfile,
        val creatorProfiles: List<CreatorProfileSlot>,
        val posts: List<CreatorPost>,
        val stories: List<CreatorStory>,
        val communities: List<Community>,
        val promotions: List<PromotionCampaign>,
        val notifications: List<AppNotification> = emptyList(),
        val chatThreads: List<ChatThread> = emptyList(),
        val themeMode: String = "EDITORIAL_WHITE"
    )

    fun hashEmail(email: String): String {
        val clean = email.trim().lowercase()
        if (clean.isBlank()) return "guest_local"
        return sha256Hex(clean).take(24)
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun backupFileNameForEmail(email: String): String =
        "famegram_save_${hashEmail(email)}.fgbackup"

    fun serializeSnapshot(snapshot: FameGramBackupSnapshot): String {
        val payload = JSONObject().apply {
            put("schemaVersion", snapshot.schemaVersion)
            put("savedAtEpochMs", snapshot.savedAtEpochMs)
            put("emailHash", snapshot.emailHash)
            put("linkedEmail", snapshot.linkedEmail)
            put("firebaseUid", snapshot.firebaseUid)
            put("activeProfileId", snapshot.activeProfileId)
            put("primaryProfile", profileToJson(snapshot.primaryProfile))
            put("creatorProfiles", JSONArray().apply {
                snapshot.creatorProfiles.forEach { put(slotToJson(it)) }
            })
            put("posts", JSONArray().apply {
                snapshot.posts.take(120).forEach { put(postToJson(it)) }
            })
            put("stories", JSONArray().apply {
                snapshot.stories.take(80).forEach { put(storyToJson(it)) }
            })
            put("communities", JSONArray().apply {
                snapshot.communities.take(60).forEach { put(communityToJson(it)) }
            })
            put("promotions", JSONArray().apply {
                snapshot.promotions.take(80).forEach { put(promotionToJson(it)) }
            })
            put("notificationsCount", snapshot.notifications.size)
            put("chatThreadsCount", snapshot.chatThreads.size)
            put("themeMode", snapshot.themeMode.ifBlank { "EDITORIAL_WHITE" })
        }
        val payloadString = payload.toString()
        val checksum = sha256Hex(payloadString)
        return JSONObject().apply {
            put("schemaVersion", snapshot.schemaVersion)
            put("checksumSha256", checksum)
            put("payload", payload)
        }.toString(2)
    }

    fun parseAndVerifyBackup(rawText: String, fileName: String = "", uriString: String = ""): PhoneBackupSummary? {
        return try {
            val root = JSONObject(rawText)
            val expectedChecksum = root.optString("checksumSha256", "")
            val payload = root.getJSONObject("payload")
            if (expectedChecksum.isNotBlank()) {
                val actualChecksum = sha256Hex(payload.toString())
                if (!actualChecksum.equals(expectedChecksum, ignoreCase = true)) {
                    return null
                }
            }
            val profilesArr = payload.optJSONArray("creatorProfiles") ?: JSONArray()
            val previews = buildList {
                for (i in 0 until profilesArr.length()) {
                    val obj = profilesArr.getJSONObject(i)
                    add(
                        ProfileBackupPreview(
                            profileId = obj.optString("id", "primary"),
                            username = obj.optString("username", "creator"),
                            displayName = obj.optString("displayName", "Creator"),
                            followerCount = obj.optLong("followerCount", 0L)
                        )
                    )
                }
            }.ifEmpty {
                val p = payload.optJSONObject("primaryProfile")
                if (p != null) {
                    listOf(
                        ProfileBackupPreview(
                            profileId = p.optString("activeProfileId", "primary"),
                            username = p.optString("username", "creator"),
                            displayName = p.optString("displayName", "Creator"),
                            followerCount = p.optLong("followerCount", 0L)
                        )
                    )
                } else emptyList()
            }
            PhoneBackupSummary(
                fileName = fileName.ifBlank { "famegram_save.fgbackup" },
                uriString = uriString,
                linkedEmail = payload.optString("linkedEmail", ""),
                emailHash = payload.optString("emailHash", ""),
                firebaseUid = payload.optString("firebaseUid", ""),
                activeProfileId = payload.optString("activeProfileId", "primary"),
                savedAtEpochMs = payload.optLong("savedAtEpochMs", 0L),
                profileSummaries = previews,
                rawJson = rawText
            )
        } catch (_: Exception) {
            null
        }
    }

    fun decodeSnapshot(rawText: String): FameGramBackupSnapshot? {
        return try {
            val root = JSONObject(rawText)
            val payload = root.getJSONObject("payload")
            val primaryJson = payload.getJSONObject("primaryProfile")
            val primary = jsonToProfile(primaryJson)
            val slotsArr = payload.optJSONArray("creatorProfiles") ?: JSONArray()
            val slots = (0 until slotsArr.length()).map { jsonToSlot(slotsArr.getJSONObject(it)) }
            val postsArr = payload.optJSONArray("posts") ?: JSONArray()
            val posts = (0 until postsArr.length()).map { jsonToPost(postsArr.getJSONObject(it)) }
            val storiesArr = payload.optJSONArray("stories") ?: JSONArray()
            val stories = (0 until storiesArr.length()).map { jsonToStory(storiesArr.getJSONObject(it)) }
            val commArr = payload.optJSONArray("communities") ?: JSONArray()
            val comms = (0 until commArr.length()).map { jsonToCommunity(commArr.getJSONObject(it)) }
            val promoArr = payload.optJSONArray("promotions") ?: JSONArray()
            val promos = (0 until promoArr.length()).map { jsonToPromotion(promoArr.getJSONObject(it)) }

            FameGramBackupSnapshot(
                schemaVersion = payload.optInt("schemaVersion", SCHEMA_VERSION),
                savedAtEpochMs = payload.optLong("savedAtEpochMs", 0L),
                emailHash = payload.optString("emailHash", ""),
                linkedEmail = payload.optString("linkedEmail", ""),
                firebaseUid = payload.optString("firebaseUid", ""),
                activeProfileId = payload.optString("activeProfileId", "primary"),
                primaryProfile = primary,
                creatorProfiles = slots,
                posts = posts,
                stories = stories,
                communities = comms,
                promotions = promos,
                themeMode = payload.optString("themeMode", "EDITORIAL_WHITE").ifBlank { "EDITORIAL_WHITE" }
            )
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Writes the checksummed backup into shared `Documents/FameGram/` via MediaStore (API 29+),
     * surviving app uninstall and cache clears.
     */
    fun writeBackupToPhoneStorage(context: Context, snapshot: FameGramBackupSnapshot): Result<String> {
        return runCatching {
            val serialized = serializeSnapshot(snapshot)
            val fileName = backupFileNameForEmail(snapshot.linkedEmail)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val resolver = context.contentResolver
                val collection = MediaStore.Files.getContentUri("external")
                val relativePath = "${Environment.DIRECTORY_DOCUMENTS}/$BACKUP_SUBDIR/"

                val existingUri = findMediaStoreUri(context, fileName)
                val targetUri = if (existingUri != null) {
                    existingUri
                } else {
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                        put(MediaStore.MediaColumns.MIME_TYPE, "application/json")
                        put(MediaStore.MediaColumns.RELATIVE_PATH, relativePath)
                    }
                    resolver.insert(collection, values)
                        ?: throw IllegalStateException("Could not create MediaStore backup file.")
                }
                resolver.openOutputStream(targetUri, "wt")?.use { out ->
                    out.write(serialized.toByteArray(Charsets.UTF_8))
                    out.flush()
                } ?: throw IllegalStateException("Could not open backup output stream.")

                setLastBackupTimestamp(context, snapshot.savedAtEpochMs)
                targetUri.toString()
            } else {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                    BACKUP_SUBDIR
                )
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                file.writeText(serialized, Charsets.UTF_8)
                setLastBackupTimestamp(context, snapshot.savedAtEpochMs)
                file.absolutePath
            }
        }
    }

    fun detectPhoneBackups(context: Context): List<PhoneBackupSummary> {
        val found = mutableListOf<PhoneBackupSummary>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val resolver = context.contentResolver
                val collection = MediaStore.Files.getContentUri("external")
                val projection = arrayOf(
                    MediaStore.MediaColumns._ID,
                    MediaStore.MediaColumns.DISPLAY_NAME,
                    MediaStore.MediaColumns.RELATIVE_PATH
                )
                val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?"
                val args = arrayOf("famegram_save_%")
                resolver.query(collection, projection, selection, args, "${MediaStore.MediaColumns.DATE_MODIFIED} DESC")
                    ?.use { cursor ->
                        val idIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                        val nameIdx = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                        while (cursor.moveToNext()) {
                            val id = cursor.getLong(idIdx)
                            val name = cursor.getString(nameIdx).orEmpty()
                            val uri = Uri.withAppendedPath(collection, id.toString())
                            val text = resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() } ?: continue
                            parseAndVerifyBackup(text, name, uri.toString())?.let { found.add(it) }
                        }
                    }
            }
        } else {
            runCatching {
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS),
                    BACKUP_SUBDIR
                )
                dir.listFiles()?.filter { it.name.startsWith("famegram_save_") }?.forEach { file ->
                    val text = file.readText(Charsets.UTF_8)
                    parseAndVerifyBackup(text, file.name, file.absolutePath)?.let { found.add(it) }
                }
            }
        }
        return found.sortedByDescending { it.savedAtEpochMs }
    }

    fun readBackupFromUri(context: Context, uri: Uri): PhoneBackupSummary? {
        return runCatching {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                ?: return null
            parseAndVerifyBackup(text, uri.lastPathSegment.orEmpty(), uri.toString())
        }.getOrNull()
    }

    fun deletePhoneBackup(context: Context, summary: PhoneBackupSummary) {
        runCatching {
            if (summary.uriString.startsWith("content://")) {
                context.contentResolver.delete(Uri.parse(summary.uriString), null, null)
            } else if (summary.uriString.isNotBlank()) {
                File(summary.uriString).delete()
            }
        }
    }

    fun getLastBackupTimestamp(context: Context): Long =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getLong(KEY_LAST_BACKUP_MS, 0L)

    fun setLastBackupTimestamp(context: Context, ts: Long) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_BACKUP_MS, ts)
            .apply()
    }

    fun saveSafTreeUri(context: Context, uriString: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAF_TREE_URI, uriString)
            .apply()
    }

    fun getSafTreeUri(context: Context): String? =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_SAF_TREE_URI, null)

    fun isRestoreDismissedForHash(context: Context, emailHash: String): Boolean =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_RESTORE_PROMPT_DISMISSED_HASH, null) == emailHash

    fun markRestoreDismissedForHash(context: Context, emailHash: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_RESTORE_PROMPT_DISMISSED_HASH, emailHash)
            .apply()
    }

    private fun findMediaStoreUri(context: Context, displayName: String): Uri? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        val resolver = context.contentResolver
        val collection = MediaStore.Files.getContentUri("external")
        val projection = arrayOf(MediaStore.MediaColumns._ID)
        val selection = "${MediaStore.MediaColumns.DISPLAY_NAME} = ?"
        resolver.query(collection, projection, selection, arrayOf(displayName), null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID))
                return Uri.withAppendedPath(collection, id.toString())
            }
        }
        return null
    }

    private fun profileToJson(p: PlayerProfile) = JSONObject().apply {
        put("id", p.id)
        put("userId", p.userId)
        put("username", p.username)
        put("displayName", p.displayName)
        put("bio", p.bio)
        put("website", p.website)
        put("category", p.category)
        put("avatarPreset", p.avatarPreset)
        put("coverBannerPreset", p.coverBannerPreset)
        put("followerCount", p.followerCount)
        put("followingCount", p.followingCount)
        put("coins", p.coins)
        put("reputation", p.reputation)
        put("verifiedBadge", p.verifiedBadge)
        put("subscriptionTier", p.subscriptionTier)
        put("isPremium", p.isPremium)
        put("sandboxUnlimited", p.sandboxUnlimited)
        put("activeProfileId", p.activeProfileId)
        put("bioCommunityId", p.bioCommunityId)
        put("bioCommunityName", p.bioCommunityName)
        put("joinedCommunityIds", JSONArray(p.joinedCommunityIds))
        put("followingIds", JSONArray(p.followingIds))
        put("growthHistory", JSONArray(p.growthHistory))
    }

    private fun jsonToProfile(obj: JSONObject) = PlayerProfile(
        id = obj.optString("id"),
        userId = obj.optString("userId"),
        username = obj.optString("username", "creator"),
        displayName = obj.optString("displayName", "Creator"),
        bio = obj.optString("bio"),
        website = obj.optString("website"),
        category = obj.optString("category", "Digital Creator"),
        avatarPreset = obj.optString("avatarPreset", "preset_studio"),
        coverBannerPreset = obj.optString("coverBannerPreset", "preset_travel"),
        followerCount = obj.optLong("followerCount", 0L),
        followingCount = obj.optLong("followingCount", 0L),
        coins = obj.optLong("coins", 0L),
        reputation = obj.optLong("reputation", 10L),
        verifiedBadge = obj.optBoolean("verifiedBadge", false),
        subscriptionTier = obj.optString("subscriptionTier", "FREE"),
        isPremium = obj.optBoolean("isPremium", false),
        sandboxUnlimited = obj.optBoolean("sandboxUnlimited", false),
        activeProfileId = obj.optString("activeProfileId", "primary"),
        bioCommunityId = obj.optString("bioCommunityId"),
        bioCommunityName = obj.optString("bioCommunityName"),
        joinedCommunityIds = jsonArrayToStringList(obj.optJSONArray("joinedCommunityIds")),
        followingIds = jsonArrayToStringList(obj.optJSONArray("followingIds")),
        growthHistory = jsonArrayToLongList(obj.optJSONArray("growthHistory")).ifEmpty { listOf(0L) }
    )

    private fun slotToJson(s: CreatorProfileSlot) = JSONObject().apply {
        put("id", s.id)
        put("userId", s.userId)
        put("username", s.username)
        put("displayName", s.displayName)
        put("bio", s.bio)
        put("website", s.website)
        put("category", s.category)
        put("avatarPreset", s.avatarPreset)
        put("coverBannerPreset", s.coverBannerPreset)
        put("followerCount", s.followerCount)
        put("followingCount", s.followingCount)
        put("coins", s.coins)
        put("reputation", s.reputation)
        put("totalLikes", s.totalLikes)
        put("totalReach", s.totalReach)
        put("verifiedBadge", s.verifiedBadge)
        put("isPrimary", s.isPrimary)
        put("bioCommunityId", s.bioCommunityId)
        put("bioCommunityName", s.bioCommunityName)
        put("joinedCommunityIds", JSONArray(s.joinedCommunityIds))
    }

    private fun jsonToSlot(obj: JSONObject) = CreatorProfileSlot(
        id = obj.optString("id", "primary"),
        userId = obj.optString("userId"),
        username = obj.optString("username", "creator"),
        displayName = obj.optString("displayName", "Creator"),
        bio = obj.optString("bio"),
        website = obj.optString("website"),
        category = obj.optString("category", "Digital Creator"),
        avatarPreset = obj.optString("avatarPreset", "preset_studio"),
        coverBannerPreset = obj.optString("coverBannerPreset", "preset_travel"),
        followerCount = obj.optLong("followerCount", 0L),
        followingCount = obj.optLong("followingCount", 0L),
        coins = obj.optLong("coins", 0L),
        reputation = obj.optLong("reputation", 10L),
        totalLikes = obj.optLong("totalLikes", 0L),
        totalReach = obj.optLong("totalReach", 0L),
        verifiedBadge = obj.optBoolean("verifiedBadge", false),
        isPrimary = obj.optBoolean("isPrimary", false),
        bioCommunityId = obj.optString("bioCommunityId"),
        bioCommunityName = obj.optString("bioCommunityName"),
        joinedCommunityIds = jsonArrayToStringList(obj.optJSONArray("joinedCommunityIds"))
    )

    private fun postToJson(p: CreatorPost) = JSONObject().apply {
        put("id", p.id)
        put("userId", p.userId)
        put("profileId", p.profileId)
        put("mediaType", p.mediaType)
        put("mediaKey", p.mediaKey)
        put("caption", p.caption)
        put("likesCount", p.likesCount)
        put("commentsCount", p.commentsCount)
        put("sharesCount", p.sharesCount)
        put("viewsCount", p.viewsCount)
        put("promotedCommunityId", p.promotedCommunityId)
        put("promotedCommunityName", p.promotedCommunityName)
        put("publishedEpochMs", p.publishedEpochMs)
    }

    private fun jsonToPost(obj: JSONObject) = CreatorPost(
        id = obj.optString("id"),
        userId = obj.optString("userId"),
        profileId = obj.optString("profileId", "primary"),
        mediaType = obj.optString("mediaType", "PHOTO"),
        mediaKey = obj.optString("mediaKey", "preset_lifestyle"),
        caption = obj.optString("caption"),
        likesCount = obj.optLong("likesCount", 0L),
        commentsCount = obj.optLong("commentsCount", 0L),
        sharesCount = obj.optLong("sharesCount", 0L),
        viewsCount = obj.optLong("viewsCount", 0L),
        promotedCommunityId = obj.optString("promotedCommunityId"),
        promotedCommunityName = obj.optString("promotedCommunityName"),
        publishedEpochMs = obj.optLong("publishedEpochMs", 0L)
    )

    private fun storyToJson(s: CreatorStory) = JSONObject().apply {
        put("id", s.id)
        put("userId", s.userId)
        put("profileId", s.profileId)
        put("mediaKey", s.mediaKey)
        put("overlayText", s.overlayText)
        put("viewsCount", s.viewsCount)
        put("reactionsCount", s.reactionsCount)
        put("promotedCommunityId", s.promotedCommunityId)
        put("promotedCommunityName", s.promotedCommunityName)
        put("linkUrl", s.linkUrl)
        put("expiresAtEpochMs", s.expiresAtEpochMs)
    }

    private fun jsonToStory(obj: JSONObject) = CreatorStory(
        id = obj.optString("id"),
        userId = obj.optString("userId"),
        profileId = obj.optString("profileId", "primary"),
        mediaKey = obj.optString("mediaKey", "preset_lifestyle"),
        overlayText = obj.optString("overlayText"),
        viewsCount = obj.optLong("viewsCount", 0L),
        reactionsCount = obj.optLong("reactionsCount", 0L),
        promotedCommunityId = obj.optString("promotedCommunityId"),
        promotedCommunityName = obj.optString("promotedCommunityName"),
        linkUrl = obj.optString("linkUrl"),
        expiresAtEpochMs = obj.optLong("expiresAtEpochMs", 0L)
    )

    private fun communityToJson(c: Community) = JSONObject().apply {
        put("id", c.id)
        put("name", c.name)
        put("description", c.description)
        put("category", c.category)
        put("coverMediaKey", c.coverMediaKey)
        put("visibility", c.visibility)
        put("rules", c.rules)
        put("ownerUid", c.ownerUid)
        put("ownerProfileId", c.ownerProfileId)
        put("ownerHandle", c.ownerHandle)
        put("memberCount", c.memberCount)
    }

    private fun jsonToCommunity(obj: JSONObject) = Community(
        id = obj.optString("id"),
        name = obj.optString("name"),
        description = obj.optString("description"),
        category = obj.optString("category", "Creators"),
        coverMediaKey = obj.optString("coverMediaKey", "preset_studio"),
        visibility = obj.optString("visibility", "PUBLIC"),
        rules = obj.optString("rules"),
        ownerUid = obj.optString("ownerUid"),
        ownerProfileId = obj.optString("ownerProfileId", "primary"),
        ownerHandle = obj.optString("ownerHandle"),
        memberCount = obj.optLong("memberCount", 1L)
    )

    private fun promotionToJson(p: PromotionCampaign) = JSONObject().apply {
        put("id", p.id)
        put("userId", p.userId)
        put("profileId", p.profileId)
        put("contentId", p.contentId)
        put("contentType", p.contentType)
        put("promoType", p.promoType)
        put("promoChannel", p.promoChannel)
        put("targetCommunityId", p.targetCommunityId)
        put("targetCommunityName", p.targetCommunityName)
        put("contentCaption", p.contentCaption)
        put("planId", p.planId)
        put("coinsSpent", p.coinsSpent)
        put("impressions", p.impressions)
        put("reach", p.reach)
        put("ctaClicks", p.ctaClicks)
        put("membersJoined", p.membersJoined)
        put("conversionRatePct", p.conversionRatePct)
        put("status", p.status)
    }

    private fun jsonToPromotion(obj: JSONObject) = PromotionCampaign(
        id = obj.optString("id"),
        userId = obj.optString("userId"),
        profileId = obj.optString("profileId", "primary"),
        contentId = obj.optString("contentId"),
        contentType = obj.optString("contentType", "POST"),
        promoType = obj.optString("promoType", "CONTENT"),
        promoChannel = obj.optString("promoChannel", "AD"),
        targetCommunityId = obj.optString("targetCommunityId"),
        targetCommunityName = obj.optString("targetCommunityName"),
        contentCaption = obj.optString("contentCaption"),
        planId = obj.optString("planId", "SMALL"),
        coinsSpent = obj.optLong("coinsSpent", 0L),
        impressions = obj.optLong("impressions", 0L),
        reach = obj.optLong("reach", 0L),
        ctaClicks = obj.optLong("ctaClicks", 0L),
        membersJoined = obj.optLong("membersJoined", 0L),
        conversionRatePct = obj.optDouble("conversionRatePct", 0.0),
        status = obj.optString("status", "ACTIVE")
    )

    private fun jsonArrayToStringList(arr: JSONArray?): List<String> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
    }

    private fun jsonArrayToLongList(arr: JSONArray?): List<Long> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).map { arr.optLong(it, 0L) }
    }
}
