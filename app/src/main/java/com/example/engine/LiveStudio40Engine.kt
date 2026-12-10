package com.example.engine

import com.example.model.DirectoryPersona
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToLong
import kotlin.random.Random

/**
 * Live Studio 4.0 Engine:
 * - High-volume bounded floating reactions (1.8s..3.2s lifetime, capped active pool)
 * - 4 multi-guest stage layouts (1v1, 2-guest, 3-guest, 4-guest)
 * - Guest search & consent-aware invitation state (Simulated vs Real clearly distinguished)
 * - Non-duplicating Live Raids with idempotency protection
 * - Viral Live Discovery surge detection & distinct concurrent vs unique viewer invariant
 */
object LiveStudio40Engine {

    const val MIN_REACTION_DURATION_MS = 1_800L
    const val MAX_REACTION_DURATION_MS = 3_200L
    const val MAX_ACTIVE_PARTICLES_ULTRA = 36
    const val MAX_ACTIVE_PARTICLES_BALANCED = 24
    const val MAX_ACTIVE_PARTICLES_SAVER = 12
    const val MAX_GUESTS_ON_STAGE = 4

    enum class LiveStageLayout(
        val id: String,
        val label: String,
        val maxGuests: Int
    ) {
        SOLO_OR_1V1("1V1", "1v1 Split", 1),
        TWO_GUEST("2_GUEST", "2 Guests", 2),
        THREE_GUEST("3_GUEST", "3 Guests", 3),
        FOUR_GUEST("4_GUEST", "4-Guest Squad", 4);

        companion object {
            fun forGuestCount(count: Int): LiveStageLayout = when {
                count <= 1 -> SOLO_OR_1V1
                count == 2 -> TWO_GUEST
                count == 3 -> THREE_GUEST
                else -> FOUR_GUEST
            }
        }
    }

    enum class GuestInviteStatus(val label: String) {
        AVAILABLE("Invite"),
        PENDING_CONSENT("Awaiting Consent"),
        ACCEPTED_ON_STAGE("On Stage"),
        DECLINED("Declined")
    }

    data class LiveGuestCandidate(
        val id: String,
        val name: String,
        val handle: String,
        val niche: String,
        val isSimulated: Boolean,
        val requiresExplicitConsent: Boolean,
        val inviteStatus: GuestInviteStatus = GuestInviteStatus.AVAILABLE,
        val followerCount: Long = 0L
    )

