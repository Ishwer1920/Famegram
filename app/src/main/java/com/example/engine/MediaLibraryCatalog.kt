package com.example.engine

import com.example.R
import com.example.model.CuratedMediaAsset

/**
 * Curated EVOKIN STUDIOS Visual Preset Library backed entirely by real, high-resolution
 * bundled photographic drawables (16 scenes across 8 editorial categories, zero legacy images).
 */
object MediaLibraryCatalog {

    const val DEFAULT_PRESET_KEY = "avatar_scene_01"

    val CATEGORIES = listOf(
        "All",
        "Cinematic Landscapes",
        "Minimal Architecture",
        "Urban Photography",
        "Nature & Travel",
        "Lifestyle Photography",
        "Modern Interiors",
        "Creative Studio",
        "Sunset & Atmosphere"
    )

    val ASSETS: List<CuratedMediaAsset> = listOf(
        // 1. Cinematic Landscapes
        CuratedMediaAsset(
            key = "avatar_scene_06",
            title = "Misty Alpine Lake",
            category = "Cinematic Landscapes",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#162636",
            secondaryHex = "#2E4D66",
            accentHex = "#9EC5E6",
            drawableRes = R.drawable.img_avatar_scene_06
        ),
        CuratedMediaAsset(
            key = "avatar_scene_02",
            title = "Northern Lights Peak",
            category = "Cinematic Landscapes",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#0D2B28",
            secondaryHex = "#195E4F",
            accentHex = "#6EF2C0",
            drawableRes = R.drawable.img_avatar_scene_02
        ),

        // 2. Minimal Architecture
        CuratedMediaAsset(
            key = "avatar_scene_16",
            title = "Glass Atrium Museum",
            category = "Minimal Architecture",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#2A2B2E",
            secondaryHex = "#6E6A63",
            accentHex = "#E6D3B3",
            drawableRes = R.drawable.img_avatar_scene_16
        ),
        CuratedMediaAsset(
            key = "curated_arch_minimal_gallery",
            title = "Curved Daylight Gallery",
            category = "Minimal Architecture",
            photographerCredit = "EVOKIN Architecture Archive",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#26282A",
            secondaryHex = "#5A6066",
            accentHex = "#D8CFC4",
            drawableRes = R.drawable.img_avatar_scene_16
        ),

        // 3. Urban Photography
        CuratedMediaAsset(
            key = "avatar_scene_03",
            title = "Neon Rain Tokyo",
            category = "Urban Photography",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#151922",
            secondaryHex = "#374357",
            accentHex = "#E08E45",
            drawableRes = R.drawable.img_avatar_scene_03
        ),
        CuratedMediaAsset(
            key = "avatar_scene_11",
            title = "Cyberpunk Supercar Night",
            category = "Urban Photography",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#0F172A",
            secondaryHex = "#1E3A5F",
            accentHex = "#38BDF8",
            drawableRes = R.drawable.img_avatar_scene_11
        ),

        // 4. Nature & Travel
        CuratedMediaAsset(
            key = "avatar_scene_05",
            title = "Turquoise Cliff Cove",
            category = "Nature & Travel",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#0E4F66",
            secondaryHex = "#1E88A8",
            accentHex = "#80E5FF",
            drawableRes = R.drawable.img_avatar_scene_05
        ),
        CuratedMediaAsset(
            key = "avatar_scene_07",
            title = "Kyoto Sakura Canal",
            category = "Nature & Travel",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#4A2536",
            secondaryHex = "#9D5372",
            accentHex = "#FFD1E3",
            drawableRes = R.drawable.img_avatar_scene_07
        ),

        // 5. Lifestyle Photography
        CuratedMediaAsset(
            key = "avatar_scene_15",
            title = "Rainy Cafe Window",
            category = "Lifestyle Photography",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#3E2F28",
            secondaryHex = "#8D6E5E",
            accentHex = "#F5CBA7",
            drawableRes = R.drawable.img_avatar_scene_15
        ),
        CuratedMediaAsset(
            key = "avatar_scene_10",
            title = "Rooftop Sunset Skyline",
            category = "Lifestyle Photography",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#2B1E36",
            secondaryHex = "#8C5268",
            accentHex = "#FDB97D",
            drawableRes = R.drawable.img_avatar_scene_10
        ),

        // 6. Modern Interiors
        CuratedMediaAsset(
            key = "avatar_scene_13",
            title = "Marble Skyline Penthouse",
            category = "Modern Interiors",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#423931",
            secondaryHex = "#9B8977",
            accentHex = "#F3E8D9",
            drawableRes = R.drawable.img_avatar_scene_13
        ),
        CuratedMediaAsset(
            key = "curated_interior_warm_loft",
            title = "Warm Espresso Loft",
            category = "Modern Interiors",
            photographerCredit = "EVOKIN Interiors Archive",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#3A2C25",
            secondaryHex = "#7A5D4D",
            accentHex = "#F0D1B4",
            drawableRes = R.drawable.img_avatar_scene_15
        ),
        CuratedMediaAsset(
            key = "curated_studio_editorial_portrait",
            title = "Editorial Keylight Studio",
            category = "Lifestyle Photography",
            photographerCredit = "EVOKIN Portrait Studio",
            licenseNote = "High-Res In-App Portrait",
            primaryHex = "#24192E",
            secondaryHex = "#6D3C7A",
            accentHex = "#F9A8D4",
            drawableRes = R.drawable.img_avatar_char_01
        ),

        // 7. Creative Studio
        CuratedMediaAsset(
            key = "avatar_scene_09",
            title = "RGB Streaming Rig",
            category = "Creative Studio",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#141029",
            secondaryHex = "#3B2878",
            accentHex = "#22D3EE",
            drawableRes = R.drawable.img_avatar_scene_09
        ),
        CuratedMediaAsset(
            key = "avatar_scene_12",
            title = "Vinyl Music Studio",
            category = "Creative Studio",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#2A1F18",
            secondaryHex = "#6E4B32",
            accentHex = "#F2B880",
            drawableRes = R.drawable.img_avatar_scene_12
        ),
        CuratedMediaAsset(
            key = "avatar_scene_14",
            title = "Concert Laser Stage",
            category = "Creative Studio",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#200C38",
            secondaryHex = "#7E22CE",
            accentHex = "#FACC15",
            drawableRes = R.drawable.img_avatar_scene_14
        ),

        // 8. Sunset & Atmosphere
        CuratedMediaAsset(
            key = "avatar_scene_01",
            title = "Lavender Sunset Villa",
            category = "Sunset & Atmosphere",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#3B235A",
            secondaryHex = "#9E5CA8",
            accentHex = "#FFBE76",
            drawableRes = R.drawable.img_avatar_scene_01
        ),
        CuratedMediaAsset(
            key = "avatar_scene_04",
            title = "Twilight Sahara Dunes",
            category = "Sunset & Atmosphere",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#6B3A2C",
            secondaryHex = "#B5654B",
            accentHex = "#F2D5B8",
            drawableRes = R.drawable.img_avatar_scene_04
        ),
        CuratedMediaAsset(
            key = "avatar_scene_08",
            title = "Cosmic Nebula Sky",
            category = "Sunset & Atmosphere",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "High-Res In-App Scene",
            primaryHex = "#120B2E",
            secondaryHex = "#4C1D95",
            accentHex = "#E879F9",
            drawableRes = R.drawable.img_avatar_scene_08
        )
    )

    fun findByKey(key: String): CuratedMediaAsset? =
        ASSETS.firstOrNull { it.key == key }

    fun byCategory(category: String): List<CuratedMediaAsset> =
        if (category == "All") ASSETS else ASSETS.filter { it.category.equals(category, ignoreCase = true) }
}
