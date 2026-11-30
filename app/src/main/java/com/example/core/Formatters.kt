package com.example.core

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.R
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

suspend fun copyPickedMediaToAppStorage(
    context: Context,
    sourceUri: Uri,
    extension: String = "jpg"
): String? = withContext(Dispatchers.IO) {
    try {
        val safeExt = extension.lowercase().replace(Regex("[^a-z0-9]"), "").ifBlank { "jpg" }
        val mediaDir = File(context.filesDir, "creator_media").apply { mkdirs() }
        val targetFile = File(mediaDir, "media_${UUID.randomUUID().toString().take(12)}.$safeExt")
        context.contentResolver.openInputStream(sourceUri)?.use { input ->
            targetFile.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: return@withContext null
        "file://${targetFile.absolutePath}"
    } catch (e: Exception) {
        Log.w("Formatters", "Failed to persist picked media URI: ${e.message}")
        null
    }
}

suspend fun copyPickedImageToAppStorage(context: Context, sourceUri: Uri): String? =
    copyPickedMediaToAppStorage(context, sourceUri, "jpg")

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
    return when (mediaKey) {
        "curated_cinematic_alpine_lake" -> R.drawable.img_preset_cinematic_landscape
        "curated_arch_minimal_gallery" -> R.drawable.img_preset_minimal_architecture
        "curated_street_rain" -> R.drawable.img_preset_urban_dusk
        "curated_interior_linen" -> R.drawable.img_preset_modern_interior
        "curated_sunset_dunes" -> R.drawable.img_preset_sunset_atmosphere
        // Legacy fallback resolution for previously saved posts/profiles
        "preset_lifestyle" -> R.drawable.img_preset_modern_interior
        "preset_travel" -> R.drawable.img_preset_sunset_atmosphere
        "preset_fashion" -> R.drawable.img_preset_urban_dusk
        "preset_studio" -> R.drawable.img_preset_minimal_architecture
        else -> null
    }
}

data class MediaPreset(
    val key: String,
    val label: String,
    val niche: String,
    val drawableRes: Int
)

val CURATED_MEDIA_PRESETS = listOf(
    MediaPreset("curated_cinematic_alpine_lake", "Alpine Twilight Lake", "Cinematic Landscapes", R.drawable.img_preset_cinematic_landscape),
    MediaPreset("curated_arch_minimal_gallery", "Sunlit Concrete Courtyard", "Minimal Architecture", R.drawable.img_preset_minimal_architecture),
    MediaPreset("curated_street_rain", "After-Rain Boulevard", "Urban Photography", R.drawable.img_preset_urban_dusk),
    MediaPreset("curated_interior_linen", "Sunlit Linen Sanctuary", "Modern Interiors", R.drawable.img_preset_modern_interior),
    MediaPreset("curated_sunset_dunes", "Coastal Dune Twilight", "Sunset & Atmosphere", R.drawable.img_preset_sunset_atmosphere)
)