    data class FloatingReactionParticle(
        val id: Long,
        val reaction: LiveQuickReaction,
        val spawnEpochMs: Long,
        val durationMs: Long,
        val horizontalOffsetFraction: Float, // -1f..1f
        val scale: Float
    ) {
        fun progressAt(nowMs: Long): Float {
            if (durationMs <= 0L) return 1f
            return ((nowMs - spawnEpochMs).toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
        }

        fun isExpired(nowMs: Long): Boolean = (nowMs - spawnEpochMs) >= durationMs
    }

    data class LiveRaidPlan(
        val raidId: String,
        val sourceHostHandle: String,
        val targetCreatorId: String,
        val targetCreatorName: String,
        val targetCreatorHandle: String,
        val isSimulatedTarget: Boolean,
        val transferredViewers: Long,
        val remainingSourceViewers: Long,
        val hostReputationBonus: Long
    )

    data class LiveAudienceIntegritySnapshot(
        val concurrentViewers: Long,
        val peakConcurrentViewers: Long,
        val uniqueViewers: Long,
        val viralDiscoveryActive: Boolean,
        val viralSurgeFactor: Double
    )

    /**
     * Enforces the core audience integrity invariant:
     * uniqueViewers >= peakConcurrentViewers >= concurrentViewers >= 0
     */
    fun reconcileAudienceCounters(
        previousUnique: Long,
        previousPeak: Long,
        previousConcurrent: Long,
        newConcurrent: Long,
        viralDiscoveryActive: Boolean = false
    ): LiveAudienceIntegritySnapshot {
        val safeConcurrent = newConcurrent.coerceAtLeast(0L)
        val safePeak = max(previousPeak.coerceAtLeast(0L), safeConcurrent)
        val positiveArrivals = (safeConcurrent - previousConcurrent.coerceAtLeast(0L)).coerceAtLeast(0L)
        // Account for natural viewer turnover even when concurrent stays flat
        val churnArrivals = if (safeConcurrent > 20L) max(1L, safeConcurrent / 120L) else 0L
        val computedUnique = max(
            max(previousUnique.coerceAtLeast(0L) + positiveArrivals + churnArrivals, safePeak),
            safeConcurrent
        )
        return LiveAudienceIntegritySnapshot(
            concurrentViewers = safeConcurrent,
            peakConcurrentViewers = safePeak,
            uniqueViewers = computedUnique,
            viralDiscoveryActive = viralDiscoveryActive,
            viralSurgeFactor = if (viralDiscoveryActive) 1.38 else 1.0
        )
    }

    /**
     * Spawns a bounded burst of floating reaction particles with lifetimes strictly in 1.8s..3.2s.
     * Prunes expired particles first and enforces the graphics-tier active particle ceiling so
     * high-volume streams never degrade frame pacing.
     */
    fun spawnReactionBurst(
        existing: List<FloatingReactionParticle>,
        reaction: LiveQuickReaction,
        burstCount: Int,
        nowMs: Long = System.currentTimeMillis(),
        maxActiveParticles: Int = MAX_ACTIVE_PARTICLES_BALANCED,
        nextIdStart: Long = nowMs,
        rng: Random = Random.Default
    ): List<FloatingReactionParticle> {
        val cap = maxActiveParticles.coerceIn(4, MAX_ACTIVE_PARTICLES_ULTRA)
        val alive = existing.filterNot { it.isExpired(nowMs) }.toMutableList()
        val countToAdd = burstCount.coerceIn(1, 8)
        for (i in 0 until countToAdd) {
            val duration = rng.nextLong(MIN_REACTION_DURATION_MS, MAX_REACTION_DURATION_MS + 1L)
            alive += FloatingReactionParticle(
                id = nextIdStart + i,
                reaction = reaction,
                spawnEpochMs = nowMs + (i * 45L),
                durationMs = duration,
                horizontalOffsetFraction = rng.nextDouble(-0.85, 0.85).toFloat(),
                scale = rng.nextDouble(0.85, 1.25).toFloat()
            )
        }
        return if (alive.size > cap) alive.takeLast(cap) else alive
    }

    fun pruneExpiredParticles(
        particles: List<FloatingReactionParticle>,
        nowMs: Long = System.currentTimeMillis()
    ): List<FloatingReactionParticle> = particles.filterNot { it.isExpired(nowMs) }

    /**
     * Computes an organic viral reaction burst size proportional to active audience size,
     * safely bounded for rendering while allowing large counter increments.
     */
    fun visualBurstSizeForAudience(currentViewers: Long): Int = when {
        currentViewers >= 1_000_000L -> 6
        currentViewers >= 50_000L -> 5
        currentViewers >= 5_000L -> 4
        currentViewers >= 200L -> 3
        currentViewers >= 20L -> 2
        else -> 1
    }

    /**
     * Searches simulated and real creator candidates for Live Studio multi-guest invitations.
     * Real creators ALWAYS require explicit consent (`requiresExplicitConsent = true`).
     */
    fun searchGuestCandidates(
        query: String,
        simulatedDirectory: List<DirectoryPersona>,
        realCreators: List<LiveGuestCandidate> = emptyList(),
        activeGuestIds: Set<String> = emptySet(),
        pendingConsentIds: Set<String> = emptySet()
    ): List<LiveGuestCandidate> {
        val q = query.trim().lowercase()
        val realMapped = realCreators.map { c ->
            val status = when {
                c.id in activeGuestIds -> GuestInviteStatus.ACCEPTED_ON_STAGE
                c.id in pendingConsentIds -> GuestInviteStatus.PENDING_CONSENT
                else -> GuestInviteStatus.AVAILABLE
            }
            c.copy(isSimulated = false, requiresExplicitConsent = true, inviteStatus = status)
        }
        val simMapped = simulatedDirectory.map { p ->
            val status = if (p.id in activeGuestIds) GuestInviteStatus.ACCEPTED_ON_STAGE else GuestInviteStatus.AVAILABLE
            LiveGuestCandidate(
                id = p.id,
                name = p.name,
                handle = p.handle,
                niche = p.niche,
                isSimulated = true,
                requiresExplicitConsent = false,
                inviteStatus = status,
                followerCount = p.simulatedFollowers
            )
        }
        val combined = realMapped + simMapped
        if (q.isEmpty()) return combined.take(24)
        return combined.filter { c ->
            c.name.lowercase().contains(q) ||
                c.handle.lowercase().contains(q) ||
                c.niche.lowercase().contains(q)
        }.take(24)
    }

    /**
     * Requests a guest invite while strictly enforcing consent for real users and the 4-guest stage cap.
     */
    fun requestGuestInvite(
        candidate: LiveGuestCandidate,
        currentActiveGuestCount: Int
    ): Result<GuestInviteStatus> {
        if (currentActiveGuestCount >= MAX_GUESTS_ON_STAGE) {
            return Result.failure(IllegalStateException("Stage is full (maximum $MAX_GUESTS_ON_STAGE guests)."))
        }
        return if (candidate.requiresExplicitConsent || !candidate.isSimulated) {
            // Real players must explicitly accept before appearing on stage
            Result.success(GuestInviteStatus.PENDING_CONSENT)
        } else {
            Result.success(GuestInviteStatus.ACCEPTED_ON_STAGE)
        }
    }

    /**
     * Plans a Live Raid that transfers a portion of the active audience to another creator
     * WITHOUT duplicating viewers (`transferredViewers + remainingSourceViewers == currentConcurrentViewers`)
     * and enforces idempotency via [executedRaidIds].
     */
    fun planLiveRaid(
        raidId: String,
        sourceHostHandle: String,
        sourceConcurrentViewers: Long,
        target: DirectoryPersona,
        executedRaidIds: Set<String>,
        transferRatio: Double = 0.78
    ): Result<LiveRaidPlan> {
        if (raidId.isBlank() || raidId in executedRaidIds) {
            return Result.failure(IllegalStateException("This Live Raid has already been executed."))
        }
        val safeSource = sourceConcurrentViewers.coerceAtLeast(0L)
        if (safeSource <= 0L) {
            return Result.failure(IllegalStateException("You need active viewers before launching a Live Raid."))
        }
        val clampedRatio = transferRatio.coerceIn(0.25, 0.92)
        val transferred = min(safeSource, max(1L, (safeSource * clampedRatio).roundToLong()))
        val remaining = (safeSource - transferred).coerceAtLeast(0L)
        val repBonus = when {
            transferred >= 100_000L -> 45L
            transferred >= 10_000L -> 25L
            transferred >= 500L -> 12L
            else -> 5L
        }
        return Result.success(
            LiveRaidPlan(
                raidId = raidId,
                sourceHostHandle = sourceHostHandle,
                targetCreatorId = target.id,
                targetCreatorName = target.name,
                targetCreatorHandle = target.handle,
                isSimulatedTarget = true,
                transferredViewers = transferred,
                remainingSourceViewers = remaining,
                hostReputationBonus = repBonus
            )
        )
    }
}
