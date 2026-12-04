package com.example.core

import android.os.SystemClock
import android.util.Log
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

/**
 * Phase 10: Centralized Error-to-UX Mapper.
 * Replaces raw technical Firestore/Auth/Network/Storage exceptions with clear,
 * actionable user-facing messages without ever leaking tokens, passwords, or internal stack traces.
 */
object UserFacingErrorMapper {

    enum class ErrorCategory {
        ACCESS_DENIED,
        NETWORK,
        UPLOAD_FAILED,
        SESSION_EXPIRED,
        BACKEND_UNAVAILABLE,
        ACCOUNT_DELETION_PENDING,
        VALIDATION,
        UNKNOWN
    }

    data class MappedError(
        val category: ErrorCategory,
        val userMessage: String,
        val isRetryable: Boolean
    )

    fun map(throwable: Throwable?, contextHint: String = ""): MappedError {
        val raw = throwable?.message.orEmpty()
        val lower = raw.lowercase()
        val hintLower = contextHint.lowercase()

        if (lower.contains("deletion_pending") || lower.contains("account deletion")) {
            return MappedError(
                category = ErrorCategory.ACCOUNT_DELETION_PENDING,
                userMessage = "Your account deletion is being processed.",
                isRetryable = false
            )
        }

        if (throwable is FirebaseFirestoreException) {
            return when (throwable.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED -> MappedError(
                    category = ErrorCategory.ACCESS_DENIED,
                    userMessage = "You don't have permission to access this section.",
                    isRetryable = false
                )
                FirebaseFirestoreException.Code.UNAUTHENTICATED -> MappedError(
                    category = ErrorCategory.SESSION_EXPIRED,
                    userMessage = "Your session has expired. Please sign in again.",
                    isRetryable = false
                )
                FirebaseFirestoreException.Code.UNAVAILABLE,
                FirebaseFirestoreException.Code.DEADLINE_EXCEEDED -> MappedError(
                    category = ErrorCategory.BACKEND_UNAVAILABLE,
                    userMessage = if (hintLower.contains("upload") || hintLower.contains("post")) {
                        "Your media could not be uploaded. Your post has not been published."
                    } else {
                        "This service is temporarily unavailable."
                    },
                    isRetryable = true
                )
                FirebaseFirestoreException.Code.RESOURCE_EXHAUSTED -> MappedError(
                    category = ErrorCategory.BACKEND_UNAVAILABLE,
                    userMessage = "Too many requests right now. Please wait a moment and try again.",
                    isRetryable = true
                )
                else -> MappedError(
                    category = ErrorCategory.UNKNOWN,
                    userMessage = if (hintLower.contains("upload") || hintLower.contains("post")) {
                        "Your media could not be uploaded. Your post has not been published."
                    } else {
                        "Something went wrong. Please try again."
                    },
                    isRetryable = true
                )
            }
        }

        if (throwable is FirebaseAuthException || lower.contains("unauthenticated") ||
            lower.contains("token expired") || lower.contains("session expired") ||
            lower.contains("requires-recent-login")
        ) {
            return MappedError(
                category = ErrorCategory.SESSION_EXPIRED,
                userMessage = "Your session has expired. Please sign in again.",
                isRetryable = false
            )
        }

        if (throwable is FirebaseNetworkException ||
            throwable is UnknownHostException ||
            throwable is SocketTimeoutException ||
            throwable is IOException ||
            lower.contains("unable to resolve host") ||
            lower.contains("network") ||
            lower.contains("offline") ||
            lower.contains("timeout")
        ) {
            return MappedError(
                category = ErrorCategory.NETWORK,
                userMessage = if (hintLower.contains("upload") || hintLower.contains("media")) {
                    "Your media could not be uploaded. Your post has not been published."
                } else {
                    "Connection problem. Please try again."
                },
                isRetryable = true
            )
        }

        if (lower.contains("permission_denied") || lower.contains("permission denied") ||
            lower.contains("access denied") || lower.contains("not authorized")
        ) {
            return MappedError(
                category = ErrorCategory.ACCESS_DENIED,
                userMessage = "You don't have permission to access this section.",
                isRetryable = false
            )
        }

        if (hintLower.contains("upload") || hintLower.contains("media") || lower.contains("storage")) {
            return MappedError(
                category = ErrorCategory.UPLOAD_FAILED,
                userMessage = "Your media could not be uploaded. Your post has not been published.",
                isRetryable = true
            )
        }

        if (lower.contains("unavailable") || lower.contains("internal") || lower.contains("503")) {
            return MappedError(
                category = ErrorCategory.BACKEND_UNAVAILABLE,
                userMessage = "This service is temporarily unavailable.",
                isRetryable = true
            )
        }

        return MappedError(
            category = ErrorCategory.UNKNOWN,
            userMessage = "Something went wrong. Please try again.",
            isRetryable = true
        )
    }

    fun messageFor(throwable: Throwable?, contextHint: String = ""): String =
        map(throwable, contextHint).userMessage
}

/**
 * Phase 2.4: Lightweight, zero-PII Performance & Health Telemetry Monitor.
 * Tracks cold startup duration, screen load latency, video startup latency,
 * Firestore read/write counters, and slow operation warnings without ever
 * logging passwords, tokens, emails, or private user content.
 */
