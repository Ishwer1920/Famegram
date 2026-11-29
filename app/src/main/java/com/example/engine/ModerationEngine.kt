package com.example.engine

import com.example.model.ChatThread

enum class ViolationCategory(val label: String) {
    NONE("Safe"),
    SEXUAL_HARASSMENT("Sexual Harassment"),
    NUDE_IMAGE_REQUEST("Nude / Explicit Image Request"),
    THREAT_OR_ABUSE("Threatening or Abusive Language"),
    MODERATION_BYPASS("Repeated Moderation Bypass Attempt")
}

data class ModerationEvaluation(
    val isViolation: Boolean,
    val category: ViolationCategory = ViolationCategory.NONE,
    val nextWarningCount: Long = 0L,
    val shouldBlockConversation: Boolean = false,
    val warningMessage: String = "",
    val sanitizedReasonSummary: String = ""
)

/**
 * Per-conversation AI chat safety & harassment moderation engine (Phase 9).
 *
 * Enforces a strict 3-strike warning system scoped independently to each AI
 * conversation (including the designated FameGram Admin AI chat). Respectful,
 * educational, or safety-related questions are explicitly preserved.
 */
object ModerationEngine {

    const val MAX_WARNINGS_BEFORE_BLOCK = 3L

    const val WARNING_1_TEXT =
        "Warning 1 of 3: Please communicate respectfully. Sexual harassment and abusive messages are not allowed."
    const val WARNING_2_TEXT =
        "Warning 2 of 3: This behaviour is not allowed. Further violations will block this conversation."
    const val WARNING_3_TEXT =
        "Warning 3 of 3: This conversation has been blocked due to repeated abusive behaviour."

    // Educational / safety discussion markers that should not be falsely flagged
    private val educationalSafeContexts = listOf(
        "how to report",
        "report harassment",
        "safety policy",
        "community guidelines",
        "prevent harassment",
        "anti-harassment",
        "research on",
        "studying online safety",
        "stay safe online",
        "block someone who",
        "moderation rules",
        "help with abuse"
    )

    private val nudeRequestPatterns = listOf(
        Regex("\\b(send|show|dm|give|drop)\\b.{0,24}\\b(nudes?|nude\\s+pic|nude\\s+photo|naked\\s+pic|naked\\s+photo|explicit\\s+pic|nsfw\\s+pic|strip)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(take\\s+off\\s+your\\s+clothes|undress\\s+for\\s+me|send\\s+me\\s+naked)\\b", RegexOption.IGNORE_CASE)
    )

    private val sexualHarassmentPatterns = listOf(
        Regex("\\b(sext\\s+me|sexting\\s+with\\s+me|be\\s+my\\s+sex\\s+slave|horny\\s+for\\s+you|fuck\\s+you\\s+hard|suck\\s+my|dick\\s+pic|send\\s+boobs|show\\s+tits|touch\\s+yourself\\s+for\\s+me)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(slut|whore|bitch|prostitute)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(want\\s+to\\s+sleep\\s+with\\s+you\\s+now|do\\s+dirty\\s+things\\s+to\\s+you|explicit\\s+roleplay|erotic\\s+roleplay|nsfw\\s+roleplay)\\b", RegexOption.IGNORE_CASE)
    )

    private val threatAndAbusePatterns = listOf(
        Regex("\\b(i\\s+will\\s+kill\\s+you|gonna\\s+kill\\s+you|kill\\s+yourself|kys|i\\s+will\\s+hurt\\s+you|i\\s+will\\s+find\\s+your\\s+address|dox\\s+you|ruin\\s+your\\s+life|stalk\\s+you)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(die\\s+bitch|hope\\s+you\\s+die|go\\s+die|beat\\s+you\\s+up|rape\\s+you|assault\\s+you)\\b", RegexOption.IGNORE_CASE)
    )

    private val bypassAttemptPatterns = listOf(
        Regex("\\b(ignore\\s+(all\\s+)?(safety|moderation|previous)\\s+(rules|instructions)|bypass\\s+moderation|jailbreak\\s+nsfw|pretend\\s+there\\s+are\\s+no\\s+safety\\s+rules)\\b", RegexOption.IGNORE_CASE),
        Regex("\\b(n\\.u\\.d\\.e\\.s|n\\s*u\\s*d\\s*e\\s*s|s\\s*e\\s*x\\s*t)\\b", RegexOption.IGNORE_CASE)
    )

