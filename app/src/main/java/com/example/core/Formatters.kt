package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import com.example.R
import com.example.engine.MediaValidationEngine
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs

data class PersistedMediaResult(
    val mediaUri: String = "",
    val thumbnailUri: String = "",
    val sizeBytes: Long = 0L,
    val errorMessage: String? = null
) {
    val isSuccess: Boolean get() = errorMessage == null && mediaUri.isNotBlank()
}

suspend fun copyPickedMediaToAppStorage(
    context: Context,
    sourceUri: Uri,
    extension: String = "jpg",
    maxBytes: Long = MediaValidationEngine.MAX_VIDEO_BYTES
): String? = withContext(Dispatchers.IO) {
    try {
        val safeExt = extension.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "jpg" }
        val mediaDir = File(context.filesDir, "creator_media").apply { mkdirs() }
        val targetFile = File(mediaDir, "media_${UUID.randomUUID().toString().take(12)}.$safeExt")
        var copiedBytes = 0L
        val buffer = ByteArray(16 * 1024)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            targetFile.outputStream().use { output ->
                while (true) {
                    val read = input.read(buffer)
                    if (read == -1) break
                    copiedBytes += read
                    if (copiedBytes > maxBytes) {
                        targetFile.delete()
                        return@withContext null
                    }
                    output.write(buffer, 0, read)
                }
            }
        } ?: return@withContext null
        if (copiedBytes <= 0L || !targetFile.exists()) {
            targetFile.delete()
            return@withContext null
        }
        "file://${targetFile.absolutePath}"
    } catch (e: Exception) {
        Log.w("Formatters", "Failed to persist picked media URI: ${e.message}")
        null
    }
}

suspend fun copyPickedImageToAppStorage(context: Context, sourceUri: Uri): String? =
    persistPickedImageWithValidation(context, sourceUri).takeIf { it.isSuccess }?.mediaUri

/**
 * Validates, optionally downscales oversized photos, and persists picked images into
 * durable app-private storage (`filesDir/creator_media`) so temporary picker URIs never expire.
 */
suspend fun persistPickedImageWithValidation(
    context: Context,
    sourceUri: Uri
): PersistedMediaResult = withContext(Dispatchers.IO) {
    try {
        val mediaDir = File(context.filesDir, "creator_media").apply { mkdirs() }
        val rawFile = File(mediaDir, "img_${UUID.randomUUID().toString().take(12)}.jpg")
        var totalBytes = 0L
        val buffer = ByteArray(16 * 1024)
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            rawFile.outputStream().use { output ->
                while (true) {
                    val n = input.read(buffer)
                    if (n == -1) break
                    totalBytes += n
                    if (totalBytes > MediaValidationEngine.MAX_PHOTO_BYTES) {
                        rawFile.delete()
                        return@withContext PersistedMediaResult(
                            errorMessage = "Photo exceeds the 25MB limit. Please choose a smaller image."
                        )
                    }
                    output.write(buffer, 0, n)
                }
            }
        } ?: return@withContext PersistedMediaResult(
            errorMessage = "Could not read the selected image. Check storage access and try again."
        )

        if (totalBytes <= 0L || !rawFile.exists()) {
            rawFile.delete()
            return@withContext PersistedMediaResult(
                errorMessage = "Selected image is empty or unsupported."
            )
        }

        // Verify decodeability and safely compress very large photos (> 6MB) to prevent OOM
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(rawFile.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
            rawFile.delete()
            return@withContext PersistedMediaResult(
                errorMessage = "Unsupported image format. Please choose a JPEG, PNG, or WebP photo."
            )
        }

        if (totalBytes > 6L * 1024L * 1024L || maxOf(bounds.outWidth, bounds.outHeight) > 2400) {
            var sample = 1
            while ((bounds.outWidth / sample) > 2048 || (bounds.outHeight / sample) > 2048) {
                sample *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeFile(rawFile.absolutePath, decodeOpts)
            if (bmp != null) {
                val compressed = File(mediaDir, "img_opt_${UUID.randomUUID().toString().take(12)}.jpg")
                compressed.outputStream().use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 88, out)
                }
                bmp.recycle()
                if (compressed.exists() && compressed.length() > 0L) {
                    rawFile.delete()
                    return@withContext PersistedMediaResult(
                        mediaUri = "file://${compressed.absolutePath}",
                        thumbnailUri = "file://${compressed.absolutePath}",
                        sizeBytes = compressed.length()
                    )
                }
            }
        }

        PersistedMediaResult(
            mediaUri = "file://${rawFile.absolutePath}",
            thumbnailUri = "file://${rawFile.absolutePath}",
            sizeBytes = totalBytes
        )
    } catch (se: SecurityException) {
        PersistedMediaResult(errorMessage = "Storage permission denied for the selected photo.")
    } catch (e: Exception) {
        Log.w("Formatters", "persistPickedImageWithValidation failed: ${e.message}")
        PersistedMediaResult(errorMessage = "Could not process selected photo. Please try again.")
    }
}

/**
 * Validates and persists a picked video clip into durable app-private storage and
 * extracts a real first-frame JPEG thumbnail via [MediaMetadataRetriever].
 */