object PerformanceMonitor {
    private const val TAG = "FameGramPerf"
    private const val SLOW_FRAME_THRESHOLD_MS = 32L
    private const val SLOW_OPERATION_THRESHOLD_MS = 600L

    data class MetricSample(
        val metricName: String,
        val durationMs: Long,
        val recordedAtEpochMs: Long,
        val slowWarning: Boolean
    )

    data class PerformanceSnapshot(
        val coldStartMs: Long,
        val activeListenersCount: Int,
        val firestoreReadsCount: Long,
        val firestoreWritesCount: Long,
        val slowOperationsCount: Int,
        val avgVideoStartupMs: Long,
        val recentSamples: List<MetricSample>
    )

    @Volatile
    private var appStartElapsedMs: Long = 0L

    @Volatile
    private var coldStartDurationMs: Long = 0L

    private val activeStarts = ConcurrentHashMap<String, Long>()
    private val samples = CopyOnWriteArrayList<MetricSample>()
    private val videoStartupDurations = CopyOnWriteArrayList<Long>()
    private val activeListeners = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var firestoreReads: Long = 0L

    @Volatile
    private var firestoreWrites: Long = 0L

    fun markAppStart(nowElapsedMs: Long = safeElapsedMs()) {
        if (appStartElapsedMs == 0L) {
            appStartElapsedMs = nowElapsedMs
        }
    }

    fun markFirstFrameRendered(nowElapsedMs: Long = safeElapsedMs()) {
        if (appStartElapsedMs > 0L && coldStartDurationMs == 0L) {
            coldStartDurationMs = (nowElapsedMs - appStartElapsedMs).coerceAtLeast(0L)
            recordDuration("cold_start", coldStartDurationMs, warnThresholdMs = 2_000L)
        }
    }

    fun beginTrace(traceKey: String, nowElapsedMs: Long = safeElapsedMs()) {
        activeStarts[traceKey] = nowElapsedMs
    }

    fun endTrace(
        traceKey: String,
        nowElapsedMs: Long = safeElapsedMs(),
        warnThresholdMs: Long = SLOW_OPERATION_THRESHOLD_MS
    ): Long {
        val started = activeStarts.remove(traceKey) ?: return 0L
        val elapsed = (nowElapsedMs - started).coerceAtLeast(0L)
        recordDuration(traceKey, elapsed, warnThresholdMs)
        return elapsed
    }

    fun recordVideoStartup(durationMs: Long) {
        val safe = durationMs.coerceAtLeast(0L)
        videoStartupDurations.add(safe)
        while (videoStartupDurations.size > 40) {
            videoStartupDurations.removeAt(0)
        }
        recordDuration("video_startup", safe, warnThresholdMs = 1_500L)
    }

    fun recordFrameDuration(frameDurationMs: Long) {
        if (frameDurationMs >= SLOW_FRAME_THRESHOLD_MS) {
            recordDuration("slow_frame", frameDurationMs, warnThresholdMs = SLOW_FRAME_THRESHOLD_MS)
        }
    }

    fun recordFirestoreRead(count: Int = 1) {
        firestoreReads += count.coerceAtLeast(1)
    }

    fun recordFirestoreWrite(count: Int = 1) {
        firestoreWrites += count.coerceAtLeast(1)
    }

    fun registerListener(listenerKey: String) {
        activeListeners.add(listenerKey)
    }

    fun unregisterListener(listenerKey: String) {
        activeListeners.remove(listenerKey)
    }

    fun recordDuration(
        metricName: String,
        durationMs: Long,
        warnThresholdMs: Long = SLOW_OPERATION_THRESHOLD_MS
    ) {
        val safeName = metricName.replace(Regex("[^a-zA-Z0-9_.:-]"), "_").take(64)
        val slow = durationMs >= warnThresholdMs
        val sample = MetricSample(
            metricName = safeName,
            durationMs = durationMs.coerceAtLeast(0L),
            recordedAtEpochMs = System.currentTimeMillis(),
            slowWarning = slow
        )
        samples.add(sample)
        while (samples.size > 80) {
            samples.removeAt(0)
        }
        runCatching {
            if (slow) {
                Log.w(TAG, "SLOW [$safeName] ${durationMs}ms (threshold=${warnThresholdMs}ms)")
            } else {
                Log.d(TAG, "PERF [$safeName] ${durationMs}ms")
            }
        }
    }

    fun snapshot(): PerformanceSnapshot {
        val videoAvg = if (videoStartupDurations.isEmpty()) 0L
        else videoStartupDurations.sum() / videoStartupDurations.size
        return PerformanceSnapshot(
            coldStartMs = coldStartDurationMs,
            activeListenersCount = activeListeners.size,
            firestoreReadsCount = firestoreReads,
            firestoreWritesCount = firestoreWrites,
            slowOperationsCount = samples.count { it.slowWarning },
            avgVideoStartupMs = videoAvg,
            recentSamples = samples.takeLast(25).reversed()
        )
    }

    fun resetForTest() {
        appStartElapsedMs = 0L
        coldStartDurationMs = 0L
        activeStarts.clear()
        samples.clear()
        videoStartupDurations.clear()
        activeListeners.clear()
        firestoreReads = 0L
        firestoreWrites = 0L
    }

    private fun safeElapsedMs(): Long = runCatching { SystemClock.elapsedRealtime() }
        .getOrElse { System.currentTimeMillis() }
}
