package com.example.engine

import com.example.R
import kotlin.math.abs

enum class AvatarCategory(val label: String) {
    ALL("All"),
    CHARACTERS("Characters"),
    SCENES("Scenes")
}

data class AvatarAsset(
    val key: String,
    val label: String,
    val category: AvatarCategory,
    val subTag: String,
    val drawableRes: Int
)

/**
 * Curated EVOKIN STUDIOS High-Resolution Avatar & Scene Catalog (32 total assets):
 * - 16 Photorealistic Creator Character Portraits (8 Male + 8 Female)
 * - 16 Ultra-Sharp Nature, Urban & Studio Scenery Images
 *
 * Replaces all legacy basic preset images while preserving transparent fallback resolution
 * for previously saved user profiles and posts.
 */
object AvatarCatalog {

    const val DEFAULT_AVATAR_KEY = "avatar_char_01"
    const val DEFAULT_SCENE_KEY = "avatar_scene_01"

    val CHARACTER_AVATARS: List<AvatarAsset> = listOf(
        // Featured High-Resolution Studio Portraits
        AvatarAsset("avatar_studio_01", "Studio Monochrome", AvatarCategory.CHARACTERS, "Studio", R.drawable.img_avatar_studio_1),
        AvatarAsset("avatar_studio_02", "Studio Editorial", AvatarCategory.CHARACTERS, "Studio", R.drawable.img_avatar_studio_2),
        // 8 Male Creator Portraits
        AvatarAsset("avatar_char_01", "Aarav — Director", AvatarCategory.CHARACTERS, "Male", R.drawable.img_avatar_char_01),
        AvatarAsset("avatar_char_02", "Jin — Streetwear", AvatarCategory.CHARACTERS, "Male", R.drawable.img_avatar_char_02),
        AvatarAsset("avatar_char_03", "Marcus — Esports", AvatarCategory.CHARACTERS, "Male", R.drawable.img_avatar_char_03),
        AvatarAsset("avatar_char_04", "Liam — Indie Rock", AvatarCategory.CHARACTERS, "Male", R.drawable.img_avatar_char_04),
        AvatarAsset("avatar_char_05", "Kael — Cyberpunk", AvatarCategory.CHARACTERS, "Male", R.drawable.img_avatar_char_05),
        AvatarAsset("avatar_char_06", "Devon — Fitness", AvatarCategory.CHARACTERS, "Male", R.drawable.img_avatar_char_06),
        AvatarAsset("avatar_char_07", "Mateo — Luxury Travel", AvatarCategory.CHARACTERS, "Male", R.drawable.img_avatar_char_07),
        AvatarAsset("avatar_char_08", "Noah — Photographer", AvatarCategory.CHARACTERS, "Male", R.drawable.img_avatar_char_08),
        // 8 Female Creator Portraits
        AvatarAsset("avatar_char_09", "Sienna — Haute Fashion", AvatarCategory.CHARACTERS, "Female", R.drawable.img_avatar_char_09),
        AvatarAsset("avatar_char_10", "Nova — Sci-Fi Dreamer", AvatarCategory.CHARACTERS, "Female", R.drawable.img_avatar_char_10),
        AvatarAsset("avatar_char_11", "Aria — Pop Vocalist", AvatarCategory.CHARACTERS, "Female", R.drawable.img_avatar_char_11),
        AvatarAsset("avatar_char_12", "Chloe — Golden Hour", AvatarCategory.CHARACTERS, "Female", R.drawable.img_avatar_char_12),
        AvatarAsset("avatar_char_13", "Mika — Pro Streamer", AvatarCategory.CHARACTERS, "Female", R.drawable.img_avatar_char_13),
        AvatarAsset("avatar_char_14", "Elena — Red Carpet", AvatarCategory.CHARACTERS, "Female", R.drawable.img_avatar_char_14),
        AvatarAsset("avatar_char_15", "Zara — Masquerade", AvatarCategory.CHARACTERS, "Female", R.drawable.img_avatar_char_15),
        AvatarAsset("avatar_char_16", "Kira — Urban Dancer", AvatarCategory.CHARACTERS, "Female", R.drawable.img_avatar_char_16)
    )

