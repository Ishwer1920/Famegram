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
        "preset_lifestyle" -> R.drawable.img_feed_lifestyle
        "preset_travel" -> R.drawable.img_feed_travel
        "preset_fashion" -> R.drawable.img_feed_fashion
        "preset_studio" -> R.drawable.img_feed_studio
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
    MediaPreset("preset_lifestyle", "Golden Hour Matcha", "Lifestyle", R.drawable.img_feed_lifestyle),
    MediaPreset("preset_travel", "Santorini Sunset", "Travel", R.drawable.img_feed_travel),
    MediaPreset("preset_fashion", "Neon Tokyo Street", "Fashion", R.drawable.img_feed_fashion),
    MediaPreset("preset_studio", "Creator Desk Setup", "Technology", R.drawable.img_feed_studio)
)