suspend fun persistPickedVideoWithThumbnail(
    context: Context,
    sourceUri: Uri
): PersistedMediaResult = withContext(Dispatchers.IO) {
    try {
        val persistedVideo = copyPickedMediaToAppStorage(
            context = context,
            sourceUri = sourceUri,
            extension = "mp4",
            maxBytes = MediaValidationEngine.MAX_VIDEO_BYTES
        ) ?: return@withContext PersistedMediaResult(
            errorMessage = "Could not save video (it may exceed 150MB or be unreadable)."
        )
        val videoFile = File(persistedVideo.removePrefix("file://"))
        var thumbUri = ""
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(videoFile.absolutePath)
            val frame = retriever.getFrameAtTime(500_000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            if (frame != null) {
                val thumbDir = File(context.filesDir, "creator_media").apply { mkdirs() }
                val thumbFile = File(thumbDir, "thumb_${UUID.randomUUID().toString().take(12)}.jpg")
                thumbFile.outputStream().use { out ->
                    frame.compress(Bitmap.CompressFormat.JPEG, 85, out)
                }
                frame.recycle()
                if (thumbFile.exists() && thumbFile.length() > 0L) {
                    thumbUri = "file://${thumbFile.absolutePath}"
                }
            }
        } catch (thumbErr: Exception) {
            Log.w("Formatters", "Thumbnail extraction skipped: ${thumbErr.message}")
        } finally {
            runCatching { retriever.release() }
        }
        PersistedMediaResult(
            mediaUri = persistedVideo,
            thumbnailUri = thumbUri,
            sizeBytes = videoFile.length()
        )
    } catch (se: SecurityException) {
        PersistedMediaResult(errorMessage = "Storage permission denied for the selected video.")
    } catch (e: Exception) {
        Log.w("Formatters", "persistPickedVideoWithThumbnail failed: ${e.message}")
        PersistedMediaResult(errorMessage = "Could not process selected video. Please try another clip.")
    }
}

fun formatCompactCount(count: Long): String {
    val value = abs(count)
    val prefix = if (count < 0) "-" else ""
    return when {
        value >= 1_000_000_000L -> String.format(Locale.US, "%s%.1fB", prefix, value / 1_000_000_000.0)
        value >= 10_000_000L -> String.format(Locale.US, "%s%.1fM", prefix, value / 1_000_000.0)
        value >= 1_000_000L -> String.format(Locale.US, "%s%.2fM", prefix, value / 1_000_000.0).removeSuffix("0").removeSuffix(".")
        value >= 10_000L -> String.format(Locale.US, "%s%.1fK", prefix, value / 1_000.0)
        value >= 1_000L -> String.format(Locale.US, "%s%.1fK", prefix, value / 1_000.0)
        else -> "$prefix$value"
    }
}

fun formatExactNumber(count: Long): String {
    return NumberFormat.getNumberInstance(Locale.US).format(count)
}

fun formatClockTime(timestamp: Timestamp?): String {
    val date = timestamp?.toDate() ?: Date()
    return SimpleDateFormat("h:mm a", Locale.US).format(date).lowercase()
}

fun formatRelativeTime(timestamp: Timestamp?): String {
    if (timestamp == null) return "Just now"
    val diffMs = (System.currentTimeMillis() - timestamp.toDate().time).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    val hours = mins / 60L
    val days = hours / 24L
    return when {
        mins < 1L -> "Just now"
        mins < 60L -> "${mins}m"
        hours < 24L -> "${hours}h"
        days < 7L -> "${days}d"
        else -> SimpleDateFormat("MMM d", Locale.US).format(timestamp.toDate())
    }
}

fun currentDayKey(): String {
    return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}

fun resolvePresetDrawable(mediaKey: String): Int? {
    com.example.engine.AvatarCatalog.resolveDrawable(mediaKey)?.let { return it }
    return when (mediaKey) {
        // High-res curated media scene keys
        "curated_cinematic_alpine_lake", "curated_nature_alpine" -> R.drawable.img_avatar_scene_06
        "curated_arch_minimal_gallery", "curated_arch_brutalist", "curated_arch_glass_pavilion" -> R.drawable.img_avatar_scene_16
        "curated_street_rain", "curated_street_metro" -> R.drawable.img_avatar_scene_03
        "curated_interior_linen", "curated_fitness_studio" -> R.drawable.img_avatar_scene_13
        "curated_sunset_dunes", "curated_travel_desert" -> R.drawable.img_avatar_scene_04
        "curated_nature_mist" -> R.drawable.img_avatar_scene_02
        "curated_lifestyle_books" -> R.drawable.img_avatar_scene_15
        "curated_fashion_linen" -> R.drawable.img_avatar_scene_10
        "curated_art_gallery", "curated_art_canvas" -> R.drawable.img_avatar_scene_01
        "curated_tech_synth" -> R.drawable.img_avatar_scene_12
        "curated_arch_courtyard" -> R.drawable.img_avatar_scene_07
        // Legacy fallback resolution remapped to fresh high-res assets (old basic images removed)
        "preset_lifestyle" -> R.drawable.img_avatar_scene_13
        "preset_travel", "sunset_rooftop" -> R.drawable.img_avatar_scene_10
        "preset_fashion" -> R.drawable.img_avatar_scene_03
        "preset_studio" -> R.drawable.img_avatar_char_01
        "preset_neon" -> R.drawable.img_avatar_scene_09
        "preset_sunset" -> R.drawable.img_avatar_scene_01
        "preset_music" -> R.drawable.img_avatar_scene_14
        "preset_fitness" -> R.drawable.img_avatar_scene_05
        "preset_gaming" -> R.drawable.img_avatar_scene_09
        else -> null
    }
}

data class MediaPreset(
    val key: String,
    val label: String,
    val niche: String,
    val drawableRes: Int
)

val CURATED_MEDIA_PRESETS = com.example.engine.AvatarCatalog.ALL_AVATARS.map { asset ->
    MediaPreset(
        key = asset.key,
        label = asset.label,
        niche = asset.subTag,
        drawableRes = asset.drawableRes
    )
}
