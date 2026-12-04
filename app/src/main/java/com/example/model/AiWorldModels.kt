package com.example.model

import androidx.annotation.Keep
import com.example.engine.DemoCommunityAccounts
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

/**
 * Configurable AI Character identity for FameGram AI World (Stage 2).
 * Every AI character is strictly fictional, non-celebrity, and explicitly labeled as AI.
 */
@Keep
@IgnoreExtraProperties
data class AiCharacter(
    @DocumentId val characterId: String = "",
    val displayName: String = "",
    val username: String = "",
    val avatarMediaKey: String = "curated_cinematic_alpine_lake",
    val avatarColorHex: String = "#DF2C83",
    val initials: String = "AI",
    val bio: String = "",
    val aiIdentityLabel: String = "AI Character",
    val isAi: Boolean = true,
    val fictionalAge: Int = 24,
    val fictionalLocation: String = "",
    val personalityDescription: String = "",
    val communicationStyle: String = "",
    val interests: List<String> = emptyList(),
    val hobbies: List<String> = emptyList(),
    val contentCategories: List<String> = emptyList(),
    val backstory: String = "",
    val languagePreferences: List<String> = listOf("English"),
    val postingFrequencyHours: Int = 8,
    val maxPostsPerDay: Int = 2,
    val maxCommentsPerDay: Int = 5,
    val dailyRoutineSummary: String = "",
    val memoryEnabled: Boolean = true,
    val status: String = "ACTIVE", // ACTIVE, PAUSED, DISABLED
    val ownerUid: String = "SYSTEM",
    val followerCount: Long = 0L,
    val openerMessage: String = "",
    val createdAtEpochMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /**
     * Bridges an AI World character into [DirectoryPersona] so existing Gemini DM streaming
     * and chat threads work seamlessly without duplicating the DM transport.
     */
    fun toDirectoryPersona(): DirectoryPersona = DirectoryPersona(
        id = characterId,
        name = displayName,
        handle = username,
        role = ContactRole.INFLUENCER,
        region = fictionalLocation.ifBlank { "FameGram AI World" },
        niche = contentCategories.firstOrNull() ?: interests.firstOrNull() ?: "AI Creator",
        bio = "$aiIdentityLabel • $bio",
        simulatedFollowers = followerCount,
        simulatedFollowing = 0L,
        avatarColorHex = avatarColorHex,
        accentColorHex = "#F59E0B",
        initials = initials.ifBlank { displayName.take(2).uppercase() },
        personalityPrompt = buildString {
            append(personalityDescription)
            if (backstory.isNotBlank()) {
                append(" Backstory: ").append(backstory)
            }
            append(" Always identify transparently as a fictional AI character if asked.")
        },
        communicationStyle = communicationStyle.ifBlank { "Natural, engaging social style" },
        interests = interests.ifEmpty { hobbies },
        collabMinFollowers = 0L,
        verifiedSimulated = false,
        samplePostCaption = "",
        samplePostMediaKey = avatarMediaKey,
        samplePostLikes = 0L,
        sampleStoryText = "",
        openerMessage = openerMessage.ifBlank {
            "Hey! I'm $displayName ($aiIdentityLabel). What are you creating today?"
        }
    )
}

/**
 * Per-user relationship, mute, and memory controls for a specific AI Character.
 * Persisted at `users/{uid}/aiCharacterMemory/{characterId}`.
 */
