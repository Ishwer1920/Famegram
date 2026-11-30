package com.example.engine

import com.example.R
import com.example.model.CuratedMediaAsset

/**
 * Curated EVOKIN STUDIOS Visual Preset Library (Phase 3).
 *
 * Removes older generic presets ("Morning Studio Coffee", "Coastal Sunset Cliffs", etc.)
 * while preserving preferred atmospheric/editorial styles (Alpine Pine Ridge, Monsoon Valley Mist,
 * Concrete & Glass Atrium) alongside high-resolution photographic presets across 8 cohesive categories.
 */
object MediaLibraryCatalog {

    const val DEFAULT_PRESET_KEY = "curated_cinematic_alpine_lake"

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
            key = "curated_cinematic_alpine_lake",
            title = "Alpine Twilight Lake",
            category = "Cinematic Landscapes",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "Licensed In-App Editorial Photo",
            primaryHex = "#162636",
            secondaryHex = "#2E4D66",
            accentHex = "#9EC5E6",
            drawableRes = R.drawable.img_preset_cinematic_landscape
        ),
        CuratedMediaAsset(
            key = "curated_nature_alpine",
            title = "Alpine Pine Ridge",
            category = "Cinematic Landscapes",
            photographerCredit = "EVOKIN Nature Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#1B3B2B",
            secondaryHex = "#3E6B48",
            accentHex = "#A8C69F"
        ),

        // 2. Minimal Architecture (Preserving Concrete & Glass styles)
        CuratedMediaAsset(
            key = "curated_arch_minimal_gallery",
            title = "Sunlit Concrete Courtyard",
            category = "Minimal Architecture",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "Licensed In-App Editorial Photo",
            primaryHex = "#2A2B2E",
            secondaryHex = "#6E6A63",
            accentHex = "#E6D3B3",
            drawableRes = R.drawable.img_preset_minimal_architecture
        ),
        CuratedMediaAsset(
            key = "curated_arch_brutalist",
            title = "Concrete & Glass Atrium",
            category = "Minimal Architecture",
            photographerCredit = "EVOKIN Architecture Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#26282A",
            secondaryHex = "#5A6066",
            accentHex = "#D8CFC4"
        ),
        CuratedMediaAsset(
            key = "curated_arch_glass_pavilion",
            title = "Glass Pavilion Horizon",
            category = "Minimal Architecture",
            photographerCredit = "EVOKIN Architecture Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#1B2834",
            secondaryHex = "#4C6A80",
            accentHex = "#CBE3F5"
        ),

        // 3. Urban Photography
        CuratedMediaAsset(
            key = "curated_street_rain",
            title = "After-Rain Boulevard",
            category = "Urban Photography",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "Licensed In-App Editorial Photo",
            primaryHex = "#151922",
            secondaryHex = "#374357",
            accentHex = "#E08E45",
            drawableRes = R.drawable.img_preset_urban_dusk
        ),
        CuratedMediaAsset(
            key = "curated_street_metro",
            title = "Golden Hour Crosswalk",
            category = "Urban Photography",
            photographerCredit = "EVOKIN Urban Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#2B211E",
            secondaryHex = "#7C4D3B",
            accentHex = "#F2B880"
        ),

        // 4. Nature & Travel (Preserving Monsoon style)
        CuratedMediaAsset(
            key = "curated_nature_mist",
            title = "Monsoon Valley Mist",
            category = "Nature & Travel",
            photographerCredit = "EVOKIN Nature Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#1E2D2F",
            secondaryHex = "#486B6B",
            accentHex = "#B7D3CE"
        ),
        CuratedMediaAsset(
            key = "curated_travel_desert",
            title = "Dune Horizon Trail",
            category = "Nature & Travel",
            photographerCredit = "EVOKIN Travel Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#7A4B2A",
            secondaryHex = "#C98A4B",
            accentHex = "#F5DFB0"
        ),

        // 5. Lifestyle Photography
        CuratedMediaAsset(
            key = "curated_lifestyle_books",
            title = "Sunday Reading Corner",
            category = "Lifestyle Photography",
            photographerCredit = "EVOKIN Lifestyle Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#3E2F28",
            secondaryHex = "#8D6E5E",
            accentHex = "#EFE3D8"
        ),
        CuratedMediaAsset(
            key = "curated_fashion_linen",
            title = "Editorial Linen Lookbook",
            category = "Lifestyle Photography",
            photographerCredit = "EVOKIN Style Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#3B312B",
            secondaryHex = "#8C7568",
            accentHex = "#E6D9CE"
        ),

        // 6. Modern Interiors
        CuratedMediaAsset(
            key = "curated_interior_linen",
            title = "Sunlit Linen Sanctuary",
            category = "Modern Interiors",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "Licensed In-App Editorial Photo",
            primaryHex = "#423931",
            secondaryHex = "#9B8977",
            accentHex = "#F3E8D9",
            drawableRes = R.drawable.img_preset_modern_interior
        ),
        CuratedMediaAsset(
            key = "curated_fitness_studio",
            title = "Minimalist Daylight Loft",
            category = "Modern Interiors",
            photographerCredit = "EVOKIN Interiors Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#2A3631",
            secondaryHex = "#627C71",
            accentHex = "#DAE5DF"
        ),

        // 7. Creative Studio
        CuratedMediaAsset(
            key = "curated_art_gallery",
            title = "Sculpture Gallery Light",
            category = "Creative Studio",
            photographerCredit = "EVOKIN Fine Art Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#232129",
            secondaryHex = "#645C75",
            accentHex = "#E4DCEF"
        ),
        CuratedMediaAsset(
            key = "curated_art_canvas",
            title = "Warm Ochre Studio Canvas",
            category = "Creative Studio",
            photographerCredit = "EVOKIN Fine Art Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#5A3321",
            secondaryHex = "#BA6E3E",
            accentHex = "#F2D0A4"
        ),
        CuratedMediaAsset(
            key = "curated_tech_synth",
            title = "Analog Audio Workstation",
            category = "Creative Studio",
            photographerCredit = "EVOKIN Studio Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#141A24",
            secondaryHex = "#2D3B55",
            accentHex = "#7FA6D6"
        ),

        // 8. Sunset & Atmosphere
        CuratedMediaAsset(
            key = "curated_sunset_dunes",
            title = "Coastal Dune Twilight",
            category = "Sunset & Atmosphere",
            photographerCredit = "EVOKIN STUDIOS Collection",
            licenseNote = "Licensed In-App Editorial Photo",
            primaryHex = "#2E1C28",
            secondaryHex = "#B85C3A",
            accentHex = "#F8CF58",
            drawableRes = R.drawable.img_preset_sunset_atmosphere
        ),
        CuratedMediaAsset(
            key = "curated_arch_courtyard",
            title = "Terracotta Dusk Arches",
            category = "Sunset & Atmosphere",
            photographerCredit = "EVOKIN Atmosphere Archive",
            licenseNote = "Original Editorial Backdrop",
            primaryHex = "#6B3A2C",
            secondaryHex = "#B5654B",
            accentHex = "#F2D5B8"
        )
    )

    fun findByKey(key: String): CuratedMediaAsset? =
        ASSETS.firstOrNull { it.key == key }

    fun byCategory(category: String): List<CuratedMediaAsset> =
        if (category == "All") ASSETS else ASSETS.filter { it.category.equals(category, ignoreCase = true) }
}
