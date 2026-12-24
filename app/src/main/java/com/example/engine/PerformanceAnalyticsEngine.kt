package com.example.engine

import kotlin.math.abs

/**
 * Time-window selector for Instagram-style creator performance analytics.
 */
enum class AnalyticsTimeframe(
    val id: String,
    val shortLabel: String,
    val fullLabel: String,
    val windowMs: Long,
    val bucketCount: Int
) {
    DAY_24H("24H", "24h", "Last 24 Hours", 86_400_000L, 12),
    WEEK_7D("7D", "7d", "Last 7 Days", 7L * 86_400_000L, 7),
    MONTH_30D("30D", "30d", "Last 30 Days", 30L * 86_400_000L, 10),
    YEAR_1Y("1Y", "1y", "Last Year", 365L * 86_400_000L, 12)
}

/**
 * Metric channel toggle for the Insights performance chart.
 */
enum class AnalyticsMetricChannel(val label: String) {
    CONNECTIONS("Connections"),
    SPARKS("Sparks"),
    ECHOES("Echoes"),
    AMPLIFY("Amplify"),
    REACH("Reach")
}

/**
 * Persisted timestamped growth/loss event recorded as the creator plays.
 */
data class MetricSnapshot(
    val timestampEpochMs: Long,
    val connectionsDelta: Long = 0L,
    val sparksDelta: Long = 0L,
    val echoesDelta: Long = 0L,
    val amplifyDelta: Long = 0L,
    val reachDelta: Long = 0L,
    val isNegative: Boolean = false
) {
    companion object {
        private const val FIELD_SEP = ","
        private const val RECORD_SEP = ";"
        const val MAX_STORED_EVENTS = 240

        fun encodeList(items: List<MetricSnapshot>): String =
            items.takeLast(MAX_STORED_EVENTS).joinToString(RECORD_SEP) { m ->
                "${m.timestampEpochMs}$FIELD_SEP${m.connectionsDelta}$FIELD_SEP${m.sparksDelta}" +
                    "$FIELD_SEP${m.echoesDelta}$FIELD_SEP${m.amplifyDelta}$FIELD_SEP${m.reachDelta}" +
                    "$FIELD_SEP${if (m.isNegative) 1 else 0}"
            }

        fun decodeList(raw: String?): List<MetricSnapshot> {
            if (raw.isNullOrBlank()) return emptyList()
            return raw.split(RECORD_SEP).mapNotNull { rec ->
                val p = rec.split(FIELD_SEP)
                if (p.size < 7) return@mapNotNull null
                val ts = p[0].toLongOrNull() ?: return@mapNotNull null
                MetricSnapshot(
                    timestampEpochMs = ts,
                    connectionsDelta = p[1].toLongOrNull() ?: 0L,
                    sparksDelta = p[2].toLongOrNull() ?: 0L,
                    echoesDelta = p[3].toLongOrNull() ?: 0L,
                    amplifyDelta = p[4].toLongOrNull() ?: 0L,
                    reachDelta = p[5].toLongOrNull() ?: 0L,
                    isNegative = p[6] == "1"
                )
            }
        }
    }
}

data class PerformanceWindowSummary(
    val timeframe: AnalyticsTimeframe,
    val connectionsGained: Long,
    val connectionsLost: Long,
    val connectionsNet: Long,
    val sparksGained: Long,
    val echoesGained: Long,
    val amplifyGained: Long,
    val reachGained: Long,
    val negativeEventsCount: Int,
    val engagementRatePct: Double,
    val buckets: List<Long>
)

object PerformanceAnalyticsEngine {

    fun summarize(
        snapshots: List<MetricSnapshot>,
        timeframe: AnalyticsTimeframe,
        channel: AnalyticsMetricChannel,
        nowEpochMs: Long = System.currentTimeMillis()
    ): PerformanceWindowSummary {
        val windowStart = nowEpochMs - timeframe.windowMs
        val inWindow = snapshots.filter { it.timestampEpochMs in windowStart..nowEpochMs }

        var connGain = 0L
        var connLoss = 0L
        var sparks = 0L
        var echoes = 0L
        var amplify = 0L
        var reach = 0L
        var negEvents = 0

        val bucketSizeMs = (timeframe.windowMs / timeframe.bucketCount).coerceAtLeast(1L)
        val bucketValues = LongArray(timeframe.bucketCount)

        inWindow.forEach { s ->
            if (s.connectionsDelta > 0L) connGain += s.connectionsDelta
            if (s.connectionsDelta < 0L) connLoss += abs(s.connectionsDelta)
            if (s.sparksDelta > 0L) sparks += s.sparksDelta
            if (s.echoesDelta > 0L) echoes += s.echoesDelta
            if (s.amplifyDelta > 0L) amplify += s.amplifyDelta
            if (s.reachDelta > 0L) reach += s.reachDelta
            if (s.isNegative || s.connectionsDelta < 0L) negEvents++

            val rawIdx = ((s.timestampEpochMs - windowStart) / bucketSizeMs).toInt()
            val idx = rawIdx.coerceIn(0, timeframe.bucketCount - 1)
            val deltaForChannel = when (channel) {
                AnalyticsMetricChannel.CONNECTIONS -> s.connectionsDelta
                AnalyticsMetricChannel.SPARKS -> s.sparksDelta
                AnalyticsMetricChannel.ECHOES -> s.echoesDelta
                AnalyticsMetricChannel.AMPLIFY -> s.amplifyDelta
                AnalyticsMetricChannel.REACH -> s.reachDelta
            }
            bucketValues[idx] += deltaForChannel
        }

        val totalInteractions = sparks + echoes + amplify
        val er = if (reach > 0L) {
            ((totalInteractions.toDouble() / reach.toDouble()) * 100.0).coerceIn(0.0, 99.9)
        } else {
            0.0
        }

        return PerformanceWindowSummary(
            timeframe = timeframe,
            connectionsGained = connGain,
            connectionsLost = connLoss,
            connectionsNet = connGain - connLoss,
            sparksGained = sparks,
            echoesGained = echoes,
            amplifyGained = amplify,
            reachGained = reach,
            negativeEventsCount = negEvents,
            engagementRatePct = er,
            buckets = bucketValues.toList()
        )
    }

    /**
     * Counts how many posts/reels were published in the last 24 hours from stored epoch CSV.
     */
    fun countRecentPosts24h(timestampsCsv: String?, nowEpochMs: Long = System.currentTimeMillis()): Int {
        if (timestampsCsv.isNullOrBlank()) return 0
        val cutoff = nowEpochMs - 86_400_000L
        return timestampsCsv.split(",")
            .mapNotNull { it.toLongOrNull() }
            .count { it >= cutoff && it <= nowEpochMs }
    }

    fun appendPostTimestamp(
        existingCsv: String?,
        timestampEpochMs: Long,
        nowEpochMs: Long = timestampEpochMs
    ): String {
        val cutoff = nowEpochMs - (7L * 86_400_000L)
        val kept = existingCsv.orEmpty()
            .split(",")
            .mapNotNull { it.toLongOrNull() }
            .filter { it >= cutoff }
        return (kept + timestampEpochMs).takeLast(50).joinToString(",")
    }

    fun formatPercent(pct: Double): String =
        if (pct == 0.0) "0.0%" else String.format("%.1f%%", pct)
}