    val SCENE_AVATARS: List<AvatarAsset> = listOf(
        // 8 Nature & Travel Scenery Images
        AvatarAsset("avatar_scene_01", "Lavender Sunset Villa", AvatarCategory.SCENES, "Nature", R.drawable.img_avatar_scene_01),
        AvatarAsset("avatar_scene_02", "Northern Lights Peak", AvatarCategory.SCENES, "Nature", R.drawable.img_avatar_scene_02),
        AvatarAsset("avatar_scene_03", "Neon Rain Tokyo", AvatarCategory.SCENES, "Urban", R.drawable.img_avatar_scene_03),
        AvatarAsset("avatar_scene_04", "Twilight Sahara Dunes", AvatarCategory.SCENES, "Nature", R.drawable.img_avatar_scene_04),
        AvatarAsset("avatar_scene_05", "Turquoise Cliff Cove", AvatarCategory.SCENES, "Travel", R.drawable.img_avatar_scene_05),
        AvatarAsset("avatar_scene_06", "Misty Alpine Lake", AvatarCategory.SCENES, "Nature", R.drawable.img_avatar_scene_06),
        AvatarAsset("avatar_scene_07", "Kyoto Sakura Canal", AvatarCategory.SCENES, "Travel", R.drawable.img_avatar_scene_07),
        AvatarAsset("avatar_scene_08", "Cosmic Nebula Sky", AvatarCategory.SCENES, "Cosmos", R.drawable.img_avatar_scene_08),
        // 8 Aesthetic Lifestyle & Studio Scenes
        AvatarAsset("avatar_scene_09", "RGB Streaming Rig", AvatarCategory.SCENES, "Gaming", R.drawable.img_avatar_scene_09),
        AvatarAsset("avatar_scene_10", "Rooftop Sunset Skyline", AvatarCategory.SCENES, "City", R.drawable.img_avatar_scene_10),
        AvatarAsset("avatar_scene_11", "Cyberpunk Supercar", AvatarCategory.SCENES, "Urban", R.drawable.img_avatar_scene_11),
        AvatarAsset("avatar_scene_12", "Vinyl Music Studio", AvatarCategory.SCENES, "Studio", R.drawable.img_avatar_scene_12),
        AvatarAsset("avatar_scene_13", "Marble Skyline Loft", AvatarCategory.SCENES, "Interior", R.drawable.img_avatar_scene_13),
        AvatarAsset("avatar_scene_14", "Concert Laser Stage", AvatarCategory.SCENES, "Music", R.drawable.img_avatar_scene_14),
        AvatarAsset("avatar_scene_15", "Rainy Cafe Window", AvatarCategory.SCENES, "Cozy", R.drawable.img_avatar_scene_15),
        AvatarAsset("avatar_scene_16", "Glass Atrium Museum", AvatarCategory.SCENES, "Architecture", R.drawable.img_avatar_scene_16)
    )

    val ALL_AVATARS: List<AvatarAsset> = CHARACTER_AVATARS + SCENE_AVATARS

    private val BY_KEY: Map<String, AvatarAsset> = ALL_AVATARS.associateBy { it.key }

    fun findByKey(key: String?): AvatarAsset? = key?.let { BY_KEY[it] }

    fun byCategory(category: AvatarCategory): List<AvatarAsset> = when (category) {
        AvatarCategory.ALL -> ALL_AVATARS
        AvatarCategory.CHARACTERS -> CHARACTER_AVATARS
        AvatarCategory.SCENES -> SCENE_AVATARS
    }

    fun resolveDrawable(key: String?): Int? = findByKey(key)?.drawableRes

    /**
     * Deterministically assigns a high-resolution Character Portrait avatar to any AI persona/NPC
     * so feeds, stories, explore cards, and DMs feel alive and authentic instead of initials.
     */
    fun avatarKeyForPersona(persona: com.example.model.DirectoryPersona): String =
        avatarKeyForPersona(persona.id, persona.name, persona.niche)

    fun avatarKeyForPersona(personaId: String, name: String = "", niche: String = ""): String {
        val idLower = "${personaId}_${name}".lowercase()
        val femaleHints = listOf(
            "selena", "kylie", "taylor", "ariana", "zendaya", "priyanka", "deepika",
            "alia", "shraddha", "kriti", "maya", "aria", "zara", "elena", "chloe",
            "sienna", "mika", "nova", "kira", "luna", "sofia", "emma", "bella", "lady",
            "gaga", "gigi", "scarlett", "gal", "gadot", "margot", "robbie",
            "queen", "girl", "miss", "ananya", "dish", "nora", "rashmika", "katrina",
            "dua", "billie", "olivia", "sabrina", "jennie", "lisa", "jisoo", "rose", "beauty"
        )
        val isLikelyFemale = femaleHints.any { idLower.contains(it) }
        val pool = if (isLikelyFemale) {
            CHARACTER_AVATARS.filter { it.subTag == "Female" }
        } else {
            CHARACTER_AVATARS.filter { it.subTag == "Male" }
        }
        val seed = abs((personaId + "|" + niche).hashCode())
        return pool[seed % pool.size].key
    }

    /**
     * Deterministically assigns a matching high-resolution Scene image for NPC posts/feeds
     * based on niche and persona identity.
     */
    fun sceneKeyForNiche(personaId: String, niche: String): String {
        val n = niche.lowercase()
        val matchingPool = when {
            n.contains("gaming") || n.contains("esport") || n.contains("tech") ->
                listOf("avatar_scene_09", "avatar_scene_11", "avatar_scene_03", "avatar_scene_08")
            n.contains("music") || n.contains("singer") || n.contains("concert") || n.contains("audio") ->
                listOf("avatar_scene_14", "avatar_scene_12", "avatar_scene_03", "avatar_scene_10")
            n.contains("travel") || n.contains("nature") || n.contains("adventure") ->
                listOf("avatar_scene_01", "avatar_scene_02", "avatar_scene_05", "avatar_scene_06", "avatar_scene_07", "avatar_scene_04")
            n.contains("fashion") || n.contains("beauty") || n.contains("luxury") || n.contains("lifestyle") ->
                listOf("avatar_scene_13", "avatar_scene_10", "avatar_scene_16", "avatar_scene_15", "avatar_scene_07")
            n.contains("fitness") || n.contains("sport") || n.contains("athlete") ->
                listOf("avatar_scene_02", "avatar_scene_06", "avatar_scene_10", "avatar_scene_05")
            n.contains("art") || n.contains("photo") || n.contains("cinema") || n.contains("film") ->
                listOf("avatar_scene_03", "avatar_scene_01", "avatar_scene_16", "avatar_scene_08", "avatar_scene_15")
            else -> SCENE_AVATARS.map { it.key }
        }
        val seed = abs((personaId + "|" + n).hashCode())
        return matchingPool[seed % matchingPool.size]
    }
}