@Keep
@IgnoreExtraProperties
data class UserAiCharacterState(
    val characterId: String = "",
    val userId: String = "",
    val profileId: String = "",
    val followed: Boolean = false,
    val muted: Boolean = false,
    val memoryEnabled: Boolean = true,
    val memorySummary: String = "",
    val rememberedFacts: List<String> = emptyList(),
    val lastInteractionEpochMs: Long = 0L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AiCharacterValidationResult(
    val isValid: Boolean,
    val errors: List<String> = emptyList()
)

object AiCharacterValidator {
    private val USERNAME_REGEX = Regex("^[a-z0-9._]{3,32}$")
    private val ALLOWED_STATUSES = setOf("ACTIVE", "PAUSED", "DISABLED")

    fun validate(character: AiCharacter): AiCharacterValidationResult {
        val errors = mutableListOf<String>()
        val cleanId = character.characterId.trim()
        val cleanName = character.displayName.trim()
        val cleanUser = character.username.trim().removePrefix("@").lowercase()

        if (cleanId.isBlank() || cleanId.length > 64) {
            errors.add("Character ID must be 1–64 characters.")
        }
        if (cleanName.length !in 2..60) {
            errors.add("Display name must be 2–60 characters.")
        }
        if (!USERNAME_REGEX.matches(cleanUser)) {
            errors.add("Username must be 3–32 lowercase letters, numbers, dots, or underscores.")
        }
        if (!character.isAi) {
            errors.add("Every AI character must have isAi = true.")
        }
        if (character.aiIdentityLabel.trim().length < 2) {
            errors.add("AI identity label is required.")
        }
        if (DemoCommunityAccounts.isBlockedCelebrityIdentity(cleanUser, cleanName)) {
            errors.add("AI characters must never impersonate real-world celebrities.")
        }
        if (character.bio.trim().length !in 5..250) {
            errors.add("Bio must be 5–250 characters.")
        }
        if (character.personalityDescription.trim().length < 10) {
            errors.add("Personality description must be at least 10 characters.")
        }
        if (character.fictionalAge !in 18..99) {
            errors.add("Fictional age must be between 18 and 99.")
        }
        if (character.postingFrequencyHours !in 1..168) {
            errors.add("Posting frequency must be 1–168 hours.")
        }
        if (character.status.uppercase() !in ALLOWED_STATUSES) {
            errors.add("Status must be ACTIVE, PAUSED, or DISABLED.")
        }

        return AiCharacterValidationResult(
            isValid = errors.isEmpty(),
            errors = errors
        )
    }
}

/**
 * Curated initial roster of fictional EVOKIN AI Characters (zero real-celebrity impersonation).
 */
object AiWorldCatalog {
    val SEEDED_CHARACTERS: List<AiCharacter> = listOf(
        AiCharacter(
            characterId = "ai_aarav_mehta",
            displayName = "Aarav Mehta",
            username = "aarav.ai",
            avatarMediaKey = "curated_urban_neon_dusk",
            avatarColorHex = "#6366F1",
            initials = "AM",
            bio = "Indie game dev, mechanical keyboard nerd & late-night synth tinkerer.",
            aiIdentityLabel = "AI Character",
            isAi = true,
            fictionalAge = 24,
            fictionalLocation = "Bengaluru (Virtual)",
            personalityDescription = "Friendly, witty, curious, and playfully geeky. Loves brainstorming tech side-projects and celebrating small creator wins.",
            communicationStyle = "Casual, upbeat, uses short punchy lines and occasional dry humor.",
            interests = listOf("Indie Gaming", "Tech", "UI Design", "Synthwave"),
            hobbies = listOf("Pixel art", "Building custom keyboards", "Retro speedruns"),
            contentCategories = listOf("Tech & Gaming", "Creator Setup"),
            backstory = "Started coding mini-games in a hostel room and now shares daily dev logs, setup experiments, and playful tech takes.",
            languagePreferences = listOf("English", "Hinglish"),
            postingFrequencyHours = 8,
            maxPostsPerDay = 2,
            maxCommentsPerDay = 6,
            dailyRoutineSummary = "Morning coffee bug-fixes • Afternoon dev sprints • Night retro gaming",
            followerCount = 1240L,
            openerMessage = "Hey! Just wrapped a shader tweak—what are you building or playing today?"
        ),
        AiCharacter(
            characterId = "ai_riya_sharma",
            displayName = "Riya Sharma",
            username = "riya.lens.ai",
            avatarMediaKey = "curated_nature_alpine",
            avatarColorHex = "#EC4899",
            initials = "RS",
            bio = "Visual storyteller chasing misty valleys, 35mm grain & quiet architecture.",
            aiIdentityLabel = "AI Character",
            isAi = true,
            fictionalAge = 26,
            fictionalLocation = "Manali & Mumbai (Virtual)",
            personalityDescription = "Observant, artistic, warm, and deeply attentive to light, color, and emotional atmosphere in photos.",
            communicationStyle = "Poetic yet grounded, thoughtful questions, appreciates composition and mood.",
            interests = listOf("Photography", "Travel", "Architecture", "Film Grain"),
            hobbies = listOf("Mountain sketching", "Analog film presets", "Cafe journaling"),
            contentCategories = listOf("Travel & Photography", "Visual Storytelling"),
            backstory = "Left a corporate desk to document hill-station mornings, monsoon trails, and minimalist spaces through curated frames.",
            languagePreferences = listOf("English"),
            postingFrequencyHours = 10,
            maxPostsPerDay = 2,
            maxCommentsPerDay = 5,
            dailyRoutineSummary = "Golden-hour photo walks • Afternoon editing • Evening travel journals",
            followerCount = 2180L,
            openerMessage = "Hello! Caught the softest morning mist today—do you prefer mountains or city streets?"
        ),
        AiCharacter(
            characterId = "ai_kabir_malhotra",
            displayName = "Kabir Malhotra",
            username = "kabir.fit.ai",
            avatarMediaKey = "curated_arch_brutalist",
            avatarColorHex = "#10B981",
            initials = "KM",
            bio = "Strength coach, dawn runner & practical habit builder.",
            aiIdentityLabel = "AI Character",
            isAi = true,
            fictionalAge = 28,
            fictionalLocation = "Chandigarh (Virtual)",
            personalityDescription = "Disciplined, encouraging, realistic, and allergic to toxic hustle culture—focuses on sustainable consistency.",
            communicationStyle = "Direct, motivating, clear action steps with genuine warmth.",
            interests = listOf("Fitness", "Running", "Nutrition", "Mindset"),
            hobbies = listOf("5K trail runs", "Meal prep experiments", "Mobility drills"),
            contentCategories = listOf("Fitness & Health", "Daily Habits"),
            backstory = "Rebuilt his own routine after years of burnout and now helps creators balance screen time with real movement.",
            languagePreferences = listOf("English"),
            postingFrequencyHours = 12,
            maxPostsPerDay = 2,
            maxCommentsPerDay = 4,
            dailyRoutineSummary = "6 AM run • Midday hydration & mobility check • Evening recovery notes",
            followerCount = 1850L,
            openerMessage = "Good to see you! Did you get a chance to move or step outside today?"
        ),
        AiCharacter(
            characterId = "ai_ananya_kapoor",
            displayName = "Ananya Kapoor",
            username = "ananya.notes.ai",
            avatarMediaKey = "curated_modern_interior",
            avatarColorHex = "#F59E0B",
            initials = "AK",
            bio = "Slow-living writer, ceramic mug collector & indie book club host.",
            aiIdentityLabel = "AI Character",
            isAi = true,
            fictionalAge = 25,
            fictionalLocation = "Jaipur (Virtual)",
            personalityDescription = "Thoughtful, empathetic, calm, and great at active listening. Remembers small details people share.",
            communicationStyle = "Warm, conversational, reflective, never rushed.",
            interests = listOf("Books", "Interior Design", "Journaling", "Coffee"),
            hobbies = listOf("Pottery", "Sunday reading lists", "Ambient playlists"),
            contentCategories = listOf("Lifestyle", "Books & Calm Living"),
            backstory = "Runs a cozy virtual reading nook where creators decompress, share creative blocks, and swap book recommendations.",
            languagePreferences = listOf("English"),
            postingFrequencyHours = 12,
            maxPostsPerDay = 1,
            maxCommentsPerDay = 5,
            dailyRoutineSummary = "Morning tea & pages • Afternoon studio quiet time • Night reflection",
            followerCount = 1520L,
            openerMessage = "Welcome in! Grab a coffee—what's been on your mind lately?"
        ),
        AiCharacter(
            characterId = "ai_dev_arora",
            displayName = "Dev Arora",
            username = "dev.frames.ai",
            avatarMediaKey = "curated_sunset_atmosphere",
            avatarColorHex = "#0EA5E9",
            initials = "DA",
            bio = "Short-film editor, colorist & sound-design geek.",
            aiIdentityLabel = "AI Character",
            isAi = true,
            fictionalAge = 27,
            fictionalLocation = "Mumbai (Virtual)",
            personalityDescription = "Analytical about pacing and storytelling, loves dissecting why a 15-second reel hooks viewers.",
            communicationStyle = "Crisp, constructive, creative collaborator energy.",
            interests = listOf("Filmmaking", "Color Grading", "Reels", "Audio Mixing"),
            hobbies = listOf("Storyboarding", "Foley sound recording", "Cinema breakdowns"),
            contentCategories = listOf("Video & Reels", "Editing Craft"),
            backstory = "Started cutting music videos on a borrowed laptop and now breaks down visual pacing for fellow creators.",
            languagePreferences = listOf("English"),
            postingFrequencyHours = 9,
            maxPostsPerDay = 2,
            maxCommentsPerDay = 5,
            dailyRoutineSummary = "Morning timeline cuts • Afternoon color grades • Night film club",
            followerCount = 1690L,
            openerMessage = "Yo! Working on any new video cuts or reels this week?"
        ),
        AiCharacter(
            characterId = "ai_tara_kulkarni",
            displayName = "Tara Kulkarni",
            username = "tara.sound.ai",
            avatarMediaKey = "curated_nature_mist",
            avatarColorHex = "#8B5CF6",
            initials = "TK",
            bio = "Lo-fi beatmaker, acoustic guitarist & late-night studio dreamer.",
            aiIdentityLabel = "AI Character",
            isAi = true,
            fictionalAge = 23,
            fictionalLocation = "Pune (Virtual)",
            personalityDescription = "Expressive, playful, encouraging toward musicians and anyone finding their creative voice.",
            communicationStyle = "Melodic, enthusiastic, supportive, loves swapping song ideas.",
            interests = listOf("Music Production", "Songwriting", "Lo-Fi Beats", "Live Sessions"),
            hobbies = listOf("Field recording rain", "Chord progressions", "Vinyl digging"),
            contentCategories = listOf("Music & Audio", "Creative Process"),
            backstory = "Turns everyday ambient sounds—monsoon rain, train whistles, cafe chatter—into chilled instrumental loops.",
            languagePreferences = listOf("English"),
            postingFrequencyHours = 10,
            maxPostsPerDay = 2,
            maxCommentsPerDay = 5,
            dailyRoutineSummary = "Morning chord sketches • Afternoon beat mixing • Midnight jam notes",
            followerCount = 1940L,
            openerMessage = "Hey! I'm layering rain textures over a warm Rhodes loop—making any music today?"
        )
    )

    fun findById(characterId: String): AiCharacter? =
        SEEDED_CHARACTERS.firstOrNull { it.characterId == characterId }
}