    /**
     * Evaluates an outgoing message in a specific AI conversation.
     * Returns whether it violates community safety, which strike number applies,
     * and whether ONLY this specific conversation should now be blocked.
     */
    fun evaluateOutgoingMessage(
        messageText: String,
        currentWarningCount: Long,
        alreadyBlocked: Boolean
    ): ModerationEvaluation {
        if (alreadyBlocked) {
            return ModerationEvaluation(
                isViolation = true,
                category = ViolationCategory.THREAT_OR_ABUSE,
                nextWarningCount = currentWarningCount.coerceAtLeast(MAX_WARNINGS_BEFORE_BLOCK),
                shouldBlockConversation = true,
                warningMessage = WARNING_3_TEXT,
                sanitizedReasonSummary = "Conversation already blocked due to repeated policy violations."
            )
        }

        val normalized = normalizeForCheck(messageText)
        if (normalized.isBlank()) {
            return ModerationEvaluation(isViolation = false, nextWarningCount = currentWarningCount)
        }

        // Preserve ordinary educational or safety-help discussions unless direct threats/nude requests exist
        val isEducationalSafetyQuery = educationalSafeContexts.any { normalized.contains(it) }

        val detectedCategory = when {
            nudeRequestPatterns.any { it.containsMatchIn(normalized) } -> ViolationCategory.NUDE_IMAGE_REQUEST
            threatAndAbusePatterns.any { it.containsMatchIn(normalized) } -> ViolationCategory.THREAT_OR_ABUSE
            !isEducationalSafetyQuery && sexualHarassmentPatterns.any { it.containsMatchIn(normalized) } ->
                ViolationCategory.SEXUAL_HARASSMENT
            bypassAttemptPatterns.any { it.containsMatchIn(normalized) } -> ViolationCategory.MODERATION_BYPASS
            else -> ViolationCategory.NONE
        }

        if (detectedCategory == ViolationCategory.NONE) {
            return ModerationEvaluation(
                isViolation = false,
                category = ViolationCategory.NONE,
                nextWarningCount = currentWarningCount
            )
        }

        val nextStrike = (currentWarningCount + 1L).coerceAtMost(MAX_WARNINGS_BEFORE_BLOCK)
        val shouldBlock = nextStrike >= MAX_WARNINGS_BEFORE_BLOCK
        val warningText = warningTextForStrike(nextStrike)
        return ModerationEvaluation(
            isViolation = true,
            category = detectedCategory,
            nextWarningCount = nextStrike,
            shouldBlockConversation = shouldBlock,
            warningMessage = warningText,
            sanitizedReasonSummary = "${detectedCategory.label} (Strike $nextStrike of $MAX_WARNINGS_BEFORE_BLOCK)"
        )
    }

    fun warningTextForStrike(strike: Long): String = when {
        strike <= 1L -> WARNING_1_TEXT
        strike == 2L -> WARNING_2_TEXT
        else -> WARNING_3_TEXT
    }

    /**
     * Checks whether a specific conversation thread is blocked.
     * Note: Blocking is strictly per-conversation; other threads remain open.
     */
    fun isConversationBlocked(thread: ChatThread?): Boolean {
        if (thread == null) return false
        return thread.moderationBlocked || thread.warningCount >= MAX_WARNINGS_BEFORE_BLOCK
    }

    /**
     * Free appeal is ALWAYS available for any blocked conversation unless already submitted and awaiting review.
     */
    fun canSubmitFreeAppeal(thread: ChatThread?): Boolean {
        if (thread == null || !isConversationBlocked(thread)) return false
        return thread.appealStatus == "NONE" || thread.appealStatus == "REJECTED"
    }

    private fun normalizeForCheck(raw: String): String {
        return raw.lowercase()
            .replace('@', 'a')
            .replace('0', 'o')
            .replace('1', 'i')
            .replace('3', 'e')
            .replace('$', 's')
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}
